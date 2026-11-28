package com.voyagecraft.gateway;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

/**
 * Lets the static pages also work when opened straight from disk (file:///.../static/connections.html,
 * browser origin "null") or from another localhost port, by allowing those origins to call the gateway.
 */
@Configuration
public class LocalPagesCorsConfig {

    @Bean
    public CorsWebFilter localPagesCorsFilter() {
        CorsConfiguration cors = new CorsConfiguration();
        // Also Postman on the web (go.postman.co), whose browser agent calls the local API from the Postman site.
        cors.setAllowedOriginPatterns(List.of("null", "http://localhost:*", "http://127.0.0.1:*",
                "https://*.postman.co", "https://*.postman.com"));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("*"));
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return new CorsWebFilter(source);
    }
}
