package com.Pharmacy.Carepulse.service;

import com.Pharmacy.Carepulse.model.Sale;
import com.Pharmacy.Carepulse.model.User;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SaleService {
    Sale createSale(Sale sale, User pharmacist);
    Optional<Sale> getSaleById(Long id);
    Optional<Sale> getSaleByInvoiceNumber(String invoiceNumber);
    List<Sale> getAllSales();
    List<Sale> searchSales(String query);
    List<Sale> getSalesByDateRange(LocalDateTime start, LocalDateTime end);
    Double getSalesTotalForDateRange(LocalDateTime start, LocalDateTime end);
    String generateInvoiceNumber();
}
