package com.ryan.personal_website_backend.portfolio.internal;

import com.ryan.personal_website_backend.shared.Localized;
import java.util.UUID;

public record ResponseProjectDTO(UUID id, @Localized String title, @Localized String description, String imagePath, String projectUrl, String repoUrl, String[] technologies, Integer displayOrder) {}
