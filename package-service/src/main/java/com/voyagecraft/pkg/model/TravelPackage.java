package com.voyagecraft.pkg.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "travel_packages")
public class TravelPackage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String name;

    /** Comma-separated itinerary, e.g. "Paris, Rome, Barcelona". */
    @Column(nullable = false)
    private String destinations;

    private String vendor;

    private int durationDays;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    private int totalSlots;

    private int availableSlots;

    private LocalDate startDate;

    /** Optimistic-lock guard in addition to the pessimistic lock used while reserving. */
    @Version
    private Long version;

    protected TravelPackage() {
    }

    public TravelPackage(String code, String name, String destinations, String vendor, int durationDays,
                         BigDecimal price, int totalSlots, LocalDate startDate) {
        this.code = code;
        this.name = name;
        this.destinations = destinations;
        this.vendor = vendor;
        this.durationDays = durationDays;
        this.price = price;
        this.totalSlots = totalSlots;
        this.availableSlots = totalSlots;
        this.startDate = startDate;
    }

    public void reserve(int seats) {
        if (seats <= 0) {
            throw new IllegalArgumentException("Seats must be positive");
        }
        if (isDeparted()) {
            throw new IllegalArgumentException("Package " + id + " already departed on " + startDate);
        }
        if (seats > availableSlots) {
            throw new InsufficientCapacityException(id, seats, availableSlots);
        }
        availableSlots -= seats;
    }

    public void release(int seats) {
        if (seats <= 0) {
            throw new IllegalArgumentException("Seats must be positive");
        }
        availableSlots = Math.min(totalSlots, availableSlots + seats);
    }

    public void updateDetails(String name, String destinations, String vendor, int durationDays,
                              BigDecimal price, int totalSlots, LocalDate startDate) {
        int booked = this.totalSlots - this.availableSlots;
        if (totalSlots < booked) {
            throw new IllegalArgumentException("Total slots cannot be below already booked seats (" + booked + ")");
        }
        this.name = name;
        this.destinations = destinations;
        this.vendor = vendor;
        this.durationDays = durationDays;
        this.price = price;
        this.totalSlots = totalSlots;
        this.availableSlots = totalSlots - booked;
        this.startDate = startDate;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDestinations() { return destinations; }
    public String getVendor() { return vendor; }
    public int getDurationDays() { return durationDays; }
    public BigDecimal getPrice() { return price; }
    public int getTotalSlots() { return totalSlots; }
    public int getAvailableSlots() { return availableSlots; }
    public LocalDate getStartDate() { return startDate; }
    public Long getVersion() { return version; }

    /** Moves a demo package's departure date (used to keep seeded sample data in the future). */
    public void reschedule(LocalDate startDate) {
        this.startDate = startDate;
    }

    public boolean isDeparted() {
        return startDate != null && startDate.isBefore(LocalDate.now());
    }

    public String getStatus() {
        if (isDeparted()) {
            return "DEPARTED";
        }
        return availableSlots == 0 ? "SOLD_OUT" : "AVAILABLE";
    }
}
