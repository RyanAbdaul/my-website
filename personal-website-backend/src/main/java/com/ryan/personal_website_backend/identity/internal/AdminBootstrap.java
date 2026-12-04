package com.ryan.personal_website_backend.identity.internal;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Creates the first administrator from {@code app.bootstrap-admin.*} when no admin exists yet. */
@Component
@RequiredArgsConstructor
class AdminBootstrap implements ApplicationRunner {

    private final UserRepo userRepo;
    private final StudentDirectoryImpl studentDirectory;

    @Value("${app.bootstrap-admin.email:}")
    private String email;

    @Value("${app.bootstrap-admin.password:}")
    private String password;

    @Value("${app.bootstrap-admin.name:Initial Administrator}")
    private String name;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(email) && !StringUtils.hasText(password)) return;
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            throw new IllegalStateException(
                    "Both app.bootstrap-admin.email and app.bootstrap-admin.password must be configured");
        }
        if (password.length() < 8) {
            throw new IllegalStateException("The bootstrap admin password must be at least 8 characters long");
        }
        if (userRepo.existsByAuthorities_Authority(Role.ADMIN.authority())) return;

        Student admin = studentDirectory.createStudentAccount(name, email, password, Role.ADMIN);
        admin.getUser().setDisplayName(name);
    }
}
