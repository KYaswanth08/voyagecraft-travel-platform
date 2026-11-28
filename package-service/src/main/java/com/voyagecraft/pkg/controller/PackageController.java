package com.voyagecraft.pkg.controller;

import com.voyagecraft.pkg.dto.PackageRequest;
import com.voyagecraft.pkg.event.AvailabilityEventPublisher;
import com.voyagecraft.pkg.model.TravelPackage;
import com.voyagecraft.pkg.service.PackageService;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

@Tag(name = "Package CRUD", description = "POST create · GET read · PUT update · DELETE remove")
@RestController
@RequestMapping("/api/packages")
public class PackageController {

    private final PackageService service;
    private final AvailabilityEventPublisher events;
    private final String instanceId;

    public PackageController(PackageService service, AvailabilityEventPublisher events,
                             @Value("${eureka.instance.instance-id:${spring.application.name}:${server.port}}") String instanceId) {
        this.service = service;
        this.events = events;
        this.instanceId = instanceId;
    }

    @Operation(summary = "READ all packages (GET)", description = "Public. Optional filter by destination.")
    @GetMapping
    public List<TravelPackage> list(@RequestParam(required = false) String destination) {
        return service.findAll(destination);
    }

    @Operation(summary = "READ one package (GET)", description = "Public. 404 if the id does not exist.")
    @GetMapping("/{id}")
    public TravelPackage get(@PathVariable Long id) {
        return service.findById(id);
    }

    @Operation(summary = "CREATE a package (POST)", description = "ADMIN JWT required. Returns 201 with the new package.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TravelPackage create(@Valid @RequestBody PackageRequest request,
                                @Parameter(hidden = true) @RequestHeader(value = "X-User-Role", required = false) String role) {
        requireAdmin(role);
        return service.create(request);
    }

    @Operation(summary = "UPDATE a package (PUT)", description = "ADMIN JWT required. Replaces the package details.")
    @PutMapping("/{id}")
    public TravelPackage update(@PathVariable Long id, @Valid @RequestBody PackageRequest request,
                                @Parameter(hidden = true) @RequestHeader(value = "X-User-Role", required = false) String role) {
        requireAdmin(role);
        return service.update(id, request);
    }

    @Operation(summary = "DELETE a package (DELETE)", description = "ADMIN JWT required. Returns 204; a later GET gives 404.")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id,
                       @Parameter(hidden = true) @RequestHeader(value = "X-User-Role", required = false) String role) {
        requireAdmin(role);
        service.delete(id);
    }

    /** Live availability feed (Server-Sent Events). */
    @Hidden
    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        return events.subscribe();
    }

    /** Shows which instance answered, to demonstrate load balancing. */
    @Tag(name = "Load balancing", description = "Execute several times: the gateway alternates between the two package-service copies")
    @Operation(summary = "Which package-service copy answered (8081 or 8091)",
            description = "Run with the API Gateway server and press Execute again and again: servedBy switches between "
                    + "port 8081 and 8091 (round-robin through Eureka).")
    @GetMapping("/instance")
    public Map<String, String> instance() {
        return Map.of("servedBy", instanceId);
    }

    // ---- Internal endpoints: called service-to-service by Booking Service, blocked at the gateway ----

    @Hidden
    @PostMapping("/internal/{id}/reserve")
    public TravelPackage reserve(@PathVariable Long id, @RequestParam int seats) {
        return service.reserve(id, seats);
    }

    @Hidden
    @PostMapping("/internal/{id}/release")
    public TravelPackage release(@PathVariable Long id, @RequestParam int seats) {
        return service.release(id, seats);
    }

    private static void requireAdmin(String role) {
        if (!"ADMIN".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only admins can manage packages");
        }
    }
}
