package com.voyagecraft.gateway;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Boots the real gateway with no Eureka. A request that passes the JWT filter is routed to lb://...,
 * finds no instance and gets 503 — which proves authentication succeeded and routing was attempted.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eureka.client.enabled=false", "spring.cloud.discovery.enabled=false"})
@AutoConfigureWebTestClient
class GatewayRoutingIntegrationTest {

    @Autowired
    private WebTestClient client;

    @Value("${jwt.secret}")
    private String secret;

    private String token() {
        return Jwts.builder().subject("alice").claim("role", "TRAVELER")
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
    }

    @Test
    void protectedRouteWithoutTokenIs401() {
        client.get().uri("/api/bookings/my").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void protectedRouteWithTokenIsRouted() {
        client.get().uri("/api/bookings/my").header("Authorization", "Bearer " + token())
                .exchange().expectStatus().isEqualTo(503);
    }

    @Test
    void internalEndpointIsForbidden() {
        client.post().uri("/api/packages/internal/1/reserve?seats=1").header("Authorization", "Bearer " + token())
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void routesAreRegistered() {
        client.get().uri("/actuator/gateway/routes").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$[?(@.route_id=='booking-service')]").exists();
    }

    @Test
    void travelerPortalIsServed() {
        client.get().uri("/index.html").exchange().expectStatus().isOk();
    }

    @Test
    void portalRootIsNeverCached() {
        client.get().uri("/").exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Cache-Control", "no-store");
    }

    @Test
    void pagesIgnoreNotModifiedChecksSoARedeployIsAlwaysSeen() {
        client.get().uri("/connections.html")
                .header("If-Modified-Since", "Thu, 01 Jan 2099 00:00:00 GMT")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Cache-Control", "no-store")
                .expectHeader().doesNotExist("Last-Modified");
    }
}
