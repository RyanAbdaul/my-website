package com.ryan.personal_website_backend.portfolio.internal;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "projects")
@Getter
@Setter
@NoArgsConstructor
public class Project {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(nullable = false) private String title;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(name = "image_path") private String imagePath;
    /** The live site. A project has this, {@link #repoUrl}, or both. */
    @Column(name = "project_url") private String projectUrl;
    @Column(name = "repo_url") private String repoUrl;
    @Column(nullable = false, columnDefinition = "TEXT[]") private String[] technologies = {};
    @Column(name = "display_order", nullable = false) private Integer displayOrder;

    // The project's own page. What is empty doesn't show.
    @Column(length = 200) private String role;
    @Column(name = "started_on") private LocalDate startedOn;
    @Column(name = "finished_on") private LocalDate finishedOn;
    @Column(columnDefinition = "TEXT") private String purpose;
    @Column(nullable = false, columnDefinition = "TEXT[]") private String[] highlights = {};
    @Column(nullable = false, columnDefinition = "TEXT[]") private String[] features = {};
    @Column(name = "how_built", columnDefinition = "TEXT") private String howBuilt;
    @Column(columnDefinition = "TEXT") private String challenge;
    @Column(columnDefinition = "TEXT") private String learned;
    @Column(nullable = false, columnDefinition = "TEXT[]") private String[] screenshots = {};
    @Column(name = "video_url", length = 1000) private String videoUrl;
}
