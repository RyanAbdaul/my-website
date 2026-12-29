package com.ryan.personal_website_backend.identity.internal;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Access rules, in one place:
 * <ul>
 *   <li>{@code /admin/**} and {@code /linkedin/**} — administrator only.</li>
 *   <li>A short list of read-only public pages (catalog, articles, portfolio) — anyone.</li>
 *   <li>Everything else — any signed-in user, acting only on their own data
 *       (endpoints resolve "who" from the token, never from an id in the URL).</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
class SecurityConfig {

    private static final String[] PUBLIC_GET = {
            "/courses", "/courses/**", "/paths", "/paths/*",
            "/sections/course/*/content",
            "/reviews/course/*",
            "/course-certificates/*",
            "/articles", "/articles/**", "/tags", "/tags/**",
            "/auth/options",
            "/projects", "/projects/*", "/work-experiences", "/certificates", "/profile",
            "/payments/methods", "/payments/services/*",
            "/site/hero", "/site/pins", "/site/social", "/site/status",
            "/events", "/events/*",
            "/services", "/services/requests/*", "/services/requests/*/messages/*/files/*",
            "/feeds", "/feeds/**",
            "/uploads/**",
            "/actuator/health", "/actuator/info",
            "/v3/api-docs", "/v3/api-docs/**", "/scalar.html",
            // LinkedIn redirects the browser here without our JWT after OAuth consent.
            "/linkedin/callback",
    };

    @Value("${app.public-site-url}")
    private String publicSiteUrl;

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService,
                                            UserDetailsService userDetailsService) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        // Async (SSE) and error dispatches re-enter the chain; the original request was already checked.
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.GET, PUBLIC_GET).permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/students", "/auth/login", "/site/events",
                                "/auth/password-reset", "/auth/password-reset/confirm",
                                // Whoever has the link of a request; its random id is the key.
                                "/payments/services/*", "/services/requests/*/messages", "/services/requests/*/agree",
                                "/services/requests/*/changes", "/services/requests/*/changes/preview", "/services/requests/*/changes/*/answer").permitAll()
                        .requestMatchers("/admin/**", "/linkedin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, userDetailsService),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    UserDetailsService userDetailsService(UserRepo userRepo) {
        return email -> userRepo.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown account"));
    }

    @Bean
    AuthenticationManager authenticationManager(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(publicSiteUrl));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
