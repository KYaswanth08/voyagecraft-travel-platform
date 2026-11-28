package com.voyagecraft.pkg.repository;

import com.voyagecraft.pkg.model.TravelPackage;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TravelPackageRepository extends JpaRepository<TravelPackage, Long> {

    List<TravelPackage> findByDestinationsContainingIgnoreCase(String destination);

    boolean existsByCode(String code);

    Optional<TravelPackage> findByCode(String code);

    /** Row lock (SELECT ... FOR UPDATE) so concurrent reservations are serialized. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from TravelPackage p where p.id = :id")
    Optional<TravelPackage> findByIdForUpdate(@Param("id") Long id);
}
