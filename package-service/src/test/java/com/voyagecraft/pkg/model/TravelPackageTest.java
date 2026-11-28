package com.voyagecraft.pkg.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TravelPackageTest {

    private static TravelPackage startingOn(LocalDate date) {
        return new TravelPackage("T-1", "Test Tour", "Goa", "V", 3, BigDecimal.TEN, 5, date);
    }

    @Test
    void pastDepartureIsReportedAsDepartedAndCannotBeBooked() {
        TravelPackage pkg = startingOn(LocalDate.now().minusDays(1));

        assertThat(pkg.getStatus()).isEqualTo("DEPARTED");
        assertThatThrownBy(() -> pkg.reserve(1)).isInstanceOf(IllegalArgumentException.class);
        assertThat(pkg.getAvailableSlots()).isEqualTo(5);
    }

    @Test
    void departureTodayIsStillBookable() {
        TravelPackage pkg = startingOn(LocalDate.now());

        pkg.reserve(2);

        assertThat(pkg.getStatus()).isEqualTo("AVAILABLE");
        assertThat(pkg.getAvailableSlots()).isEqualTo(3);
    }

    @Test
    void rescheduledPackageBecomesAvailableAgain() {
        TravelPackage pkg = startingOn(LocalDate.now().minusDays(10));

        pkg.reschedule(LocalDate.now().plusDays(7));

        assertThat(pkg.getStatus()).isEqualTo("AVAILABLE");
    }
}
