package com.voyagecraft.gateway.security;

import io.jsonwebtoken.Claims;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Runs before every routed request:
 * <ul>
 *   <li>strips any client-supplied identity headers (so they can't be spoofed),</li>
 *   <li>blocks internal service-to-service endpoints,</li>
 *   <li>lets public routes through (login/register, browsing packages),</li>
 *   <li>otherwise requires a valid JWT and forwards X-User-Name / X-User-Role downstream.</li>
 * </ul>
 * The token is read from "Authorization: Bearer ..." or, for browser EventSource streams, a "token" query param.
 */
@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    public static final String USER_HEADER = "X-User-Name";
    public static final String ROLE_HEADER = "X-User-Role";

    private final JwtValidator validator;

    public JwtAuthenticationFilter(JwtValidator validator) {
        this.validator = validator;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (path.contains("/internal/")) {
            return reject(exchange, HttpStatus.FORBIDDEN, "Internal endpoint");
        }

        Optional<Claims> claims = extractToken(request).flatMap(validator::validate);

        ServerHttpRequest.Builder mutated = request.mutate().headers(h -> {
            h.remove(USER_HEADER);
            h.remove(ROLE_HEADER);
        });
        claims.ifPresent(c -> mutated.headers(h -> {
            h.set(USER_HEADER, c.getSubject());
            h.set(ROLE_HEADER, String.valueOf(c.get("role")));
        }));
        ServerWebExchange forwarded = exchange.mutate().request(mutated.build()).build();

        if (isPublic(request.getMethod(), path) || claims.isPresent()) {
            return chain.filter(forwarded);
        }
        return reject(exchange, HttpStatus.UNAUTHORIZED, "Missing or invalid JWT");
    }

    static boolean isPublic(HttpMethod method, String path) {
        if (path.startsWith("/auth/")) {
            return true;
        }
        // Anyone may browse the catalog and watch live availability.
        return HttpMethod.GET.equals(method) && path.startsWith("/api/packages")
                && !path.startsWith("/api/packages/internal");
    }

    private static Optional<String> extractToken(ServerHttpRequest request) {
        String header = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            return Optional.of(header.substring(7).trim());
        }
        return Optional.ofNullable(request.getQueryParams().getFirst("token")).filter(t -> !t.isBlank());
    }

    private static Mono<Void> reject(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] body = ("{\"status\":" + status.value() + ",\"error\":\"" + message + "\"}")
                .getBytes(StandardCharsets.UTF_8);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
