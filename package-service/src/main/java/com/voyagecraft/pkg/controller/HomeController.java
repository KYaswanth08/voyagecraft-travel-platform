package com.voyagecraft.pkg.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Hidden;

/** Landing page for opening the service's port directly in a browser, instead of a Whitelabel 404. */
@Hidden
@RestController
public class HomeController {

    private final String name;
    private final String port;

    public HomeController(@Value("${spring.application.name}") String name, @Value("${server.port}") String port) {
        this.name = name;
        this.port = port;
    }

    @GetMapping(path = "/", produces = MediaType.TEXT_HTML_VALUE)
    public String home() {
        return """
                <!doctype html><html><head><meta charset="utf-8"><title>%s</title>
                <style>body{font-family:ui-monospace,monospace;background:#0a0f1e;color:#e6edf7;margin:0;padding:32px}
                .card{max-width:760px;margin:auto;background:rgba(20,30,60,.6);border:1px solid rgba(80,140,255,.25);border-radius:16px;padding:24px}
                h1{margin:0 0 4px}.up{color:#2fd6a3;border:1px solid #2fd6a3;border-radius:99px;padding:2px 10px;font-size:13px}
                a{color:#2f7bff}li{margin:6px 0}.muted{color:#8fa3c4}code{color:#8fb8ff}</style></head><body><div class="card">
                <h1>%s <span class="up">UP</span></h1><p class="muted">Port %s &middot; VoyageCraft microservice &middot; registered in Eureka</p>
                <p>Travel package catalog and live seat availability (prevents overbooking).</p><h3>Endpoints</h3><ul><li><a href="/api/packages"><code>GET /api/packages</code></a> all packages</li><li><a href="/api/packages/1"><code>GET /api/packages/1</code></a> one package</li><li><a href="/api/packages/instance"><code>GET /api/packages/instance</code></a> which copy answered</li><li><code>GET /api/packages/stream</code> live seat updates (SSE)</li></ul>
                <p class="muted">Through the gateway (with login) these are at <a href="http://localhost:8080/">localhost:8080</a> &middot;
                <a href="http://localhost:8761/">Eureka dashboard</a> &middot; <a href="/actuator/health">health</a></p>
                </div></body></html>
                """.formatted(name, name, port);
    }
}
