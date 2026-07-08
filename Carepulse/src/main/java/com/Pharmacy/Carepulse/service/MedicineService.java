package com.Pharmacy.Carepulse.service;

import com.Pharmacy.Carepulse.model.Medicine;
import java.util.List;
import java.util.Optional;

public interface MedicineService {
    Medicine saveMedicine(Medicine medicine);
    Optional<Medicine> getMedicineById(Long id);
    Optional<Medicine> getMedicineByBatchNumber(String batchNumber);
    boolean isBatchDuplicate(String batchNumber);
    boolean isMedicineDuplicateInBatch(String name, String batchNumber);
    List<Medicine> getAllMedicines();
    List<Medicine> searchMedicines(String query);
    List<Medicine> getLowStockMedicines();
    List<Medicine> getExpiredMedicines();
    List<Medicine> getMedicinesExpiringSoon(int days);
    List<Medicine> getMedicinesByCategory(Long categoryId);
    List<Medicine> getMedicinesBySupplier(Long supplierId);
    void deleteMedicine(Long id);
    Medicine updateStock(Long id, Integer quantityChange);
}
