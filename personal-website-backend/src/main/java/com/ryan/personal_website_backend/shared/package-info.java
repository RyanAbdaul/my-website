/**
 * Shared kernel: cross-cutting building blocks every module may use
 * (error types, rate limiting, file storage, paging).
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "Shared kernel",
        type = org.springframework.modulith.ApplicationModule.Type.OPEN
)
package com.ryan.personal_website_backend.shared;
