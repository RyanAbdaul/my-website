package com.ryan.personal_website_backend.portfolio.internal;

import java.util.UUID;

public record ResponseProjectDTO(UUID id, String title, String description, String imagePath, String projectUrl, String repoUrl, String[] technologies, Integer displayOrder) {}
