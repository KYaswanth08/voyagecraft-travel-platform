package com.voyagecraft.payment.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Landing page for opening the service's port directly in a browser, instead of a Whitelabel 404. */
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
                <p>Processes and refunds payments (card ending 0000 is declined for demos).</p><h3>Endpoints</h3><ul><li><code>POST /api/payments/process</code> take a payment</li><li><code>POST /api/payments/{id}/refund</code> refund</li><li><a href="/api/payments/booking/BK-0"><code>GET /api/payments/booking/{ref}</code></a> payments for a booking</li></ul>
                <p class="muted">Through the gateway (with login) these are at <a href="http://localhost:8080/">localhost:8080</a> &middot;
                <a href="http://localhost:8761/">Eureka dashboard</a> &middot; <a href="/actuator/health">health</a></p>
                </div></body></html>
                """.formatted(name, name, port);
    }
}
