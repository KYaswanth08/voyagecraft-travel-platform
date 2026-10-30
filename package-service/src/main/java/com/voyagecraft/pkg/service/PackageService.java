package com.voyagecraft.pkg.service;

import com.voyagecraft.pkg.dto.PackageRequest;
import com.voyagecraft.pkg.event.AvailabilityEventPublisher;
import com.voyagecraft.pkg.model.TravelPackage;
import com.voyagecraft.pkg.repository.TravelPackageRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class PackageService {

    private final TravelPackageRepository repository;
    private final AvailabilityEventPublisher events;

    public PackageService(TravelPackageRepository repository, AvailabilityEventPublisher events) {
        this.repository = repository;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<TravelPackage> findAll(String destination) {
        if (destination == null || destination.isBlank()) {
            return repository.findAll();
        }
        return repository.findByDestinationsContainingIgnoreCase(destination.trim());
    }

    @Transactional(readOnly = true)
    public TravelPackage findById(Long id) {
        return repository.findById(id).orElseThrow(() -> notFound(id));
    }

    @Transactional
    public TravelPackage create(PackageRequest r) {
        if (repository.existsByCode(r.code())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Package code already exists: " + r.code());
        }
        TravelPackage saved = repository.save(new TravelPackage(r.code(), r.name(), r.destinations(), r.vendor(),
                r.durationDays(), r.price(), r.totalSlots(), r.startDate()));
        events.publish("PACKAGE_CREATED", saved);
        return saved;
    }

    @Transactional
    public TravelPackage update(Long id, PackageRequest r) {
        TravelPackage pkg = repository.findByIdForUpdate(id).orElseThrow(() -> notFound(id));
        pkg.updateDetails(r.name(), r.destinations(), r.vendor(), r.durationDays(), r.price(), r.totalSlots(),
                r.startDate());
        events.publish("PACKAGE_UPDATED", pkg);
        return pkg;
    }

    @Transactional
    public void delete(Long id) {
        TravelPackage pkg = findById(id);
        repository.delete(pkg);
    }

    /** Atomically takes seats; throws InsufficientCapacityException when it would overbook. */
    @Transactional
    public TravelPackage reserve(Long id, int seats) {
        TravelPackage pkg = repository.findByIdForUpdate(id).orElseThrow(() -> notFound(id));
        pkg.reserve(seats);
        events.publish("SEATS_RESERVED", pkg);
        return pkg;
    }

    @Transactional
    public TravelPackage release(Long id, int seats) {
        TravelPackage pkg = repository.findByIdForUpdate(id).orElseThrow(() -> notFound(id));
        pkg.release(seats);
        events.publish("SEATS_RELEASED", pkg);
        return pkg;
    }

    private static ResponseStatusException notFound(Long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Package not found: " + id);
    }
}
