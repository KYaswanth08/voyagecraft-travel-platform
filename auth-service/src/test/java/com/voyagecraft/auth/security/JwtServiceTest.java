package com.voyagecraft.auth.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET = "UnitTestSecretKeyThatIsLongEnoughForHmacSha256!!";

    private final JwtService jwtService = new JwtService(SECRET, 60_000);

    @Test
    void generatedTokenCarriesUsernameAndRole() {
        String token = jwtService.generateToken("alice", "TRAVELER");

        Claims claims = jwtService.parse(token).orElseThrow();
        assertThat(claims.getSubject()).isEqualTo("alice");
        assertThat(claims.get("role", String.class)).isEqualTo("TRAVELER");
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwtService.generateToken("alice", "TRAVELER");
        String[] parts = token.split("\\.");
        // Swap in a payload claiming a different user while keeping the original signature.
        String forgedPayload = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"admin\",\"role\":\"ADMIN\"}".getBytes());

        assertThat(jwtService.parse(parts[0] + "." + forgedPayload + "." + parts[2])).isEmpty();
    }

    @Test
    void tokenSignedWithOtherKeyIsRejected() {
        JwtService other = new JwtService("AnotherSecretKeyThatIsAlsoLongEnoughForHmac256!!", 60_000);

        assertThat(jwtService.parse(other.generateToken("mallory", "ADMIN"))).isEmpty();
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService shortLived = new JwtService(SECRET, -1_000);

        assertThat(jwtService.parse(shortLived.generateToken("alice", "TRAVELER"))).isEmpty();
    }
}
