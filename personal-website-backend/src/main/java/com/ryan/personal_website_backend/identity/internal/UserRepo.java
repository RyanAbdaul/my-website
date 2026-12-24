package com.ryan.personal_website_backend.identity.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface UserRepo extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByAuthorities_Authority(String authority);

    Optional<User> findFirstByAuthorities_AuthorityAndDisplayNameIsNotNullOrderByCreatedAtAsc(String authority);
}
