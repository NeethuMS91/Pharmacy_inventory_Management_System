package com.Pharmacy.Carepulse.service;

import com.Pharmacy.Carepulse.model.StorageLocation;

import java.util.List;
import java.util.Optional;

public interface StorageLocationService {
    StorageLocation saveStorageLocation(StorageLocation location);
    Optional<StorageLocation> getStorageLocationById(Long id);
    Optional<StorageLocation> getStorageLocationByRackAndShelf(String rack, String shelf);
    List<StorageLocation> getAllStorageLocations();
    void deleteStorageLocation(Long id);
    void recalculateOccupied(Long locationId);
}
