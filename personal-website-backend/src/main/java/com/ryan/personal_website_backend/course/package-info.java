/**
 * Courses: catalog, curriculum (course → section → unit → lesson), enrollments/access,
 * learning progress, reviews and free-access codes.
 * Other modules use {@link com.ryan.personal_website_backend.course.CourseCatalog} and
 * {@link com.ryan.personal_website_backend.course.CourseAccess}, and {@link com.ryan.personal_website_backend.course.PathSales}
 * to sell a path.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Courses & learning")
package com.ryan.personal_website_backend.course;
