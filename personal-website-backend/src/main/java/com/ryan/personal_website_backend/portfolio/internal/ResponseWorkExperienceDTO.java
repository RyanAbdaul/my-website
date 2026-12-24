package com.ryan.personal_website_backend.portfolio.internal;

import com.ryan.personal_website_backend.shared.Localized;
import java.time.LocalDate;
import java.util.UUID;

public record ResponseWorkExperienceDTO(UUID id, String company, @Localized String role, LocalDate startDate, LocalDate endDate, @Localized String summary, @Localized.Each String[] highlights) {}
