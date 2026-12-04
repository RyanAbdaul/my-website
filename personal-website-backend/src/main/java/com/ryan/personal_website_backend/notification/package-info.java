/**
 * In-app notifications for the administrator, delivered live over Server-Sent Events.
 * Listens to events from other modules (e.g. a new payment to review); nothing depends on it.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Admin notifications")
package com.ryan.personal_website_backend.notification;
