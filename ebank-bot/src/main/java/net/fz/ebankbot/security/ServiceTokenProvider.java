package net.fz.ebankbot.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

/** Obtient (et met en cache) un jeton OAuth 2.0 "client_credentials" aupres de Keycloak. */
@Slf4j
@Component
public class ServiceTokenProvider {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final String tokenUrl;
    private final String clientId;
    private final String clientSecret;

    private volatile String token;
    private volatile Instant expiresAt = Instant.EPOCH;

    public ServiceTokenProvider(@Value("${keycloak.token-url}") String tokenUrl,
                                @Value("${keycloak.client-id}") String clientId,
                                @Value("${keycloak.client-secret}") String clientSecret) {
        this.tokenUrl = tokenUrl;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    /** Retourne un jeton valide, ou null si Keycloak est injoignable. */
    public synchronized String getToken() {
        if (token != null && Instant.now().isBefore(expiresAt.minusSeconds(30))) {
            return token;
        }
        try {
            String form = "grant_type=client_credentials"
                    + "&client_id=" + URLEncoder.encode(clientId, StandardCharsets.UTF_8)
                    + "&client_secret=" + URLEncoder.encode(clientSecret, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder(URI.create(tokenUrl))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.error("Keycloak a refuse le jeton de service : HTTP {}", response.statusCode());
                return null;
            }
            JsonNode json = MAPPER.readTree(response.body());
            token = json.path("access_token").asText();
            expiresAt = Instant.now().plusSeconds(json.path("expires_in").asLong(60));
            return token;
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.error("Impossible d'obtenir le jeton de service Keycloak : {}", e.getMessage());
            return null;
        }
    }
}
