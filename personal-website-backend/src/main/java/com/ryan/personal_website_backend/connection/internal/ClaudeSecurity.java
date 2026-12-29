package com.ryan.personal_website_backend.connection.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.RateLimitExceededException;
import com.ryan.personal_website_backend.shared.VisitorAddress;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.IpAddressMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * The rules for {@code /mcp}, apart from everybody else's in {@code SecurityConfig}: only a key opens it, never a
 * sign-in, and a key opens nothing else. It isn't an admin either, so closing the site stops Claude too.
 */
@Configuration
class ClaudeSecurity {

    /** Both roles for a key that may change things, only the first for one that reads. */
    static final String READS = "ROLE_CLAUDE", CHANGES = "ROLE_CLAUDE_CHANGES";

    @Bean
    @Order(1)
    SecurityFilterChain claudeSecurityFilterChain(HttpSecurity http, ClaudeKeys keys, @Value("${app.claude.allowed-from}") List<String> allowedFrom) throws Exception {
        return http
                .securityMatcher("/mcp", "/mcp/**")
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exception -> exception.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        .anyRequest().hasAuthority(READS))
                // Not a bean, or it would run for the whole site.
                .addFilterBefore(new KeyFilter(keys, allowedFrom.stream().filter(range -> !range.isBlank()).map(range -> new IpAddressMatcher(range.trim())).toList()),
                        UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    private static final class KeyFilter extends OncePerRequestFilter {

        private static final String BEARER = "Bearer ";
        private final ClaudeKeys keys;
        private final List<IpAddressMatcher> allowedFrom;

        private KeyFilter(ClaudeKeys keys, List<IpAddressMatcher> allowedFrom) {
            this.keys = keys;
            this.allowedFrom = allowedFrom;
        }

        @Override
        protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain chain) throws ServletException, IOException {
            if (!comesFromClaude(request)) {
                response.setStatus(HttpStatus.FORBIDDEN.value());
                return;
            }
            String header = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (header != null && header.startsWith(BEARER)) {
                Optional<ClaudeKey> key;
                try {
                    key = keys.use(header.substring(BEARER.length()).trim());
                } catch (RateLimitExceededException tooMany) {
                    response.setStatus(tooMany.status().value());
                    return;
                }
                key.ifPresent(found -> {
                    String name = "Claude (" + found.name() + ")";
                    var roles = found.canChange() ? AuthorityUtils.createAuthorityList(READS, CHANGES) : AuthorityUtils.createAuthorityList(READS);
                    SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(name, null, roles));
                    request.setAttribute(ActivityNote.ACTOR, name);
                });
            }
            chain.doFilter(request, response);
        }

        /** Through the site's worker the real address is only a header, which anyone with a worker could make up. */
        private boolean comesFromClaude(HttpServletRequest request) {
            if (allowedFrom.isEmpty()) return true;
            VisitorAddress from = VisitorAddress.of(request);
            if (from.gateway() != null) return false;
            try {
                return allowedFrom.stream().anyMatch(range -> range.matches(from.own()));
            } catch (IllegalArgumentException notAnAddress) {
                return false;
            }
        }
    }
}
