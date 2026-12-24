package com.ryan.personal_website_backend.linkedin.internal;

import com.ryan.personal_website_backend.article.ArticleLookup;
import com.ryan.personal_website_backend.article.ArticlePublished;
import com.ryan.personal_website_backend.article.ArticleSnapshot;
import org.springframework.modulith.events.ApplicationModuleListener;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LinkedInPublicationService {

    private static final String NOT_CONNECTED = "NOT_CONNECTED";
    private static final String PENDING = "PENDING";
    private static final String PUBLISHED = "PUBLISHED";
    private static final String FAILED = "FAILED";

    private final LinkedInConnectionRepo connectionRepo;
    private final LinkedInPublicationRepo publicationRepo;
    private final ArticleLookup articleLookup;
    private final LinkedInTokenCipher tokenCipher;
    private final LinkedInPoster poster;
    private final RestClient restClient = RestClient.create();

    @Value("${app.linkedin.client-id:}")
    private String clientId;

    @Value("${app.linkedin.client-secret:}")
    private String clientSecret;

    @Value("${app.linkedin.redirect-uri:}")
    private String redirectUri;

    public LinkedInConnectionResponse connectionStatus() {
        LinkedInConnection connection = connectionRepo.findAll()
                .stream()
                .findFirst()
                .orElse(null);

        boolean connected = connection != null
                && connection.getEncryptedAccessToken() != null
                && connection.getAccessTokenExpiresAt() != null
                && connection.getAccessTokenExpiresAt()
                .toInstant()
                .isAfter(Instant.now());

        return new LinkedInConnectionResponse(
                isConfigured(),
                connected,
                connection == null ? null : connection.getPersonUrn(),
                connection == null || connection.getAccessTokenExpiresAt() == null
                        ? null
                        : connection.getAccessTokenExpiresAt().toInstant()
        );
    }

    public String authorizationUrl() {
        requireConfigured();

        LinkedInConnection connection = connectionRepo.findAll()
                .stream()
                .findFirst()
                .orElseGet(LinkedInConnection::new);

        connection.setOauthState(UUID.randomUUID().toString());

        connection.setOauthStateExpiresAt(
                Timestamp.from(
                        Instant.now().plus(10, ChronoUnit.MINUTES)
                )
        );

        connectionRepo.save(connection);

        return "https://www.linkedin.com/oauth/v2/authorization"
                + "?response_type=code"
                + "&client_id=" + encode(clientId)
                + "&redirect_uri=" + encode(redirectUri)
                + "&state=" + encode(connection.getOauthState())
                + "&scope=" + encode("openid profile w_member_social");
    }

    public void completeAuthorization(String code, String state) {
        requireConfigured();

        LinkedInConnection connection = connectionRepo.findAll()
                .stream()
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No LinkedIn authorization request is pending"
                        )
                );

        if (connection.getOauthState() == null
                || !connection.getOauthState().equals(state)
                || connection.getOauthStateExpiresAt() == null
                || connection.getOauthStateExpiresAt()
                .toInstant()
                .isBefore(Instant.now())) {

            throw new IllegalArgumentException(
                    "The LinkedIn authorization request is invalid or has expired"
            );
        }

        /*
         * Exchange authorization code for access token.
         *
         * LinkedIn requires:
         * Content-Type: application/x-www-form-urlencoded
         */
        MultiValueMap<String, String> form =
                new LinkedMultiValueMap<>();

        form.add("grant_type", "authorization_code");
        form.add("code", code);
        form.add("redirect_uri", redirectUri);
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        Map<?, ?> token = restClient.post()
                .uri("https://www.linkedin.com/oauth/v2/accessToken")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(Map.class);

        String accessToken = requiredString(token, "access_token");

        Number expiresIn = (Number) token.get("expires_in");

        /*
         * Get LinkedIn member information.
         *
         * OpenID Connect userinfo endpoint.
         */
        Map<?, ?> profile = restClient.get()
                .uri("https://api.linkedin.com/v2/userinfo")
                .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + accessToken
                )
                .retrieve()
                .body(Map.class);

        /*
         * Store the access token encrypted.
         */
        connection.setEncryptedAccessToken(
                tokenCipher.encrypt(accessToken)
        );

        /*
         * LinkedIn's userinfo response contains "sub",
         * which is the member's subject identifier.
         */
        connection.setPersonUrn(
                "urn:li:person:" + requiredString(profile, "sub")
        );

        connection.setAccessTokenExpiresAt(
                Timestamp.from(
                        Instant.now().plus(
                                expiresIn == null
                                        ? 60
                                        : expiresIn.longValue(),
                                ChronoUnit.SECONDS
                        )
                )
        );

        connection.setOauthState(null);
        connection.setOauthStateExpiresAt(null);

        connectionRepo.save(connection);
    }

    /** New articles are shared automatically; LinkedIn being down must never affect publishing the article. */
    @ApplicationModuleListener
    void onArticlePublished(ArticlePublished event) {
        try {
            publish(event.articleId());
        } catch (Exception ignored) {
            // The failure is persisted by publish;
            // article publishing must never fail because LinkedIn is unavailable.
        }
    }

    @Transactional
    public LinkedInPublicationResponse publish(UUID articleId) {

        ArticleSnapshot article = articleLookup.find(articleId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Article not found")
                );

        LinkedInPublication publication =
                publicationRepo.findByArticleId(articleId)
                        .orElseGet(() -> {
                            LinkedInPublication created =
                                    new LinkedInPublication();

                            created.setArticleId(articleId);

                            return created;
                        });

        if (PUBLISHED.equals(publication.getStatus())) {
            return response(publication);
        }

        LinkedInConnection connection = connectionRepo.findAll()
                .stream()
                .findFirst()
                .orElse(null);

        if (connection == null
                || connection.getEncryptedAccessToken() == null
                || connection.getAccessTokenExpiresAt() == null
                || connection.getAccessTokenExpiresAt()
                .toInstant()
                .isBefore(Instant.now())) {

            publication.setStatus(NOT_CONNECTED);

            publication.setFailureMessage(
                    "Connect a valid LinkedIn account before publishing."
            );

            return response(
                    publicationRepo.save(publication)
            );
        }

        publication.setStatus(PENDING);
        publication.setFailureMessage(null);

        publicationRepo.save(publication);

        try {

            String postUrn = poster.post(
                    article,
                    connection.getPersonUrn(),
                    tokenCipher.decrypt(
                            connection.getEncryptedAccessToken()
                    )
            );

            publication.setStatus(PUBLISHED);

            publication.setLinkedInPostUrn(postUrn);

            publication.setPublishedAt(
                    Timestamp.from(Instant.now())
            );

        } catch (Exception exception) {

            publication.setStatus(FAILED);

            publication.setFailureMessage(
                    message(exception)
            );
        }

        return response(
                publicationRepo.save(publication)
        );
    }

    public LinkedInPublicationResponse publicationStatus(
            UUID articleId
    ) {
        return publicationRepo.findByArticleId(articleId)
                .map(this::response)
                .orElse(
                        new LinkedInPublicationResponse(
                                articleId,
                                NOT_CONNECTED,
                                null,
                                "No LinkedIn publish attempt exists yet.",
                                null
                        )
                );
    }

    private LinkedInPublicationResponse response(
            LinkedInPublication publication
    ) {
        return new LinkedInPublicationResponse(
                publication.getArticleId(),
                publication.getStatus(),
                publication.getLinkedInPostUrn(),
                publication.getFailureMessage(),
                publication.getPublishedAt() == null
                        ? null
                        : publication.getPublishedAt().toInstant()
        );
    }

    private boolean isConfigured() {
        return clientId != null
                && !clientId.isBlank()
                && clientSecret != null
                && !clientSecret.isBlank()
                && tokenCipher.isConfigured();
    }

    private void requireConfigured() {
        if (!isConfigured()) {
            throw new IllegalStateException(
                    "Set LINKEDIN_CLIENT_ID, LINKEDIN_CLIENT_SECRET, "
                            + "and a 32-byte LINKEDIN_TOKEN_ENCRYPTION_KEY "
                            + "before connecting LinkedIn"
            );
        }
    }

    private static String requiredString(
            Map<?, ?> values,
            String key
    ) {
        Object value = values == null
                ? null
                : values.get(key);

        if (!(value instanceof String text)
                || text.isBlank()) {

            throw new IllegalStateException(
                    "LinkedIn response did not include " + key
            );
        }

        return text;
    }

    private static String encode(String value) {
        return URLEncoder.encode(
                value,
                StandardCharsets.UTF_8
        );
    }

    private static String message(Exception exception) {
        String value = exception.getMessage();

        return value == null
                ? "LinkedIn rejected the publish request."
                : value.substring(
                0,
                Math.min(value.length(), 1000)
        );
    }
}
