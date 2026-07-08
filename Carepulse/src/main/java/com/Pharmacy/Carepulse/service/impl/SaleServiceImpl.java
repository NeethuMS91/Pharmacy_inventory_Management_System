package com.Pharmacy.Carepulse.service.impl;

import com.Pharmacy.Carepulse.model.Medicine;
import com.Pharmacy.Carepulse.model.Sale;
import com.Pharmacy.Carepulse.model.SaleItem;
import com.Pharmacy.Carepulse.model.User;
import com.Pharmacy.Carepulse.repository.MedicineRepository;
import com.Pharmacy.Carepulse.repository.SaleRepository;
import com.Pharmacy.Carepulse.service.SaleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class SaleServiceImpl implements SaleService {

    private final SaleRepository saleRepository;
    private final MedicineRepository medicineRepository;
    private final com.Pharmacy.Carepulse.repository.StorageLocationRepository storageLocationRepository;
    private final com.Pharmacy.Carepulse.service.SmsService smsService;

    public SaleServiceImpl(SaleRepository saleRepository, MedicineRepository medicineRepository, com.Pharmacy.Carepulse.repository.StorageLocationRepository storageLocationRepository, com.Pharmacy.Carepulse.service.SmsService smsService) {
        this.saleRepository = saleRepository;
        this.medicineRepository = medicineRepository;
        this.storageLocationRepository = storageLocationRepository;
        this.smsService = smsService;
    }

    @Override
    public Sale createSale(Sale sale, User pharmacist) {
        sale.setPharmacist(pharmacist);
        sale.setInvoiceNumber(generateInvoiceNumber());
        sale.setSaleDate(LocalDateTime.now());

        // Validate items and adjust stock
        for (SaleItem item : sale.getSaleItems()) {
            Medicine medicine = medicineRepository.findById(item.getMedicine().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Medicine not found with ID: " + item.getMedicine().getId()));

            // Rule 1: Expired medicines cannot be sold.
            if (medicine.isExpired()) {
                throw new IllegalArgumentException("Cannot sell expired medicine: " + medicine.getName() + " (Batch: " + medicine.getBatchNumber() + ")");
            }

            // Rule 2: Medicines with zero stock cannot be sold.
            if (medicine.getQuantity() <= 0) {
                throw new IllegalArgumentException("Medicine is out of stock: " + medicine.getName());
            }

            // Rule 3: Selling quantity cannot exceed available quantity.
            if (item.getQuantity() > medicine.getQuantity()) {
                throw new IllegalArgumentException("Insufficient stock for: " + medicine.getName() + 
                    ". Available: " + medicine.getQuantity() + ", Requested: " + item.getQuantity());
            }

            // Rule 4: Stock should automatically decrease after every sale.
            medicine.setQuantity(medicine.getQuantity() - item.getQuantity());
            Medicine savedMed = medicineRepository.saveAndFlush(medicine);

            // Update rack occupied capacity dynamically after stock deduction
            if (savedMed.getStorageLocation() != null) {
                Long locId = savedMed.getStorageLocation().getId();
                storageLocationRepository.findById(locId).ifPresent(loc -> {
                    int occupied = medicineRepository.getOccupiedQuantityByLocationId(loc.getId());
                    loc.setOccupied(occupied);
                    storageLocationRepository.saveAndFlush(loc);
                });
            }

            // Bind item properties
            item.setMedicine(medicine);
            item.setUnitPrice(medicine.getSellingPrice());
            item.setTotalPrice(item.getQuantity() * medicine.getSellingPrice());
            item.setSale(sale);
        }

        sale.calculateTotals();
        Sale savedSale = saleRepository.saveAndFlush(sale);
        try {
            smsService.sendInvoiceSms(savedSale);
        } catch (Exception e) {
            // Log exception to prevent rolling back successful billing transaction if SMS logging encounters an error
            System.err.println("Failed to send customer purchase SMS: " + e.getMessage());
        }
        return savedSale;
    }

    @Override
    public Optional<Sale> getSaleById(Long id) {
        return saleRepository.findById(id);
    }

    @Override
    public Optional<Sale> getSaleByInvoiceNumber(String invoiceNumber) {
        return saleRepository.findByInvoiceNumber(invoiceNumber);
    }

    @Override
    public List<Sale> getAllSales() {
        return saleRepository.findAll();
    }

    @Override
    public List<Sale> searchSales(String query) {
        if (query == null || query.trim().isEmpty()) {
            return saleRepository.findAll();
        }
        return saleRepository.searchSales(query);
    }

    @Override
    public List<Sale> getSalesByDateRange(LocalDateTime start, LocalDateTime end) {
        return saleRepository.findBySaleDateBetweenOrderBySaleDateDesc(start, end);
    }

    @Override
    public Double getSalesTotalForDateRange(LocalDateTime start, LocalDateTime end) {
        return saleRepository.getSalesAmountBetween(start, end);
    }

    @Override
    public String generateInvoiceNumber() {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        return "CP-" + now.format(formatter);
    }
}
