package com.ryan.personal_website_backend.portfolio.internal;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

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
}
