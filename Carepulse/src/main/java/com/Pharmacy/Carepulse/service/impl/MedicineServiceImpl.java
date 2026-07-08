package com.Pharmacy.Carepulse.service.impl;

import com.Pharmacy.Carepulse.model.Medicine;
import com.Pharmacy.Carepulse.repository.MedicineRepository;
import com.Pharmacy.Carepulse.service.MedicineService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class MedicineServiceImpl implements MedicineService {

    private final MedicineRepository medicineRepository;
    private final com.Pharmacy.Carepulse.repository.StorageLocationRepository storageLocationRepository;

    public MedicineServiceImpl(MedicineRepository medicineRepository, com.Pharmacy.Carepulse.repository.StorageLocationRepository storageLocationRepository) {
        this.medicineRepository = medicineRepository;
        this.storageLocationRepository = storageLocationRepository;
    }

    @Override
    public Medicine saveMedicine(Medicine medicine) {
        // Business Rule: Batch numbers must be unique
        Optional<Medicine> existingBatch = medicineRepository.findByBatchNumber(medicine.getBatchNumber());
        if (existingBatch.isPresent()) {
            if (medicine.getId() == null || !existingBatch.get().getId().equals(medicine.getId())) {
                throw new IllegalArgumentException("Batch number '" + medicine.getBatchNumber() + "' already exists!");
            }
        }

        // Business Rule: Medicine names should not be duplicated within the same batch
        if (medicineRepository.existsByNameAndBatchNumber(medicine.getName(), medicine.getBatchNumber())) {
            if (medicine.getId() == null) {
                throw new IllegalArgumentException("Medicine '" + medicine.getName() + "' already exists in batch '" + medicine.getBatchNumber() + "'!");
            }
        }

        // Keep track of the old storage location ID if editing using database-level scalar query
        Long oldLocationId = null;
        if (medicine.getId() != null) {
            oldLocationId = medicineRepository.getStorageLocationIdOfMedicine(medicine.getId());
        }

        // Validate storage capacity constraints
        if (medicine.getStorageLocation() != null) {
            com.Pharmacy.Carepulse.model.StorageLocation loc = storageLocationRepository.findById(medicine.getStorageLocation().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Invalid Storage Location selected"));

            int existingQtyOfThisMed = 0;
            if (medicine.getId() != null) {
                existingQtyOfThisMed = medicineRepository.getQuantityOfMedicineInLocation(medicine.getId(), loc.getId());
            }

            boolean locationUnchanged = (oldLocationId != null && oldLocationId.equals(loc.getId()));
            boolean qtyNotIncreased = (medicine.getQuantity() <= existingQtyOfThisMed);

            // Strict capacity validation runs ONLY if assigning a new location OR increasing stock levels
            if (!(locationUnchanged && qtyNotIncreased)) {
                int otherOccupied = loc.getOccupied() - existingQtyOfThisMed;
                if (otherOccupied < 0) otherOccupied = 0;

                int newOccupied = otherOccupied + medicine.getQuantity();
                if (newOccupied > loc.getCapacity()) {
                    int availableSpace = loc.getCapacity() - otherOccupied;
                    if (availableSpace < 0) availableSpace = 0;

                    // Find alternative storage locations with sufficient available space
                    List<com.Pharmacy.Carepulse.model.StorageLocation> alternatives = storageLocationRepository.findAll().stream()
                            .filter(alt -> !alt.getId().equals(loc.getId()) && (alt.getCapacity() - alt.getOccupied()) >= medicine.getQuantity())
                            .collect(java.util.stream.Collectors.toList());

                    StringBuilder sb = new StringBuilder();
                    sb.append(String.format("Cannot assign medicine to Rack %s, Shelf %s. Available space is %d tablets, but requested quantity is %d.",
                            loc.getRack(), loc.getShelf(), availableSpace, medicine.getQuantity()));

                    if (!alternatives.isEmpty()) {
                        sb.append(" Try these alternative locations: ");
                        for (com.Pharmacy.Carepulse.model.StorageLocation alt : alternatives) {
                            sb.append(String.format("[Rack %s, Shelf %s (Avail: %d)] ", alt.getRack(), alt.getShelf(), (alt.getCapacity() - alt.getOccupied())));
                        }
                    } else {
                        sb.append(" No other storage locations have sufficient space.");
                    }
                    throw new IllegalArgumentException(sb.toString());
                }
            }
        }

        // Save and Flush to make it visible to the JPQL count query immediately
        Medicine saved = medicineRepository.saveAndFlush(medicine);

        // Recalculate occupied capacity for storage locations
        if (saved.getStorageLocation() != null) {
            recalculateOccupied(saved.getStorageLocation().getId());
        }
        if (oldLocationId != null && (saved.getStorageLocation() == null || !oldLocationId.equals(saved.getStorageLocation().getId()))) {
            recalculateOccupied(oldLocationId);
        }

        return saved;
    }

    @Override
    public Optional<Medicine> getMedicineById(Long id) {
        return medicineRepository.findById(id);
    }

    @Override
    public Optional<Medicine> getMedicineByBatchNumber(String batchNumber) {
        return medicineRepository.findByBatchNumber(batchNumber);
    }

    @Override
    public boolean isBatchDuplicate(String batchNumber) {
        return medicineRepository.findByBatchNumber(batchNumber).isPresent();
    }

    @Override
    public boolean isMedicineDuplicateInBatch(String name, String batchNumber) {
        return medicineRepository.existsByNameAndBatchNumber(name, batchNumber);
    }

    @Override
    public List<Medicine> getAllMedicines() {
        return medicineRepository.findAll();
    }

    @Override
    public List<Medicine> searchMedicines(String query) {
        if (query == null || query.trim().isEmpty()) {
            return medicineRepository.findAll();
        }
        return medicineRepository.searchMedicines(query);
    }

    @Override
    public List<Medicine> getLowStockMedicines() {
        return medicineRepository.findLowStockMedicines();
    }

    @Override
    public List<Medicine> getExpiredMedicines() {
        return medicineRepository.findExpiredMedicines(LocalDate.now());
    }

    @Override
    public List<Medicine> getMedicinesExpiringSoon(int days) {
        LocalDate today = LocalDate.now();
        LocalDate alertDate = today.plusDays(days);
        return medicineRepository.findMedicinesExpiringSoon(today, alertDate);
    }

    @Override
    public List<Medicine> getMedicinesByCategory(Long categoryId) {
        return medicineRepository.findByCategoryId(categoryId);
    }

    @Override
    public List<Medicine> getMedicinesBySupplier(Long supplierId) {
        return medicineRepository.findBySupplierId(supplierId);
    }

    @Override
    public void deleteMedicine(Long id) {
        Optional<Medicine> medOpt = medicineRepository.findById(id);
        Long locationId = medOpt.map(m -> m.getStorageLocation() != null ? m.getStorageLocation().getId() : null).orElse(null);

        medicineRepository.deleteById(id);

        if (locationId != null) {
            recalculateOccupied(locationId);
        }
    }

    @Override
    public Medicine updateStock(Long id, Integer quantityChange) {
        Medicine medicine = medicineRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Medicine not found"));
        int newQty = medicine.getQuantity() + quantityChange;
        if (newQty < 0) {
            throw new IllegalArgumentException("Cannot reduce stock below zero");
        }

        // Validate storage capacity constraints if linked to a storage location
        if (medicine.getStorageLocation() != null) {
            com.Pharmacy.Carepulse.model.StorageLocation loc = storageLocationRepository.findById(medicine.getStorageLocation().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Invalid Storage Location"));

            int otherOccupied = loc.getOccupied() - medicine.getQuantity();
            if (otherOccupied < 0) otherOccupied = 0;

            int newOccupied = otherOccupied + newQty;
            if (newOccupied > loc.getCapacity()) {
                int availableSpace = loc.getCapacity() - otherOccupied;
                if (availableSpace < 0) availableSpace = 0;

                // Suggest other locations
                List<com.Pharmacy.Carepulse.model.StorageLocation> alternatives = storageLocationRepository.findAll().stream()
                        .filter(alt -> (alt.getCapacity() - alt.getOccupied()) >= newQty)
                        .collect(java.util.stream.Collectors.toList());

                StringBuilder sb = new StringBuilder();
                sb.append(String.format("Cannot replenish stock for %s. Selected Rack %s (Shelf: %s) available space is only %d, but new total quantity would be %d.",
                        medicine.getName(), loc.getRack(), loc.getShelf(), availableSpace, newQty));

                if (!alternatives.isEmpty()) {
                    sb.append(" Try moving to another location: ");
                    for (com.Pharmacy.Carepulse.model.StorageLocation alt : alternatives) {
                        sb.append(String.format("[Rack %s, Shelf %s (Avail: %d)] ", alt.getRack(), alt.getShelf(), (alt.getCapacity() - alt.getOccupied())));
                    }
                }
                throw new IllegalArgumentException(sb.toString());
            }
        }

        medicine.setQuantity(newQty);
        Medicine saved = medicineRepository.saveAndFlush(medicine);

        if (saved.getStorageLocation() != null) {
            recalculateOccupied(saved.getStorageLocation().getId());
        }

        return saved;
    }

    private void recalculateOccupied(Long locationId) {
        if (locationId == null) return;
        storageLocationRepository.findById(locationId).ifPresent(loc -> {
            int occupied = medicineRepository.getOccupiedQuantityByLocationId(loc.getId());
            loc.setOccupied(occupied);
            storageLocationRepository.saveAndFlush(loc);
        });
    }
}
