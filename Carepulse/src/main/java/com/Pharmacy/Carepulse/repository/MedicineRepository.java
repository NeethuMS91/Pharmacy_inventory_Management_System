package com.Pharmacy.Carepulse.repository;

import com.Pharmacy.Carepulse.model.Medicine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface MedicineRepository extends JpaRepository<Medicine, Long> {

    Optional<Medicine> findByBatchNumber(String batchNumber);

    boolean existsByNameAndBatchNumber(String name, String batchNumber);

    @Query("SELECT m FROM Medicine m WHERE LOWER(m.name) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(m.batchNumber) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<Medicine> searchMedicines(@Param("query") String query);

    @Query("SELECT m FROM Medicine m WHERE m.quantity <= m.reorderLevel")
    List<Medicine> findLowStockMedicines();

    @Query("SELECT m FROM Medicine m WHERE m.expiryDate < :date")
    List<Medicine> findExpiredMedicines(@Param("date") LocalDate date);

    @Query("SELECT m FROM Medicine m WHERE m.expiryDate >= :today AND m.expiryDate <= :alertDate")
    List<Medicine> findMedicinesExpiringSoon(@Param("today") LocalDate today, @Param("alertDate") LocalDate alertDate);

    List<Medicine> findByCategoryId(Long categoryId);

    List<Medicine> findBySupplierId(Long supplierId);

    List<Medicine> findByStorageLocationId(Long storageLocationId);

    List<Medicine> findByStorageLocation(com.Pharmacy.Carepulse.model.StorageLocation storageLocation);

    @Query("SELECT COALESCE(SUM(m.quantity), 0) FROM Medicine m WHERE m.storageLocation.id = :locationId")
    Integer getOccupiedQuantityByLocationId(@Param("locationId") Long locationId);

    @Query("SELECT COALESCE(m.quantity, 0) FROM Medicine m WHERE m.id = :medicineId AND m.storageLocation.id = :locationId")
    Integer getQuantityOfMedicineInLocation(@Param("medicineId") Long medicineId, @Param("locationId") Long locationId);

    @Query("SELECT m.storageLocation.id FROM Medicine m WHERE m.id = :medicineId")
    Long getStorageLocationIdOfMedicine(@Param("medicineId") Long medicineId);
}
