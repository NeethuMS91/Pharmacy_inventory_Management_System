package com.Pharmacy.Carepulse.service.impl;

import com.Pharmacy.Carepulse.model.Medicine;
import com.Pharmacy.Carepulse.model.StorageLocation;
import com.Pharmacy.Carepulse.repository.MedicineRepository;
import com.Pharmacy.Carepulse.repository.StorageLocationRepository;
import com.Pharmacy.Carepulse.service.StorageLocationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class StorageLocationServiceImpl implements StorageLocationService {

    private final StorageLocationRepository storageLocationRepository;
    private final MedicineRepository medicineRepository;

    public StorageLocationServiceImpl(StorageLocationRepository storageLocationRepository, MedicineRepository medicineRepository) {
        this.storageLocationRepository = storageLocationRepository;
        this.medicineRepository = medicineRepository;
    }

    @Override
    public StorageLocation saveStorageLocation(StorageLocation location) {
        // Business Rule: Rack + Shelf combination must be unique
        Optional<StorageLocation> existing = storageLocationRepository.findByRackAndShelf(location.getRack(), location.getShelf());
        if (existing.isPresent()) {
            if (location.getId() == null || !existing.get().getId().equals(location.getId())) {
                throw new IllegalArgumentException("Storage location at Rack '" + location.getRack() + "', Shelf '" + location.getShelf() + "' already exists!");
            }
        }
        return storageLocationRepository.save(location);
    }

    @Override
    public Optional<StorageLocation> getStorageLocationById(Long id) {
        return storageLocationRepository.findById(id);
    }

    @Override
    public Optional<StorageLocation> getStorageLocationByRackAndShelf(String rack, String shelf) {
        return storageLocationRepository.findByRackAndShelf(rack, shelf);
    }

    @Override
    public List<StorageLocation> getAllStorageLocations() {
        return storageLocationRepository.findAll();
    }

    @Override
    public void deleteStorageLocation(Long id) {
        // Business Rule: Cannot delete storage location if medicines are linked to it
        List<Medicine> linked = medicineRepository.findByStorageLocationId(id);
        if (!linked.isEmpty()) {
            throw new IllegalStateException("Cannot delete storage location: It is currently linked to one or more medicines.");
        }
        storageLocationRepository.deleteById(id);
    }

    @Override
    public void recalculateOccupied(Long locationId) {
        if (locationId == null) return;
        storageLocationRepository.findById(locationId).ifPresent(loc -> {
            int sum = medicineRepository.findByStorageLocationId(loc.getId()).stream()
                    .mapToInt(Medicine::getQuantity)
                    .sum();
            loc.setOccupied(sum);
            storageLocationRepository.save(loc);
        });
    }
}
