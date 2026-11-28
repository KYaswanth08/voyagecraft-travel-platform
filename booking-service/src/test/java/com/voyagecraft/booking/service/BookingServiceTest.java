package com.voyagecraft.booking.service;

import com.voyagecraft.booking.client.PackageClient;
import com.voyagecraft.booking.client.PaymentClient;
import com.voyagecraft.booking.dto.BookingRequest;
import com.voyagecraft.booking.dto.PackageDto;
import com.voyagecraft.booking.dto.PaymentDto;
import com.voyagecraft.booking.dto.PaymentRequest;
import com.voyagecraft.booking.event.BookingEventPublisher;
import com.voyagecraft.booking.model.Booking;
import com.voyagecraft.booking.repository.BookingRepository;
import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookingServiceTest {

    @Mock
    private BookingRepository repository;
    @Mock
    private PackageClient packageClient;
    @Mock
    private PaymentClient paymentClient;
    @Mock
    private BookingEventPublisher events;

    @InjectMocks
    private BookingService service;

    private static final PackageDto PARIS = new PackageDto(1L, "EU-1", "European Classics", "Paris, Rome",
            new BigDecimal("1000.00"), 5, 20, "AVAILABLE");

    private final BookingRequest twoTravelers = new BookingRequest(1L, 2, "CARD", "4111111111111111", "a@b.com");

    @BeforeEach
    void echoSaves() {
        when(repository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static FeignException conflict() {
        Request req = Request.create(Request.HttpMethod.POST, "/reserve", Map.of(), null, StandardCharsets.UTF_8, null);
        return new FeignException.Conflict("sold out", req, null, Map.of());
    }

    @Test
    void happyPathChargesThenReservesSeats() {
        when(packageClient.getPackage(1L)).thenReturn(PARIS);
        when(paymentClient.process(any())).thenReturn(new PaymentDto(7L, "TXN-7", null, "SUCCESS", null));

        Booking booking = service.create("alice", twoTravelers);

        assertThat(booking.getStatus()).isEqualTo(Booking.Status.CONFIRMED);
        assertThat(booking.getTotalAmount()).isEqualByComparingTo("2000.00");
        assertThat(booking.getTransactionRef()).isEqualTo("TXN-7");
        verify(packageClient).reserve(1L, 2);

        ArgumentCaptor<PaymentRequest> paid = ArgumentCaptor.forClass(PaymentRequest.class);
        verify(paymentClient).process(paid.capture());
        assertThat(paid.getValue().amount()).isEqualByComparingTo("2000.00");
        assertThat(paid.getValue().username()).isEqualTo("alice");
    }

    @Test
    void declinedPaymentDoesNotTouchSeats() {
        when(packageClient.getPackage(1L)).thenReturn(PARIS);
        when(paymentClient.process(any())).thenReturn(new PaymentDto(8L, "TXN-8", null, "FAILED", "Card declined"));

        Booking booking = service.create("alice", twoTravelers);

        assertThat(booking.getStatus()).isEqualTo(Booking.Status.PAYMENT_FAILED);
        assertThat(booking.getMessage()).contains("Card declined");
        verify(packageClient, never()).reserve(anyLong(), anyInt());
    }

    @Test
    void seatsGoneDuringPaymentTriggersRefund() {
        when(packageClient.getPackage(1L)).thenReturn(PARIS);
        when(paymentClient.process(any())).thenReturn(new PaymentDto(9L, "TXN-9", null, "SUCCESS", null));
        when(packageClient.reserve(1L, 2)).thenThrow(conflict());

        Booking booking = service.create("alice", twoTravelers);

        assertThat(booking.getStatus()).isEqualTo(Booking.Status.FAILED);
        assertThat(booking.getMessage()).contains("refunded");
        verify(paymentClient).refund(9L);
    }

    @Test
    void soldOutPackageIsRejectedBeforePayment() {
        when(packageClient.getPackage(1L)).thenReturn(new PackageDto(1L, "EU-1", "European Classics", "Paris",
                new BigDecimal("1000.00"), 1, 20, "AVAILABLE"));

        assertThatThrownBy(() -> service.create("alice", twoTravelers)).isInstanceOf(ResponseStatusException.class);
        verify(paymentClient, never()).process(any());
    }

    @Test
    void departedPackageIsRejectedBeforePayment() {
        when(packageClient.getPackage(1L)).thenReturn(new PackageDto(1L, "EU-1", "European Classics", "Paris",
                new BigDecimal("1000.00"), 5, 20, "DEPARTED"));

        assertThatThrownBy(() -> service.create("alice", twoTravelers)).isInstanceOf(ResponseStatusException.class);
        verify(paymentClient, never()).process(any());
    }

    @Test
    void cancelReleasesSeatsAndRefunds() {
        Booking confirmed = new Booking("BK-1", "alice", 1L, "European Classics", 2, new BigDecimal("2000"), null);
        confirmed.attachPayment(9L, "TXN-9");
        confirmed.moveTo(Booking.Status.CONFIRMED, "ok");
        when(repository.findById(5L)).thenReturn(Optional.of(confirmed));

        Booking cancelled = service.cancel(5L, "alice", false);

        assertThat(cancelled.getStatus()).isEqualTo(Booking.Status.CANCELLED);
        verify(packageClient).release(1L, 2);
        verify(paymentClient).refund(9L);
    }

    @Test
    void travelerCannotSeeSomeoneElsesBooking() {
        Booking other = new Booking("BK-2", "bob", 1L, "X", 1, BigDecimal.ONE, null);
        when(repository.findById(6L)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.findForUser(6L, "alice", false)).isInstanceOf(ResponseStatusException.class);
        assertThat(service.findForUser(6L, "admin", true)).isSameAs(other);
    }
}
