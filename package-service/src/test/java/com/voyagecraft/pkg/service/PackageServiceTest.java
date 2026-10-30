package com.voyagecraft.pkg.service;

import com.voyagecraft.pkg.dto.PackageRequest;
import com.voyagecraft.pkg.event.AvailabilityEventPublisher;
import com.voyagecraft.pkg.model.InsufficientCapacityException;
import com.voyagecraft.pkg.model.TravelPackage;
import com.voyagecraft.pkg.repository.TravelPackageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PackageServiceTest {

    @Mock
    private TravelPackageRepository repository;

    @Mock
    private AvailabilityEventPublisher events;

    @InjectMocks
    private PackageService service;

    private static TravelPackage pkg(int slots) {
        return new TravelPackage("T-1", "Test Tour", "Paris, Rome", "Vendor", 5,
                new BigDecimal("999.00"), slots, LocalDate.now().plusDays(10));
    }

    @Test
    void reserveDecrementsSeatsAndPublishesEvent() {
        TravelPackage p = pkg(10);
        when(repository.findByIdForUpdate(1L)).thenReturn(Optional.of(p));

        TravelPackage result = service.reserve(1L, 3);

        assertThat(result.getAvailableSlots()).isEqualTo(7);
        verify(events).publish("SEATS_RESERVED", p);
    }

    @Test
    void reserveMoreThanAvailableIsRejected() {
        TravelPackage p = pkg(2);
        when(repository.findByIdForUpdate(1L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> service.reserve(1L, 3)).isInstanceOf(InsufficientCapacityException.class);
        assertThat(p.getAvailableSlots()).isEqualTo(2);
        verify(events, never()).publish(anyString(), any());
    }

    @Test
    void releaseNeverExceedsTotalSlots() {
        TravelPackage p = pkg(5);
        when(repository.findByIdForUpdate(1L)).thenReturn(Optional.of(p));

        assertThat(service.release(1L, 3).getAvailableSlots()).isEqualTo(5);
    }

    @Test
    void lastSeatMarksPackageSoldOut() {
        TravelPackage p = pkg(1);
        when(repository.findByIdForUpdate(1L)).thenReturn(Optional.of(p));

        assertThat(service.reserve(1L, 1).getStatus()).isEqualTo("SOLD_OUT");
    }

    @Test
    void unknownPackageIsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void duplicateCodeIsRejectedOnCreate() {
        when(repository.existsByCode("T-1")).thenReturn(true);
        PackageRequest request = new PackageRequest("T-1", "Dup", "Goa", "V", 2, BigDecimal.TEN, 5, null);

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(ResponseStatusException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void searchByDestinationDelegatesToRepository() {
        service.findAll(" rome ");

        verify(repository).findByDestinationsContainingIgnoreCase(eq("rome"));
    }
}
