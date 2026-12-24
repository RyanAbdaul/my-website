package com.ryan.personal_website_backend.portfolio.internal;

import com.ryan.personal_website_backend.shared.Localized;

import java.time.LocalDate;
import java.util.UUID;

/** See {@link CreateProjectDTO}. */
public record ResponseProjectDTO(UUID id, @Localized String title, @Localized String description, String imagePath, String projectUrl, String repoUrl, String[] technologies, Integer displayOrder,
                                 @Localized String role, LocalDate startedOn, LocalDate finishedOn, @Localized String purpose, @Localized.Each String[] highlights, @Localized.Each String[] features,
                                 @Localized String howBuilt, @Localized String challenge, @Localized String learned, String[] screenshots, String videoUrl) {

    static ResponseProjectDTO of(Project p) {
        return new ResponseProjectDTO(p.getId(), p.getTitle(), p.getDescription(), p.getImagePath(), p.getProjectUrl(), p.getRepoUrl(), p.getTechnologies(), p.getDisplayOrder(),
                p.getRole(), p.getStartedOn(), p.getFinishedOn(), p.getPurpose(), p.getHighlights(), p.getFeatures(),
                p.getHowBuilt(), p.getChallenge(), p.getLearned(), p.getScreenshots(), p.getVideoUrl());
    }
}
