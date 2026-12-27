/**
 * In-app notifications for the administrator, delivered live over Server-Sent Events, and news for students
 * (a review, an accepted payment), shown on the site and sent by email.
 * Listens to events from other modules (e.g. a new payment to review); nothing depends on it.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Notifications")
package com.ryan.personal_website_backend.notification;
