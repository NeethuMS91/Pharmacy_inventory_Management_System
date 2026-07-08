package com.Pharmacy.Carepulse.repository;

import com.Pharmacy.Carepulse.model.StorageLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StorageLocationRepository extends JpaRepository<StorageLocation, Long> {
    Optional<StorageLocation> findByRackAndShelf(String rack, String shelf);
}
