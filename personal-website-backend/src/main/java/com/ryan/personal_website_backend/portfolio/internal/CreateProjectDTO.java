package com.ryan.personal_website_backend.portfolio.internal;

import com.ryan.personal_website_backend.shared.WebLink;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateProjectDTO(
        @NotBlank String title,
        String description,
        String imagePath,
        @Size(max = 1000) @Pattern(regexp = WebLink.PATTERN, message = WebLink.MESSAGE) String projectUrl,
        @Size(max = 1000) @Pattern(regexp = WebLink.PATTERN, message = WebLink.MESSAGE) String repoUrl,
        List<String> technologies,
        Integer displayOrder
) {}
