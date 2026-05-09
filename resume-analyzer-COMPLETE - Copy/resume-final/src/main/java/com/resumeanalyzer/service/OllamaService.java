package com.resumeanalyzer.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpTimeoutException;
import java.net.http.*;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Slf4j
@RequiredArgsConstructor
public class OllamaService {
    private static final Pattern CODE_FENCE_PATTERN = Pattern.compile("^```(?:json)?\\s*|\\s*```$", Pattern.CASE_INSENSITIVE);
    private static final Pattern JSON_OBJECT_PATTERN = Pattern.compile("\\{.*}", Pattern.DOTALL);


    @Value("${ollama.base-url}")
    private String ollamaBaseUrl;

    @Value("${ollama.model}")
    private String model;

    @Value("${ollama.timeout-seconds:45}")
    private long timeoutSeconds;

    @Value("${ollama.max-resume-chars:12000}")
    private int maxResumeChars;

    private final ResumeFallbackAnalysisService fallbackAnalysisService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public ResumeInsights generateResumeInsights(String resumeText, String targetRole) {
        String normalizedRole = targetRole == null ? "" : targetRole.trim();
        String fallbackAnalysis = fallbackAnalysisService.buildAnalysis(resumeText, normalizedRole);
        String fallbackAdvice = fallbackAnalysisService.buildCareerAdvice(resumeText, normalizedRole);
        String truncatedResumeText = truncateResumeText(resumeText);

        String jsonPrompt = """
                Review this resume for the target role "%s".

                Return ONLY valid JSON with exactly two string keys:
                - "analysis"
                - "advice"

                The "analysis" string must contain exactly these numbered headings:
                1. ATS Compatibility Score
                2. Overall Score
                3. Key Strengths
                4. Areas for Improvement
                5. Missing Keywords/Skills

                The "advice" string must contain exactly these numbered headings:
                1. Role Fit Score
                2. Skill Gap Analysis
                3. Recommended Learning Path
                4. Project Recommendations
                5. Interview Preparation Tips
                6. Resume Improvements
                7. Job Search Strategy

                Strict rules:
                - Use only evidence visible in the resume text.
                - Keep the domain consistent with the role and resume.
                - Do not invent software skills unless they are clearly present or directly relevant.
                - If something is missing, say it is not evident in the resume.
                - Scores must look like 7.5/10.
                - Keep each non-score section concise: at most 3 bullet points.
                - No markdown fences, no introduction, no explanation outside the JSON object.

                Resume text:
                %s
                """.formatted(normalizedRole.isBlank() ? "Not specified" : normalizedRole, truncatedResumeText);

        String content = callOllama(jsonPrompt, true);
        if (content == null || content.isBlank()) {
            content = callOllama(buildPlainTextPrompt(normalizedRole, truncatedResumeText), false);
        }

        ParsedSections parsed = parseSections(content);
        if (parsed == null) {
            log.warn("Ollama response was not usable after retry, using fallback response.");
            return new ResumeInsights(fallbackAnalysis, fallbackAdvice, true);
        }
        if (parsed.analysis().isBlank() || parsed.advice().isBlank()) {
            log.warn("Ollama response had empty analysis or advice section, using fallback response.");
            return new ResumeInsights(fallbackAnalysis, fallbackAdvice, true);
        }

        return new ResumeInsights(parsed.analysis(), parsed.advice(), false);
    }

    private String buildPlainTextPrompt(String normalizedRole, String truncatedResumeText) {
        return """
                Review this resume for the target role "%s".

                Return plain text in exactly this format:
                ===ANALYSIS===
                1. ATS Compatibility Score
                2. Overall Score
                3. Key Strengths
                4. Areas for Improvement
                5. Missing Keywords/Skills

                ===ADVICE===
                1. Role Fit Score
                2. Skill Gap Analysis
                3. Recommended Learning Path
                4. Project Recommendations
                5. Interview Preparation Tips
                6. Resume Improvements
                7. Job Search Strategy

                Rules:
                - Use only resume evidence and the target role.
                - Keep every non-score section to at most 3 bullet points.
                - Do not invent unrelated software skills.
                - Keep the domain consistent with the resume and role.

                Resume text:
                %s
                """.formatted(normalizedRole.isBlank() ? "Not specified" : normalizedRole, truncatedResumeText);
    }

