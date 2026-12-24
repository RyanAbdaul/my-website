package com.ryan.personal_website_backend.identity.internal;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * A login account. Every account has a {@link Student} record; the site owner additionally
 * holds {@code ROLE_ADMIN} and the public profile fields (display name, headline, ...).
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Timestamp createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Timestamp updatedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_authorities", joinColumns = @JoinColumn(name = "user_id"))
    private List<Authority> authorities = new ArrayList<>();

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Student student;

    @Column(name = "display_name")
    private String displayName;

    private String headline;

    @Column(columnDefinition = "TEXT")
    private String biography;

    @Column(name = "photo_url", columnDefinition = "TEXT")
    private String photoUrl;

    /** On the About page, in % of the photo's square place. Null: the usual, see {@link PhotoPlace}. */
    @Column(name = "photo_size")
    private Double photoSize;

    @Column(name = "photo_x")
    private Double photoX;

    @Column(name = "photo_y")
    private Double photoY;

    /** Whether the small character walks down the timeline on the About page. */
    @Column(name = "animated_timeline", nullable = false)
    private boolean animatedTimeline = true;

    @Column(name = "cv_url", columnDefinition = "TEXT")
    private String cvUrl;

    @Column(name = "linkedin_url", columnDefinition = "TEXT")
    private String linkedinUrl;

    @Column(name = "github_url", columnDefinition = "TEXT")
    private String githubUrl;

    /** Sign-ins from before this moment are refused. Null: all are fine. */
    @Column(name = "sessions_valid_from")
    private Instant sessionsValidFrom;

    User(String email, String encodedPassword, Role role) {
        this.email = email;
        this.password = encodedPassword;
        this.authorities = new ArrayList<>(List.of(new Authority(role.authority())));
    }

    public boolean isAdmin() {
        return authorities != null && authorities.stream()
                .anyMatch(authority -> Role.ADMIN.authority().equals(authority.getAuthority()));
    }

    public Role role() {
        return isAdmin() ? Role.ADMIN : Role.STUDENT;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities == null ? List.of() : authorities;
    }

    @Override
    public String getUsername() {
        return email;
    }
}
