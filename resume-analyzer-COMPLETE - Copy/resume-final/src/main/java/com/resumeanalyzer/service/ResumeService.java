package com.resumeanalyzer.service;

import com.resumeanalyzer.dto.Dtos.*;
import com.resumeanalyzer.model.Resume;
import com.resumeanalyzer.model.User;
import com.resumeanalyzer.repository.ResumeRepository;
import com.resumeanalyzer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;
    private final S3Service s3Service;
    private final OllamaService ollamaService;

    public ApiResponse uploadResume(MultipartFile file, String username) {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !isSupportedFile(originalFilename)) {
            return new ApiResponse(false, "Only PDF, DOCX, and TXT files are allowed.");
        }

        User user = getUser(username);
        final String s3Key;
        final String presignedUrl;
        try {
            s3Key = s3Service.uploadResume(file, username);
            presignedUrl = s3Service.generatePresignedUrl(s3Key);
        } catch (IOException ex) {
            log.error("Failed to read upload for user {}", username, ex);
            return new ApiResponse(false, "Could not read the selected file.");
        } catch (RuntimeException ex) {
            log.error("Resume upload failed for user {}", username, ex);
            return new ApiResponse(false, ex.getMessage());
        }

        Resume resume = Resume.builder()
                .fileName(originalFilename)
                .s3Key(s3Key)
                .user(user)
                .build();

        try {
            resumeRepository.save(resume);
            log.info("Resume saved for user: {}", username);
        } catch (RuntimeException ex) {
            log.error("Failed to save resume metadata for user {}", username, ex);
            return new ApiResponse(false, "Resume was uploaded to storage, but saving metadata in the database failed. Please check backend logs.");
        }

        ResumeResponse dto = mapToDto(resume);
        dto.setS3Url(presignedUrl);
        return new ApiResponse(true, "Resume uploaded successfully", dto);
    }

    public ApiResponse analyzeResume(Long resumeId, String targetRole, String username) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new RuntimeException("Resume not found"));

        if (!resume.getUser().getUsername().equals(username)) {
            return new ApiResponse(false, "Access denied");
        }

        final String resumeText;
        try {
            byte[] fileBytes = s3Service.downloadResume(resume.getS3Key());
            resumeText = extractResumeText(fileBytes, resume.getFileName());
        } catch (IOException ex) {
            log.error("Failed to extract text from resume {}", resume.getFileName(), ex);
            return new ApiResponse(false, "Could not read the uploaded resume. Please upload a valid PDF, DOCX, or TXT file.");
        }

        if (resumeText.isBlank()) {
            return new ApiResponse(false, "No readable text was found in the uploaded resume.");
        }

        OllamaService.ResumeInsights insights = ollamaService.generateResumeInsights(resumeText, targetRole);
        String analysis = insights.analysis();
        String advice = insights.advice();

        if (insights.usedFallback()) {
            log.warn("Used fallback resume analysis for resume {} and role '{}'", resumeId, targetRole);
        }

        resume.setTargetRole(targetRole);
        resume.setAnalysisResult(analysis);
        resume.setAdviceResult(advice);
        resume.setUsedFallback(insights.usedFallback());
        resume.setAnalyzedAt(LocalDateTime.now());
        resumeRepository.save(resume);

        return new ApiResponse(true, "Analysis completed", mapToDto(resume));
    }

    public ApiResponse getUserResumes(String username) {
        User user = getUser(username);
        List<Resume> resumes = resumeRepository.findByUserOrderByUploadedAtDesc(user);
        List<ResumeResponse> dtos = resumes.stream().map(this::mapToDto).collect(Collectors.toList());
        return new ApiResponse(true, "Resumes fetched", dtos);
    }

    public ApiResponse deleteResume(Long resumeId, String username) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new RuntimeException("Resume not found"));

        if (!resume.getUser().getUsername().equals(username)) {
            return new ApiResponse(false, "Access denied");
        }

        s3Service.deleteResume(resume.getS3Key());
        resumeRepository.delete(resume);
        return new ApiResponse(true, "Resume deleted successfully");
    }

    public ApiResponse getAllResumes() {
        List<Resume> resumes = resumeRepository.findAllByOrderByUploadedAtDesc();
        List<ResumeResponse> dtos = resumes.stream().map(this::mapToDto).collect(Collectors.toList());
        return new ApiResponse(true, "All resumes fetched", dtos);
    }

    private User getUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }

    private ResumeResponse mapToDto(Resume resume) {
        ResumeResponse dto = new ResumeResponse();
        dto.setId(resume.getId());
        dto.setFileName(resume.getFileName());
        dto.setS3Url(generatePresignedUrlSafely(resume));
        dto.setTargetRole(resume.getTargetRole());
        dto.setAnalysisResult(resume.getAnalysisResult());
        dto.setAdviceResult(resume.getAdviceResult());
        dto.setUsedFallback(Boolean.TRUE.equals(resume.getUsedFallback()));
        dto.setUploadedAt(resume.getUploadedAt() != null
                ? resume.getUploadedAt().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"))
                : "");
        return dto;
    }

    private String generatePresignedUrlSafely(Resume resume) {
        if (resume.getS3Key() == null || resume.getS3Key().isBlank()) {
            return null;
        }

        try {
            return s3Service.generatePresignedUrl(resume.getS3Key());
        } catch (RuntimeException ex) {
            log.warn("Could not generate presigned URL for resume {}", resume.getId(), ex);
            return resume.getS3Url();
        }
    }

    private boolean isSupportedFile(String fileName) {
        String normalized = fileName.toLowerCase(Locale.ROOT);
        return normalized.endsWith(".pdf")
                || normalized.endsWith(".docx")
                || normalized.endsWith(".txt");
    }

    private String extractResumeText(byte[] fileBytes, String fileName) throws IOException {
        String normalized = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);

        if (normalized.endsWith(".txt")) {
            return new String(fileBytes, StandardCharsets.UTF_8).trim();
        }

        if (normalized.endsWith(".pdf")) {
            try (PDDocument document = PDDocument.load(fileBytes)) {
                return new PDFTextStripper().getText(document).trim();
            }
        }

        if (normalized.endsWith(".docx")) {
            try (
                    ByteArrayInputStream inputStream = new ByteArrayInputStream(fileBytes);
                    XWPFDocument document = new XWPFDocument(inputStream);
                    XWPFWordExtractor extractor = new XWPFWordExtractor(document)
            ) {
                return extractor.getText().trim();
            }
        }

        throw new IOException("Unsupported resume format: " + fileName);
    }
}
