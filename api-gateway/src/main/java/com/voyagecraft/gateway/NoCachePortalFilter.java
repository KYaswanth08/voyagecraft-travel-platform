package com.voyagecraft.gateway;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/** The portal page is served at "/" too; make browsers re-check it so they never show an outdated version. */
@Component
public class NoCachePortalFilter implements WebFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        if (path.equals("/") || path.endsWith(".html")) {
            exchange.getResponse().beforeCommit(() -> {
                exchange.getResponse().getHeaders().set(HttpHeaders.CACHE_CONTROL, CacheControl.noCache().getHeaderValue());
                return Mono.empty();
            });
        }
        return chain.filter(exchange);
    }
}
