package com.voyagecraft.pkg;

import com.voyagecraft.pkg.model.TravelPackage;
import com.voyagecraft.pkg.repository.TravelPackageRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@SpringBootApplication
public class PackageServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PackageServiceApplication.class, args);
    }

    /** Sample multi-destination catalog for demos. */
    @Bean
    CommandLineRunner seedPackages(TravelPackageRepository repo) {
        return args -> {
            try {
                seed(repo);
            } catch (DataIntegrityViolationException e) {
                // Another instance sharing the database seeded it at the same moment.
            }
        };
    }

    private static void seed(TravelPackageRepository repo) {
        // Demo season: every sample trip starts and ends between 26 Nov and 8 Dec 2026.
        List<TravelPackage> samples = List.of(
                new TravelPackage("EU-CLASSIC-7", "European Classics", "Paris, Rome, Barcelona",
                        "SkyLine Tours", 7, new BigDecimal("1899.00"), 20, LocalDate.of(2026, 12, 1)),
                new TravelPackage("ASIA-SPICE-10", "Spice Route Explorer", "Kochi, Colombo, Bangkok",
                        "Orient Holidays", 10, new BigDecimal("1299.00"), 15, LocalDate.of(2026, 11, 29)),
                new TravelPackage("HIM-TREK-6", "Himalayan Escape", "Manali, Leh, Srinagar",
                        "Peak Adventures", 6, new BigDecimal("699.00"), 12, LocalDate.of(2026, 12, 2)),
                new TravelPackage("ISL-HOP-8", "Island Hopper", "Bali, Phuket, Maldives",
                        "BlueWave Cruises", 8, new BigDecimal("2499.00"), 10, LocalDate.of(2026, 11, 30)),
                new TravelPackage("GOA-WKND-3", "Goa Weekend Getaway", "Panaji, Calangute",
                        "SunCoast Travels", 3, new BigDecimal("249.00"), 3, LocalDate.of(2026, 12, 6)));

        for (TravelPackage sample : samples) {
            repo.findByCode(sample.getCode()).ifPresentOrElse(existing -> {
                // Keep already-seeded samples on the demo-season dates.
                if (!sample.getStartDate().equals(existing.getStartDate())) {
                    existing.reschedule(sample.getStartDate());
                    repo.save(existing);
                }
            }, () -> repo.save(sample));
        }
    }
}
