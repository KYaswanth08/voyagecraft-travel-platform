package com.voyagecraft.pkg.event;

import com.voyagecraft.pkg.model.TravelPackage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/** Pushes live seat-availability changes to connected browsers using Server-Sent Events. */
@Component
public class AvailabilityEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(AvailabilityEventPublisher.class);

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));
        return emitter;
    }

    public void publish(String type, TravelPackage pkg) {
        Map<String, Object> payload = Map.of(
                "type", type,
                "packageId", pkg.getId(),
                "name", pkg.getName(),
                "availableSlots", pkg.getAvailableSlots(),
                "totalSlots", pkg.getTotalSlots(),
                "status", pkg.getStatus(),
                "at", Instant.now().toString());
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("availability").data(payload));
            } catch (IOException | IllegalStateException e) {
                emitters.remove(emitter);
            }
        }
        log.info("{} -> package {} now has {}/{} seats", type, pkg.getId(), pkg.getAvailableSlots(), pkg.getTotalSlots());
    }

    public int subscriberCount() {
        return emitters.size();
    }
}
