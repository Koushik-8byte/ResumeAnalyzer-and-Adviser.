package com.resumeanalyzer.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class ResumeFallbackAnalysisService {

    private static final List<String> KNOWN_SKILLS = List.of(
            // Software
            "Java", "Spring Boot", "Spring Security", "Hibernate", "JPA", "Maven", "Gradle",
            "Python", "Django", "Flask", "FastAPI",
            "JavaScript", "TypeScript", "React", "Angular", "Vue", "Node.js", "Express",
            "Docker", "Kubernetes", "AWS", "Azure", "GCP", "S3", "EC2", "Lambda",
            "PostgreSQL", "MySQL", "MongoDB", "Redis", "Elasticsearch", "SQL",
            "Git", "GitHub", "CI/CD", "Jenkins", "GitHub Actions",
            "REST", "GraphQL", "Microservices", "Kafka", "RabbitMQ",
            "Linux", "Bash", "Terraform", "Ansible",
            "HTML", "CSS", "Tailwind", "Bootstrap",
            "JWT", "OAuth", "Spring Cloud", "DevOps", "Agile", "Scrum",

            // Mechanical / Automobile / Manufacturing
            "AutoCAD", "SolidWorks", "CATIA", "Creo", "ANSYS", "MATLAB", "Simulink",
            "CAD", "CAM", "CAE", "GD&T", "DFMEA", "PFMEA",
            "Lean Manufacturing", "Six Sigma", "Quality Control", "Quality Assurance",
            "Root Cause Analysis", "Production Planning", "Maintenance",
            "Thermodynamics", "Fluid Mechanics", "Heat Transfer", "Hydraulics", "Pneumatics",
            "CNC", "PLC", "Welding", "Vehicle Dynamics", "Powertrain", "Engine Testing",
            "Brake Systems", "Suspension", "Manufacturing", "Design Validation"
    );

    private static final Map<String, List<String>> ROLE_SKILLS = buildRoleSkills();

    private static final Pattern EMAIL_PATTERN = Pattern.compile("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", Pattern.CASE_INSENSITIVE);
    private static final Pattern PHONE_PATTERN = Pattern.compile("(\\+?\\d[\\d\\s\\-()]{7,}\\d)");
    private static final Pattern METRIC_PATTERN = Pattern.compile("(\\d+%|\\d+\\+|\\d+\\s+(years|year|months|month|projects|users|clients|requests|services))", Pattern.CASE_INSENSITIVE);

    public String buildAnalysis(String resumeText, String targetRole) {
        ResumeSignals signals = analyzeSignals(resumeText);
        List<String> missingKeywords = pickMissingKeywords(signals, targetRole);

        double atsScore = roundScore(
                3.0
                        + (signals.hasEmail ? 0.7 : 0)
                        + (signals.hasPhone ? 0.6 : 0)
                        + (signals.hasExperience ? 1.3 : 0)
                        + (signals.hasProjects ? 1.0 : 0)
                        + (signals.hasEducation ? 0.8 : 0)
                        + (signals.hasMetrics ? 1.2 : 0)
                        + Math.min(signals.detectedSkills.size(), 8) * 0.32
        );

        double overallBase = signals.detectedSkills.isEmpty()
                ? 4.6
                : Math.min(9.8, 3.8 + Math.min(signals.detectedSkills.size(), 10) * 0.42);

        double overallScore = roundScore(
                0.55 * atsScore
                        + 0.45 * overallBase
        );

        List<String> strengths = new ArrayList<>();
        if (!signals.detectedSkills.isEmpty()) {
            strengths.add("Detected resume skills and tools: " + joinSkills(signals.detectedSkills, 8) + ".");
        }
        if (signals.hasExperience) strengths.add("Includes an experience or internship section, which improves recruiter and ATS readability.");
        if (signals.hasProjects) strengths.add("Contains project details that help demonstrate practical, hands-on ability.");
        if (signals.hasMetrics) strengths.add("Uses measurable impact indicators, which strengthens resume effectiveness.");
        if (signals.hasEmail && signals.hasPhone) strengths.add("Includes the basic contact information needed for screening.");
        if (strengths.isEmpty()) strengths.add("The resume contains enough text to generate a baseline role-fit review.");

        List<String> improvements = new ArrayList<>();
        if (!signals.hasMetrics) improvements.add("Add quantified achievements such as percentages, counts, cost reduction, or performance improvements.");
        if (!signals.hasProjects) improvements.add("Add one or two strong projects with tools used, problem solved, and final outcome.");
        if (!signals.hasExperience) improvements.add("Make internship, workshop, training, or work experience details more explicit with responsibilities and impact.");
        if (!signals.hasLinkedIn) improvements.add("Add a LinkedIn profile or equivalent professional profile to strengthen recruiter confidence.");
        if (!missingKeywords.isEmpty()) {
            improvements.add("Include important role-specific keywords where truthful and relevant: " + String.join(", ", missingKeywords) + ".");
        } else if (!normalizedRole(targetRole).isBlank()) {
            improvements.add("Tailor the summary and top bullets more directly to the target role: " + targetRole + ".");
        }
        if (improvements.isEmpty()) improvements.add("Improve section clarity and role alignment so the resume speaks directly to the jobs you plan to apply for.");

        List<String> missingSection = missingKeywords.isEmpty()
                ? List.of("No major role-specific keyword gap could be inferred. Focus on stronger evidence, quantified impact, and domain-specific project details.")
                : missingKeywords;

        return String.join("\n",
                "1. ATS Compatibility Score",
                formatScore(atsScore),
                "The resume has a workable base, but role alignment, quantified impact, and stronger evidence can still be improved.",
                "",
                "2. Overall Score",
                formatScore(overallScore),
                "This score reflects visible role relevance, structure, and resume completeness.",
                "",
                "3. Key Strengths",
                toBulletBlock(strengths),
                "",
                "4. Areas for Improvement",
                toBulletBlock(improvements),
                "",
                "5. Missing Keywords/Skills",
                toBulletBlock(missingSection)
        );
    }

    public String buildCareerAdvice(String resumeText, String targetRole) {
        ResumeSignals signals = analyzeSignals(resumeText);
        List<String> requiredSkills = resolveRoleSkills(targetRole);
        List<String> missingSkills = requiredSkills.stream()
                .filter(skill -> !signals.detectedSkills.contains(skill))
                .limit(6)
                .collect(Collectors.toList());

        int matchedCount = Math.max(0, requiredSkills.size() - missingSkills.size());
        double fitScore = roundScore(4.0 + matchedCount * 0.6 + Math.min(signals.detectedSkills.size(), 8) * 0.12);

        List<String> learningPath = new ArrayList<>();
        for (String skill : missingSkills.stream().limit(4).toList()) {
            learningPath.add("High priority: build working knowledge of " + skill + " and show it through a project, internship, or practical achievement.");
        }
        if (learningPath.isEmpty()) {
            learningPath.add("Strengthen project depth, quantified results, and interview readiness around your visible strengths.");
        }

        List<String> projectIdeas = buildProjectIdeas(targetRole, missingSkills, signals.detectedSkills);
        List<String> interviewTips = buildInterviewTips(targetRole, missingSkills, signals.detectedSkills);

        List<String> resumeImprovements = new ArrayList<>();
        if (!normalizedRole(targetRole).isBlank()) {
            resumeImprovements.add("Align the summary and top bullets explicitly to the role: " + targetRole + ".");
        }
        if (!signals.hasMetrics) resumeImprovements.add("Rewrite key bullets with numbers, outcomes, quality gains, or performance improvements.");
        if (!missingSkills.isEmpty()) {
            resumeImprovements.add("Add credible evidence for these role-relevant skills if you truly have them: " + String.join(", ", missingSkills) + ".");
        }
        if (resumeImprovements.isEmpty()) {
            resumeImprovements.add("Improve clarity, structure, and role-specific evidence across the main resume sections.");
        }

        List<String> searchStrategy = new ArrayList<>();
        searchStrategy.add("Target jobs with reasonable skill overlap first and tailor the resume for each application.");
        searchStrategy.add("Use LinkedIn, Naukri, Indeed, and company career pages with keywords from the target role and job description.");
        if (!signals.detectedSkills.isEmpty()) {
            searchStrategy.add("Prioritize roles where your strongest visible skills are already relevant: " + joinSkills(signals.detectedSkills, 5) + ".");
        }

        return String.join("\n",
                "1. Role Fit Score",
                formatScore(fitScore),
                "This estimate is based on visible alignment between your current resume and the target role.",
                "",
                "2. Skill Gap Analysis",
                toBulletBlock(missingSkills.isEmpty()
                        ? List.of("Your resume already covers many visible requirements for this role. Focus on depth, relevance, and stronger evidence.")
                        : missingSkills.stream().map(skill -> "Missing or weakly represented: " + skill).toList()),
                "",
                "3. Recommended Learning Path",
                toBulletBlock(learningPath),
                "",
                "4. Project Recommendations",
                toBulletBlock(projectIdeas),
                "",
                "5. Interview Preparation Tips",
                toBulletBlock(interviewTips),
                "",
                "6. Resume Improvements",
                toBulletBlock(resumeImprovements),
                "",
                "7. Job Search Strategy",
                toBulletBlock(searchStrategy)
        );
    }

    private ResumeSignals analyzeSignals(String resumeText) {
        String normalized = resumeText == null ? "" : resumeText;
        String lower = normalized.toLowerCase(Locale.ROOT);

        Set<String> detectedSkills = new LinkedHashSet<>();
        for (String skill : KNOWN_SKILLS) {
            if (Pattern.compile("(^|\\W)" + Pattern.quote(skill) + "($|\\W)", Pattern.CASE_INSENSITIVE).matcher(normalized).find()) {
                detectedSkills.add(skill);
            }
        }

        return new ResumeSignals(
                detectedSkills,
                EMAIL_PATTERN.matcher(normalized).find(),
                PHONE_PATTERN.matcher(normalized).find(),
                lower.contains("linkedin"),
                lower.contains("github"),
                containsAny(lower, "experience", "employment", "work history", "internship", "training"),
                containsAny(lower, "project", "projects"),
                containsAny(lower, "education", "university", "college", "b.tech", "b.e", "bachelor", "master"),
                METRIC_PATTERN.matcher(normalized).find()
        );
    }

    private List<String> pickMissingKeywords(ResumeSignals signals, String targetRole) {
        List<String> base = resolveRoleSkills(targetRole);
        if (base.isEmpty()) {
            return List.of();
        }

        return base.stream()
                .filter(skill -> !signals.detectedSkills.contains(skill))
                .limit(6)
                .collect(Collectors.toList());
    }

    private List<String> resolveRoleSkills(String targetRole) {
        String role = normalizedRole(targetRole);
        if (role.isBlank()) {
            return List.of();
        }

        for (Map.Entry<String, List<String>> entry : ROLE_SKILLS.entrySet()) {
            if (role.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return List.of();
    }

    private List<String> buildProjectIdeas(String targetRole, List<String> missingSkills, Set<String> detectedSkills) {
        List<String> ideas = new ArrayList<>();
        String role = normalizedRole(targetRole);

        if (isMechanicalRole(role)) {
            ideas.add("Design and document a vehicle or mechanical subsystem using CAD tools such as CATIA, SolidWorks, or AutoCAD.");
            ideas.add("Build an analysis project around thermodynamics, vehicle dynamics, or structural validation using ANSYS or MATLAB.");
            ideas.add("Create a manufacturing, quality, or maintenance improvement project with measurable outcomes and root-cause analysis.");
        } else if (role.contains("java")) {
            ideas.add("Build a Spring Boot REST API with JWT authentication, PostgreSQL, and Docker deployment.");
            ideas.add("Create a microservice-style application with Spring Boot, API gateway concepts, and structured logging.");
        } else if (role.contains("frontend") || role.contains("react")) {
            ideas.add("Create a responsive React dashboard with authentication, charts, filtering, and API integration.");
            ideas.add("Build a portfolio-quality web app focused on state management, forms, and performance.");
        } else if (role.contains("devops") || role.contains("cloud")) {
            ideas.add("Containerize a full-stack app with Docker and deploy it using CI/CD and infrastructure automation.");
            ideas.add("Create an AWS deployment project with storage, compute, monitoring, and rollback-ready scripts.");
        } else {
            ideas.add("Build an end-to-end project aligned to the target role with clear documentation, decisions, and measurable outcomes.");
            ideas.add("Create one project that demonstrates your strongest visible skills and one that fills a key gap for the target role.");
        }

        if (!missingSkills.isEmpty()) {
            ideas.add("Choose one project specifically to demonstrate " + String.join(", ", missingSkills.stream().limit(3).toList()) + ".");
        }

        return ideas.stream().limit(3).collect(Collectors.toList());
    }

    private List<String> buildInterviewTips(String targetRole, List<String> missingSkills, Set<String> detectedSkills) {
        List<String> tips = new ArrayList<>();
        tips.add("Prepare concise project walkthroughs with problem statement, approach, tools used, challenges, trade-offs, and outcomes.");

        if (!missingSkills.isEmpty()) {
            tips.add("Review fundamentals for these weak or missing areas before interviews: " + String.join(", ", missingSkills.stream().limit(3).toList()) + ".");
        }

        String role = normalizedRole(targetRole);
        if (isMechanicalRole(role)) {
            tips.add("Practice thermodynamics, manufacturing, design fundamentals, material selection, tolerances, and application-specific mechanical concepts.");
            tips.add("Be ready to explain CAD models, analysis assumptions, testing steps, and practical trade-offs in design or production.");
        } else if (detectedSkills.contains("Java") || role.contains("java")) {
            tips.add("Practice Java, Spring Boot, REST API design, JPA/Hibernate, and SQL interview questions.");
        } else if (detectedSkills.contains("React") || role.contains("frontend")) {
            tips.add("Practice React component design, hooks, state flow, API integration, and JavaScript fundamentals.");
        } else if (role.contains("devops") || role.contains("cloud")) {
            tips.add("Practice Docker, CI/CD, Linux, AWS concepts, and troubleshooting scenarios.");
        }

        return tips;
    }

    private static boolean containsAny(String lower, String... tokens) {
        for (String token : tokens) {
            if (lower.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isMechanicalRole(String role) {
        return role.contains("mechanical")
                || role.contains("automobile")
                || role.contains("automotive")
                || role.contains("vehicle")
                || role.contains("manufacturing")
                || role.contains("production")
                || role.contains("quality");
    }

    private static String normalizedRole(String targetRole) {
        return targetRole == null ? "" : targetRole.toLowerCase(Locale.ROOT).trim();
    }

    private static String toBulletBlock(List<String> items) {
        return items.stream()
                .filter(item -> item != null && !item.isBlank())
                .map(item -> "- " + item)
                .collect(Collectors.joining("\n"));
    }

    private static String joinSkills(Set<String> skills, int limit) {
        return skills.stream().limit(limit).collect(Collectors.joining(", "));
    }

    private static String formatScore(double value) {
        return String.format(Locale.ROOT, "%.1f/10", value);
    }

    private static double roundScore(double score) {
        return Math.max(2.5, Math.min(9.8, Math.round(score * 10.0) / 10.0));
    }

    private static Map<String, List<String>> buildRoleSkills() {
        Map<String, List<String>> roleSkills = new LinkedHashMap<>();

        roleSkills.put("automobile", List.of("AutoCAD", "CATIA", "SolidWorks", "ANSYS", "Vehicle Dynamics", "Powertrain", "Engine Testing", "Manufacturing", "Quality Control", "GD&T"));
        roleSkills.put("automotive", List.of("AutoCAD", "CATIA", "SolidWorks", "ANSYS", "Vehicle Dynamics", "Powertrain", "Engine Testing", "Manufacturing", "Quality Control", "GD&T"));
        roleSkills.put("mechanical", List.of("AutoCAD", "SolidWorks", "CATIA", "ANSYS", "Thermodynamics", "Fluid Mechanics", "Manufacturing", "GD&T", "Quality Control", "Maintenance"));
        roleSkills.put("design engineer", List.of("AutoCAD", "SolidWorks", "CATIA", "CAD", "CAE", "ANSYS", "GD&T", "Design Validation"));
        roleSkills.put("production", List.of("Manufacturing", "Production Planning", "Lean Manufacturing", "Six Sigma", "Quality Control", "CNC", "Maintenance"));
        roleSkills.put("quality", List.of("Quality Control", "Quality Assurance", "Root Cause Analysis", "Six Sigma", "PFMEA", "DFMEA", "Manufacturing"));

        roleSkills.put("java", List.of("Java", "Spring Boot", "Spring Security", "JPA", "Hibernate", "REST", "PostgreSQL", "Docker", "Git", "AWS"));
        roleSkills.put("spring", List.of("Java", "Spring Boot", "Spring Security", "JPA", "Hibernate", "REST", "Microservices", "Docker", "Git"));
        roleSkills.put("backend", List.of("Java", "Spring Boot", "REST", "SQL", "PostgreSQL", "Docker", "Git", "AWS"));
        roleSkills.put("full stack", List.of("JavaScript", "React", "Node.js", "REST", "SQL", "Docker", "Git", "AWS"));
        roleSkills.put("frontend", List.of("JavaScript", "TypeScript", "React", "HTML", "CSS", "Git", "REST"));
        roleSkills.put("react", List.of("JavaScript", "TypeScript", "React", "HTML", "CSS", "Git", "REST"));
        roleSkills.put("devops", List.of("Docker", "Kubernetes", "AWS", "Linux", "Terraform", "CI/CD", "Jenkins", "GitHub Actions"));
        roleSkills.put("cloud", List.of("AWS", "Docker", "Kubernetes", "Terraform", "Linux", "CI/CD", "Git"));
        roleSkills.put("data", List.of("Python", "SQL", "Git", "AWS"));

        return roleSkills;
    }

    private record ResumeSignals(
            Set<String> detectedSkills,
            boolean hasEmail,
            boolean hasPhone,
            boolean hasLinkedIn,
            boolean hasGithub,
            boolean hasExperience,
            boolean hasProjects,
            boolean hasEducation,
            boolean hasMetrics
    ) {
    }
}
