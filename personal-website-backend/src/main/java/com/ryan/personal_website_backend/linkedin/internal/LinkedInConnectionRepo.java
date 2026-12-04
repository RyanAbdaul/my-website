package com.ryan.personal_website_backend.linkedin.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface LinkedInConnectionRepo extends JpaRepository<LinkedInConnection, UUID> { }
