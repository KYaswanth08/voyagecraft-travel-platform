package com.voyagecraft.booking.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bookings")
public class Booking {

    public enum Status { PENDING_PAYMENT, CONFIRMED, PAYMENT_FAILED, FAILED, CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String bookingRef;

    @Column(nullable = false)
    private String username;

    private Long packageId;

    private String packageName;

    private int travelers;

    @Column(precision = 12, scale = 2)
    private BigDecimal totalAmount;

    private String contactEmail;

    @Enumerated(EnumType.STRING)
    private Status status;

    private Long paymentId;

    private String transactionRef;

    private String message;

    private Instant createdAt;

    private Instant updatedAt;

    protected Booking() {
    }

    public Booking(String bookingRef, String username, Long packageId, String packageName, int travelers,
                   BigDecimal totalAmount, String contactEmail) {
        this.bookingRef = bookingRef;
        this.username = username;
        this.packageId = packageId;
        this.packageName = packageName;
        this.travelers = travelers;
        this.totalAmount = totalAmount;
        this.contactEmail = contactEmail;
        this.status = Status.PENDING_PAYMENT;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    public void moveTo(Status status, String message) {
        this.status = status;
        this.message = message;
        this.updatedAt = Instant.now();
    }

    public void attachPayment(Long paymentId, String transactionRef) {
        this.paymentId = paymentId;
        this.transactionRef = transactionRef;
    }

    public Long getId() { return id; }
    public String getBookingRef() { return bookingRef; }
    public String getUsername() { return username; }
    public Long getPackageId() { return packageId; }
    public String getPackageName() { return packageName; }
    public int getTravelers() { return travelers; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getContactEmail() { return contactEmail; }
    public Status getStatus() { return status; }
    public Long getPaymentId() { return paymentId; }
    public String getTransactionRef() { return transactionRef; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
