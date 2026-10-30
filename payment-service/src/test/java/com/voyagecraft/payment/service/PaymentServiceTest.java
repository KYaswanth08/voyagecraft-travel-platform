package com.voyagecraft.payment.service;

import com.voyagecraft.payment.dto.PaymentRequest;
import com.voyagecraft.payment.model.Payment;
import com.voyagecraft.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository repository;

    private PaymentService service;

    @BeforeEach
    void setUp() {
        service = new PaymentService(repository, new BigDecimal("5000"));
    }

    private void echoSaves() {
        when(repository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static PaymentRequest card(String number, String amount) {
        return new PaymentRequest("BK-1", "alice", new BigDecimal(amount), Payment.Method.CARD, number);
    }

    @Test
    void validCardPaymentSucceedsAndMasksCard() {
        echoSaves();

        Payment p = service.process(card("4111 1111 1111 1111", "1200.00"));

        assertThat(p.getStatus()).isEqualTo(Payment.Status.SUCCESS);
        assertThat(p.getMaskedCard()).isEqualTo("**** 1111");
        assertThat(p.getTransactionRef()).startsWith("TXN-");
    }

    @Test
    void cardEndingInZerosIsDeclined() {
        echoSaves();

        Payment p = service.process(card("4111111111110000", "100"));

        assertThat(p.getStatus()).isEqualTo(Payment.Status.FAILED);
        assertThat(p.getFailureReason()).contains("declined");
    }

    @Test
    void amountAboveLimitIsDeclined() {
        echoSaves();

        assertThat(service.process(card("4111111111111111", "9999")).getStatus()).isEqualTo(Payment.Status.FAILED);
    }

    @Test
    void upiPaymentDoesNotNeedCard() {
        echoSaves();

        Payment p = service.process(new PaymentRequest("BK-2", "bob", BigDecimal.TEN, Payment.Method.UPI, null));

        assertThat(p.getStatus()).isEqualTo(Payment.Status.SUCCESS);
    }

    @Test
    void refundOnlyAllowedForSuccessfulPayments() {
        Payment failed = new Payment("TXN-1", "BK-1", "alice", BigDecimal.TEN, Payment.Method.CARD, null);
        failed.fail("declined");
        when(repository.findById(1L)).thenReturn(Optional.of(failed));

        assertThatThrownBy(() -> service.refund(1L)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void successfulPaymentCanBeRefunded() {
        Payment ok = new Payment("TXN-2", "BK-1", "alice", BigDecimal.TEN, Payment.Method.UPI, null);
        ok.succeed();
        when(repository.findById(2L)).thenReturn(Optional.of(ok));

        assertThat(service.refund(2L).getStatus()).isEqualTo(Payment.Status.REFUNDED);
    }
}
