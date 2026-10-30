package com.voyagecraft.gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthenticationFilterTest {

    private static final String SECRET = "GatewayUnitTestSecretKeyLongEnoughForHmacSha256!";

    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(new JwtValidator(SECRET));

    /** Captures the request that reaches the downstream chain (null if the filter blocked it). */
    private final AtomicReference<ServerHttpRequest> forwarded = new AtomicReference<>();
    private final GatewayFilterChain chain = exchange -> {
        forwarded.set(exchange.getRequest());
        return Mono.empty();
    };

    private static String token(String user, String role, String secret) {
        return Jwts.builder().subject(user).claim("role", role)
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
    }

    private ServerWebExchange run(MockServerHttpRequest.BaseBuilder<?> request) {
        MockServerWebExchange exchange = MockServerWebExchange.from(request.build());
        filter.filter(exchange, chain).block();
        return exchange;
    }

    @Test
    void validTokenForwardsIdentityHeaders() {
        run(MockServerHttpRequest.get("/api/bookings/my")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("alice", "TRAVELER", SECRET)));

        assertThat(forwarded.get()).isNotNull();
        assertThat(forwarded.get().getHeaders().getFirst("X-User-Name")).isEqualTo("alice");
        assertThat(forwarded.get().getHeaders().getFirst("X-User-Role")).isEqualTo("TRAVELER");
    }

    @Test
    void missingTokenOnProtectedRouteIs401() {
        ServerWebExchange exchange = run(MockServerHttpRequest.post("/api/bookings"));

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(forwarded.get()).isNull();
    }

    @Test
    void tokenSignedWithWrongKeyIs401() {
        ServerWebExchange exchange = run(MockServerHttpRequest.get("/api/payments")
                .header(HttpHeaders.AUTHORIZATION, "Bearer "
                        + token("mallory", "ADMIN", "SomeOtherSecretKeyThatIsLongEnoughForHmac256!!")));

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void spoofedIdentityHeadersAreStripped() {
        run(MockServerHttpRequest.get("/api/packages").header("X-User-Role", "ADMIN"));

        assertThat(forwarded.get()).isNotNull();
        assertThat(forwarded.get().getHeaders().containsKey("X-User-Role")).isFalse();
    }

    @Test
    void internalEndpointsAreBlocked() {
        ServerWebExchange exchange = run(MockServerHttpRequest.post("/api/packages/internal/1/reserve?seats=5")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("admin", "ADMIN", SECRET)));

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void tokenQueryParamWorksForEventStreams() {
        run(MockServerHttpRequest.get("/api/bookings/stream?token=" + token("alice", "TRAVELER", SECRET)));

        assertThat(forwarded.get().getHeaders().getFirst("X-User-Name")).isEqualTo("alice");
    }

    @Test
    void publicRoutes() {
        assertThat(JwtAuthenticationFilter.isPublic(org.springframework.http.HttpMethod.POST, "/auth/login")).isTrue();
        assertThat(JwtAuthenticationFilter.isPublic(org.springframework.http.HttpMethod.GET, "/api/packages/3")).isTrue();
        assertThat(JwtAuthenticationFilter.isPublic(org.springframework.http.HttpMethod.POST, "/api/packages")).isFalse();
        assertThat(JwtAuthenticationFilter.isPublic(org.springframework.http.HttpMethod.GET, "/api/bookings/my")).isFalse();
    }
}
