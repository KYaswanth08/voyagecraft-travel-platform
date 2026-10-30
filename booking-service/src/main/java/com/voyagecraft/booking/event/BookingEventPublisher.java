package com.voyagecraft.booking.event;

import com.voyagecraft.booking.model.Booking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Real-time booking status updates over Server-Sent Events.
 * Travelers only receive their own bookings; admins receive every event.
 */
@Component
public class BookingEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(BookingEventPublisher.class);

    private record Subscriber(String username, boolean admin) {
    }

    private final Map<SseEmitter, Subscriber> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(String username, boolean admin) {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.put(emitter, new Subscriber(username, admin));
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));
        return emitter;
    }

    public void publish(Booking booking) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("bookingRef", booking.getBookingRef());
        payload.put("username", booking.getUsername());
        payload.put("packageName", booking.getPackageName());
        payload.put("travelers", booking.getTravelers());
        payload.put("status", booking.getStatus().name());
        payload.put("message", booking.getMessage());
        payload.put("at", Instant.now().toString());

        emitters.forEach((emitter, sub) -> {
            if (sub.admin() || sub.username().equals(booking.getUsername())) {
                try {
                    emitter.send(SseEmitter.event().name("booking").data(payload));
                } catch (IOException | IllegalStateException e) {
                    emitters.remove(emitter);
                }
            }
        });
        log.info("Booking {} [{}] -> {} ({})", booking.getBookingRef(), booking.getUsername(),
                booking.getStatus(), booking.getMessage());
    }
}
