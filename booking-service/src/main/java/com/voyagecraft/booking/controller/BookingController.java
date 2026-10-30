package com.voyagecraft.booking.controller;

import com.voyagecraft.booking.dto.BookingRequest;
import com.voyagecraft.booking.event.BookingEventPublisher;
import com.voyagecraft.booking.model.Booking;
import com.voyagecraft.booking.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/** The gateway authenticates the JWT and forwards the identity as X-User-Name / X-User-Role. */
@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService service;
    private final BookingEventPublisher events;

    public BookingController(BookingService service, BookingEventPublisher events) {
        this.service = service;
        this.events = events;
    }

    @PostMapping
    public ResponseEntity<Booking> create(@Valid @RequestBody BookingRequest request,
                                          @RequestHeader(value = "X-User-Name", required = false) String user) {
        Booking booking = service.create(requireUser(user), request);
        HttpStatus status = booking.getStatus() == Booking.Status.CONFIRMED ? HttpStatus.CREATED
                : HttpStatus.PAYMENT_REQUIRED;
        if (booking.getStatus() == Booking.Status.FAILED) {
            status = HttpStatus.CONFLICT;
        }
        return ResponseEntity.status(status).body(booking);
    }

    @GetMapping("/my")
    public List<Booking> mine(@RequestHeader(value = "X-User-Name", required = false) String user) {
        return service.findMine(requireUser(user));
    }

    @GetMapping
    public List<Booking> all(@RequestHeader(value = "X-User-Role", required = false) String role) {
        if (!"ADMIN".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admins only");
        }
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Booking get(@PathVariable Long id,
                       @RequestHeader(value = "X-User-Name", required = false) String user,
                       @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.findForUser(id, requireUser(user), "ADMIN".equals(role));
    }

    @PostMapping("/{id}/cancel")
    public Booking cancel(@PathVariable Long id,
                          @RequestHeader(value = "X-User-Name", required = false) String user,
                          @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.cancel(id, requireUser(user), "ADMIN".equals(role));
    }

    /** Live booking status updates for the signed-in traveler (Server-Sent Events). */
    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestHeader(value = "X-User-Name", required = false) String user,
                             @RequestHeader(value = "X-User-Role", required = false) String role) {
        return events.subscribe(requireUser(user), "ADMIN".equals(role));
    }

    private static String requireUser(String user) {
        if (user == null || user.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing authenticated user");
        }
        return user;
    }
}
