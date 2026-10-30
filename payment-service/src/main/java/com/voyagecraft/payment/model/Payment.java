package com.voyagecraft.payment.model;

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
@Table(name = "payments")
public class Payment {

    public enum Status { SUCCESS, FAILED, REFUNDED }

    public enum Method { CARD, UPI, WALLET, NET_BANKING }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String transactionRef;

    @Column(nullable = false)
    private String bookingRef;

    private String username;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private Method method;

    /** Only the last four digits are ever stored. */
    private String maskedCard;

    @Enumerated(EnumType.STRING)
    private Status status;

    private String failureReason;

    private Instant createdAt;

    private Instant refundedAt;

    protected Payment() {
    }

    public Payment(String transactionRef, String bookingRef, String username, BigDecimal amount, Method method,
                   String maskedCard) {
        this.transactionRef = transactionRef;
        this.bookingRef = bookingRef;
        this.username = username;
        this.amount = amount;
        this.method = method;
        this.maskedCard = maskedCard;
        this.createdAt = Instant.now();
    }

    public void succeed() {
        this.status = Status.SUCCESS;
    }

    public void fail(String reason) {
        this.status = Status.FAILED;
        this.failureReason = reason;
    }

    public void refund() {
        if (status != Status.SUCCESS) {
            throw new IllegalStateException("Only successful payments can be refunded (current: " + status + ")");
        }
        this.status = Status.REFUNDED;
        this.refundedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getTransactionRef() { return transactionRef; }
    public String getBookingRef() { return bookingRef; }
    public String getUsername() { return username; }
    public BigDecimal getAmount() { return amount; }
    public Method getMethod() { return method; }
    public String getMaskedCard() { return maskedCard; }
    public Status getStatus() { return status; }
    public String getFailureReason() { return failureReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getRefundedAt() { return refundedAt; }
}
