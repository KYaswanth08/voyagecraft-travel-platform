package com.voyagecraft.pkg.service;

import com.voyagecraft.pkg.dto.PackageRequest;
import com.voyagecraft.pkg.model.InsufficientCapacityException;
import com.voyagecraft.pkg.model.TravelPackage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/** 30 travelers race for 10 seats: exactly 10 must win, none may overbook. */
@SpringBootTest(properties = "eureka.client.enabled=false")
class ConcurrentReservationIntegrationTest {

    @Autowired
    private PackageService service;

    @Test
    void concurrentBookingsNeverOverbook() throws Exception {
        TravelPackage pkg = service.create(new PackageRequest("RACE-1", "Flash Sale", "Dubai, Doha", "V", 4,
                new BigDecimal("499.00"), 10, null));

        int attempts = 30;
        ExecutorService pool = Executors.newFixedThreadPool(10);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            results.add(pool.submit(() -> {
                start.await();
                try {
                    service.reserve(pkg.getId(), 1);
                    return true;
                } catch (InsufficientCapacityException e) {
                    return false;
                }
            }));
        }
        start.countDown();

        int succeeded = 0;
        for (Future<Boolean> f : results) {
            if (f.get(30, TimeUnit.SECONDS)) {
                succeeded++;
            }
        }
        pool.shutdown();

        assertThat(succeeded).isEqualTo(10);
        assertThat(service.findById(pkg.getId()).getAvailableSlots()).isZero();
    }
}
