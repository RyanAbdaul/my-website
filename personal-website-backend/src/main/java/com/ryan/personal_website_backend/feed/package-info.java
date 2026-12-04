/**
 * Feeds: a vertical, TikTok-style feed of the owner's YouTube Shorts with tags, an optional
 * related course and comments from signed-in students. Uses only the public APIs of
 * {@code course} ({@link com.ryan.personal_website_backend.course.CourseCatalog}) and
 * {@code identity} ({@link com.ryan.personal_website_backend.identity.StudentDirectory}).
 */
@org.springframework.modulith.ApplicationModule(displayName = "Feeds (YouTube Shorts)")
package com.ryan.personal_website_backend.feed;
