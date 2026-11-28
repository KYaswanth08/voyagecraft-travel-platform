package com.voyagecraft.booking.service;

import com.voyagecraft.booking.client.PackageClient;
import com.voyagecraft.booking.client.PaymentClient;
import com.voyagecraft.booking.dto.BookingRequest;
import com.voyagecraft.booking.dto.PackageDto;
import com.voyagecraft.booking.dto.PaymentDto;
import com.voyagecraft.booking.dto.PaymentRequest;
import com.voyagecraft.booking.event.BookingEventPublisher;
import com.voyagecraft.booking.model.Booking;
import com.voyagecraft.booking.model.Booking.Status;
import com.voyagecraft.booking.repository.BookingRepository;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Orchestrates a reservation: Booking -> Payment -> Package seat update.
 * Remote calls are deliberately kept outside a database transaction; failures are
 * compensated (refund) so a traveler is never charged for seats they did not get.
 */
@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final BookingRepository repository;
    private final PackageClient packageClient;
    private final PaymentClient paymentClient;
    private final BookingEventPublisher events;

    public BookingService(BookingRepository repository, PackageClient packageClient, PaymentClient paymentClient,
                          BookingEventPublisher events) {
        this.repository = repository;
        this.packageClient = packageClient;
        this.paymentClient = paymentClient;
        this.events = events;
    }

    public Booking create(String username, BookingRequest request) {
        // 1. Check availability up front so we don't charge for a sold-out package.
        PackageDto pkg = fetchPackage(request.packageId());
        if ("DEPARTED".equals(pkg.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, pkg.name() + " has already departed");
        }
        if (pkg.availableSlots() < request.travelers()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only " + pkg.availableSlots() + " seat(s) left on " + pkg.name());
        }

        BigDecimal total = pkg.price().multiply(BigDecimal.valueOf(request.travelers()));
        Booking booking = new Booking("BK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                username, pkg.id(), pkg.name(), request.travelers(), total, request.contactEmail());
        booking.moveTo(Status.PENDING_PAYMENT, "Processing payment of " + total);
        booking = save(booking);

        // 2. Payment.
        PaymentDto payment;
        try {
            payment = paymentClient.process(new PaymentRequest(booking.getBookingRef(), username, total,
                    request.paymentMethod(), request.cardNumber()));
        } catch (FeignException e) {
            log.warn("Payment service call failed for {}", booking.getBookingRef(), e);
            booking.moveTo(Status.PAYMENT_FAILED, "Payment service unavailable, you were not charged");
            return save(booking);
        }
        booking.attachPayment(payment.id(), payment.transactionRef());
        if (!payment.isSuccessful()) {
            booking.moveTo(Status.PAYMENT_FAILED, "Payment declined: " + payment.failureReason());
            return save(booking);
        }

        // 3. Package update: take the seats. Package Service locks the row, so this is where overbooking is stopped.
        try {
            packageClient.reserve(pkg.id(), request.travelers());
        } catch (FeignException e) {
            log.warn("Seat reservation failed for {}, refunding payment {}", booking.getBookingRef(), payment.id(), e);
            refundQuietly(payment.id());
            booking.moveTo(Status.FAILED, "Seats sold out while paying. Payment " + payment.transactionRef()
                    + " has been refunded");
            return save(booking);
        }

        booking.moveTo(Status.CONFIRMED, "Booking confirmed. Payment " + payment.transactionRef());
        return save(booking);
    }

    public Booking cancel(Long id, String username, boolean admin) {
        Booking booking = findForUser(id, username, admin);
        if (booking.getStatus() != Status.CONFIRMED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only confirmed bookings can be cancelled (current: " + booking.getStatus() + ")");
        }
        packageClient.release(booking.getPackageId(), booking.getTravelers());
        refundQuietly(booking.getPaymentId());
        booking.moveTo(Status.CANCELLED, "Cancelled; seats released and payment refunded");
        return save(booking);
    }

    public Booking findForUser(Long id, String username, boolean admin) {
        Booking booking = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found: " + id));
        if (!admin && !booking.getUsername().equals(username)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your booking");
        }
        return booking;
    }

    public List<Booking> findMine(String username) {
        return repository.findByUsernameOrderByCreatedAtDesc(username);
    }

    public List<Booking> findAll() {
        return repository.findAll();
    }

    private PackageDto fetchPackage(Long id) {
        try {
            return packageClient.getPackage(id);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Package not found: " + id);
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Package service unavailable");
        }
    }

    private void refundQuietly(Long paymentId) {
        try {
            paymentClient.refund(paymentId);
        } catch (FeignException e) {
            log.error("Refund of payment {} failed and needs manual follow-up", paymentId, e);
        }
    }

    private Booking save(Booking booking) {
        Booking saved = repository.save(booking);
        events.publish(saved);
        return saved;
    }
}
