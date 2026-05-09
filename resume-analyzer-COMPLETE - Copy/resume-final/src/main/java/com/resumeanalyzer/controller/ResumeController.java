package com.resumeanalyzer.controller;

import com.resumeanalyzer.dto.Dtos.*;
import com.resumeanalyzer.service.ResumeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/resumes")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping("/upload")
    public ResponseEntity<ApiResponse> upload(
            @RequestParam("file") MultipartFile file,
            Authentication auth) {

        ApiResponse response = resumeService.uploadResume(file, auth.getName());
        if (response.isSuccess()) return ResponseEntity.ok(response);
        return ResponseEntity.badRequest().body(response);
    }

    @PostMapping("/{id}/analyze")
    public ResponseEntity<ApiResponse> analyze(
            @PathVariable Long id,
            @Valid @RequestBody AnalysisRequest request,
            Authentication auth) {

        ApiResponse response = resumeService.analyzeResume(id, request.getTargetRole(), auth.getName());
        if (response.isSuccess()) return ResponseEntity.ok(response);
        return ResponseEntity.badRequest().body(response);
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse> getMyResumes(Authentication auth) {
        return ResponseEntity.ok(resumeService.getUserResumes(auth.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> delete(@PathVariable Long id, Authentication auth) {
        ApiResponse response = resumeService.deleteResume(id, auth.getName());
        if (response.isSuccess()) return ResponseEntity.ok(response);
        return ResponseEntity.badRequest().body(response);
    }

    @GetMapping("/admin/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse> getAllResumes() {
        return ResponseEntity.ok(resumeService.getAllResumes());
    }
}
