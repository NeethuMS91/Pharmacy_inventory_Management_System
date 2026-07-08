package com.Pharmacy.Carepulse.repository;

import com.Pharmacy.Carepulse.model.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SaleRepository extends JpaRepository<Sale, Long> {

    Optional<Sale> findByInvoiceNumber(String invoiceNumber);

    List<Sale> findBySaleDateBetweenOrderBySaleDateDesc(LocalDateTime start, LocalDateTime end);

    @Query("SELECT s FROM Sale s WHERE LOWER(s.invoiceNumber) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(s.customerName) LIKE LOWER(CONCAT('%', :query, '%')) ORDER BY s.saleDate DESC")
    List<Sale> searchSales(@Param("query") String query);

    @Query("SELECT COALESCE(SUM(s.grandTotal), 0.0) FROM Sale s WHERE s.saleDate >= :start AND s.saleDate <= :end")
    Double getSalesAmountBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
