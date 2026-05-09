package com.resumeanalyzer.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Configuration
@Slf4j
public class FrontendResourceConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String[] locations = resolveFrontendLocations();
        if (locations.length == 0) {
            return;
        }

        registry.addResourceHandler("/**")
                .addResourceLocations(locations);
    }

    private String[] resolveFrontendLocations() {
        List<String> locations = new ArrayList<>();

        for (Path candidate : List.of(
                Path.of("frontend-react", "build"),
                Path.of("resume-final", "frontend-react", "build"),
                Path.of("frontend"),
                Path.of("resume-final", "frontend")
        )) {
            Path absolute = candidate.toAbsolutePath().normalize();
            if (Files.isDirectory(absolute)) {
                locations.add(absolute.toUri().toString());
            }
        }

        if (locations.isEmpty()) {
            log.warn("No frontend directory found. Checked for frontend-react/build and frontend in the current and parent workspace.");
        } else {
            log.info("Serving frontend assets from: {}", locations);
        }

        return locations.toArray(String[]::new);
    }
}
