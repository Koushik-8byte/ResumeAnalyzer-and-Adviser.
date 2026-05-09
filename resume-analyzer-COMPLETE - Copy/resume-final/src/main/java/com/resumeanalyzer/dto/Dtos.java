package com.resumeanalyzer.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;

public class Dtos {

    @Data
    public static class RegisterRequest {
        @NotBlank private String username;
        @NotBlank private String email;
        @NotBlank private String password;
    }

    @Data
    public static class LoginRequest {
        @NotBlank private String username;
        @NotBlank private String password;
    }

    @Data
    public static class AuthResponse {
        private String token;
        private String username;
        private String role;
        private String message;

        public AuthResponse(String token, String username, String role) {
            this.token = token;
            this.username = username;
            this.role = role;
            this.message = "Success";
        }
    }

    @Data
    public static class AnalysisRequest {
        @NotBlank private String targetRole;
    }

    @Data
    public static class ResumeResponse {
        private Long id;
        private String fileName;
        private String s3Url;
        private String targetRole;
        private String analysisResult;
        private String adviceResult;
        private String uploadedAt;
        private boolean usedFallback;
    }

    @Data
    public static class ApiResponse {
        private boolean success;
        private String message;
        private Object data;

        public ApiResponse(boolean success, String message, Object data) {
            this.success = success;
            this.message = message;
            this.data = data;
        }

        public ApiResponse(boolean success, String message) {
            this(success, message, null);
        }
    }
}
