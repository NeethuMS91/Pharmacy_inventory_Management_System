package com.Pharmacy.Carepulse.repository;

import com.Pharmacy.Carepulse.model.SaleItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SaleItemRepository extends JpaRepository<SaleItem, Long> {
    List<SaleItem> findBySaleId(Long saleId);

    @org.springframework.data.jpa.repository.Query("SELECT si.medicine.name, SUM(si.quantity) as totalQty FROM SaleItem si GROUP BY si.medicine.name ORDER BY totalQty DESC")
    List<Object[]> getFastMovingMedicines(org.springframework.data.domain.Pageable pageable);
}
