package com.ryan.personal_website_backend.site.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * The two pictures in the home-page hero (the character and the sword) and where they sit.
 * Positions are percentages of the square art box so they look the same on every screen size:
 * {@code x}/{@code y} is the picture's centre, {@code width} its width, {@code rotation} in degrees.
 * A null image URL means "use the built-in picture".
 */
@Entity
@Table(name = "site_hero")
@Getter
@Setter
@NoArgsConstructor
class HeroSettings {

    static final int SINGLETON_ID = 1;

    @Id
    private Integer id = SINGLETON_ID;

    @Column(name = "character_image_url")
    private String characterImageUrl;
    @Column(name = "character_x", nullable = false)
    private double characterX;
    @Column(name = "character_y", nullable = false)
    private double characterY;
    @Column(name = "character_width", nullable = false)
    private double characterWidth;
    @Column(name = "character_rotation", nullable = false)
    private double characterRotation;

    @Column(name = "sword_image_url")
    private String swordImageUrl;
    @Column(name = "sword_x", nullable = false)
    private double swordX;
    @Column(name = "sword_y", nullable = false)
    private double swordY;
    @Column(name = "sword_width", nullable = false)
    private double swordWidth;
    @Column(name = "sword_rotation", nullable = false)
    private double swordRotation;
    @Column(name = "sword_visible", nullable = false)
    private boolean swordVisible;
    @Column(name = "sword_float", nullable = false)
    private boolean swordFloat;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