    private String callOllama(String prompt, boolean expectJson) {
        try {
            Map<String, Object> requestBody = Map.of(
                    "model", model,
                    "prompt", prompt,
                    "stream", false,
                    "keep_alive", "10m",
                    "options", Map.of(
                            "temperature", 0.1,
                            "num_predict", 700
                    )
            );
            if (expectJson) {
                requestBody = Map.of(
                        "model", model,
                        "prompt", prompt,
                        "stream", false,
                        "format", "json",
                        "keep_alive", "10m",
                        "options", Map.of(
                                "temperature", 0.1,
                                "num_predict", 700
                        )
                );
            }

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(ollamaBaseUrl + "/api/generate"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("Ollama returned non-success status {}: {}", response.statusCode(), response.body());
                return null;
            }

            JsonNode jsonNode = objectMapper.readTree(response.body());
            if (jsonNode.has("response")) {
                String content = jsonNode.get("response").asText("").trim();
                if (!content.isBlank()) {
                    return content;
                }
            }

            if (jsonNode.has("error")) {
                log.error("Ollama returned error: {}", jsonNode.get("error").asText());
            } else {
                log.error("Unexpected Ollama response: {}", response.body());
            }
            return null;
        } catch (HttpTimeoutException e) {
            log.error("Ollama request timed out after {} seconds", timeoutSeconds, e);
            return null;
        } catch (Exception e) {
            log.error("Error calling Ollama: {}", e.getMessage(), e);
            return null;
        }
    }

    private String truncateResumeText(String resumeText) {
        if (resumeText == null || resumeText.length() <= maxResumeChars) {
            return resumeText;
        }
        int tailLength = Math.min(1200, Math.max(0, maxResumeChars / 4));
        int headLength = Math.max(0, maxResumeChars - tailLength);
        return resumeText.substring(0, headLength)
                + "\n\n[Middle portion omitted to keep local AI responsive.]\n\n"
                + resumeText.substring(Math.max(headLength, resumeText.length() - tailLength));
    }

    private ParsedSections parseSections(String content) {
        if (content == null || content.isBlank()) {
            return null;
        }

        String normalizedContent = normalizeModelOutput(content);
        try {
            JsonNode jsonNode = objectMapper.readTree(normalizedContent);
            ParsedSections parsed = parseJsonNode(jsonNode);
            if (parsed != null) {
                return parsed;
            }
        } catch (Exception e) {
            log.warn("Failed to parse Ollama JSON response: {}", e.getMessage());
        }

        return parsePlainTextSections(normalizedContent);
    }

    private ParsedSections parseJsonNode(JsonNode jsonNode) {
        if (jsonNode == null || jsonNode.isNull()) {
            return null;
        }

        if (jsonNode.isTextual()) {
            return parseSections(jsonNode.asText(""));
        }

        if (jsonNode.has("analysis") && jsonNode.has("advice")) {
            String analysis = jsonNode.get("analysis").asText("").trim();
            String advice = jsonNode.get("advice").asText("").trim();
            return new ParsedSections(analysis, advice);
        }

        if (jsonNode.has("response")) {
            return parseSections(jsonNode.get("response").asText(""));
        }

        return null;
    }

    private ParsedSections parsePlainTextSections(String content) {
        String analysisMarker = "===ANALYSIS===";
        String adviceMarker = "===ADVICE===";

        int analysisIndex = content.indexOf(analysisMarker);
        int adviceIndex = content.indexOf(adviceMarker);
        if (analysisIndex >= 0 && adviceIndex > analysisIndex) {
            String analysis = content.substring(analysisIndex + analysisMarker.length(), adviceIndex).trim();
            String advice = content.substring(adviceIndex + adviceMarker.length()).trim();
            return new ParsedSections(analysis, advice);
        }

        int roleFitIndex = content.toLowerCase(Locale.ROOT).indexOf("1. role fit score");
        int atsIndex = content.toLowerCase(Locale.ROOT).indexOf("1. ats compatibility score");
        if (atsIndex >= 0 && roleFitIndex > atsIndex) {
            String analysis = content.substring(atsIndex, roleFitIndex).trim();
            String advice = content.substring(roleFitIndex).trim();
            return new ParsedSections(analysis, advice);
        }

        return null;
    }

    private String normalizeModelOutput(String content) {
        String normalized = content.trim();
        normalized = CODE_FENCE_PATTERN.matcher(normalized).replaceAll("").trim();

        Matcher matcher = JSON_OBJECT_PATTERN.matcher(normalized);
        if (matcher.find()) {
            String jsonCandidate = matcher.group();
            if (jsonCandidate.length() >= 2) {
                return jsonCandidate.trim();
            }
        }

        return normalized;
    }

    public record ResumeInsights(String analysis, String advice, boolean usedFallback) {
    }

    private record ParsedSections(String analysis, String advice) {
    }
}
