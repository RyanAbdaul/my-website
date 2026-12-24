package com.ryan.personal_website_backend.portfolio.internal;

import com.ryan.personal_website_backend.shared.WebLink;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/**
 * Everything after {@code displayOrder} is for the project's own page, and optional.
 *
 * @param purpose     what it is for, and for whom
 * @param highlights  its best parts; "Name: explanation" shows the name as a title
 * @param challenge   the hardest part, and how it was solved
 * @param screenshots uploaded pictures, in the order they are shown
 * @param videoUrl    a recording of the project
 */
public record CreateProjectDTO(
        @NotBlank String title,
        String description,
        String imagePath,
        @Size(max = 1000) @Pattern(regexp = WebLink.PATTERN, message = WebLink.MESSAGE) String projectUrl,
        @Size(max = 1000) @Pattern(regexp = WebLink.PATTERN, message = WebLink.MESSAGE) String repoUrl,
        List<String> technologies,
        Integer displayOrder,
        @Size(max = 200) String role,
        LocalDate startedOn,
        LocalDate finishedOn,
        @Size(max = 5000) String purpose,
        @Size(max = 30) List<@Size(max = 1000) String> highlights,
        @Size(max = 100) List<@Size(max = 1000) String> features,
        @Size(max = 10_000) String howBuilt,
        @Size(max = 10_000) String challenge,
        @Size(max = 10_000) String learned,
        @Size(max = 20) List<@Size(max = 1000) @Pattern(regexp = "^(/api/uploads/|https?://)\\S+$", message = "must be an uploaded picture") String> screenshots,
        @Size(max = 1000) @Pattern(regexp = WebLink.PATTERN, message = WebLink.MESSAGE) String videoUrl
) {}
