package com.Pharmacy.Carepulse.controller;

import com.Pharmacy.Carepulse.model.Medicine;
import com.Pharmacy.Carepulse.model.Sale;
import com.Pharmacy.Carepulse.model.SaleItem;
import com.Pharmacy.Carepulse.model.User;
import com.Pharmacy.Carepulse.service.MedicineService;
import com.Pharmacy.Carepulse.service.SaleService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/pharmacist")
public class PharmacistController {

    private final MedicineService medicineService;
    private final SaleService saleService;
    private final com.Pharmacy.Carepulse.service.SmsService smsService;

    public PharmacistController(MedicineService medicineService, SaleService saleService, com.Pharmacy.Carepulse.service.SmsService smsService) {
        this.medicineService = medicineService;
        this.saleService = saleService;
        this.smsService = smsService;
    }

    @GetMapping("/notifications")
    public String showNotifications(HttpSession session, Model model) {
        User user = (User) session.getAttribute("currentUser");
        model.addAttribute("notifications", smsService.getAllNotifications());
        return "notifications/list";
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        User user = (User) session.getAttribute("currentUser");
        
        long totalMedicines = medicineService.getAllMedicines().size();
        long availableStock = medicineService.getAllMedicines().stream()
                .mapToLong(m -> m.getQuantity() != null ? m.getQuantity() : 0)
                .sum();
        long lowStockCount = medicineService.getLowStockMedicines().size();

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().atTime(LocalTime.MAX);
        Double todaySales = saleService.getSalesTotalForDateRange(todayStart, todayEnd);

        model.addAttribute("totalMedicines", totalMedicines);
        model.addAttribute("availableStock", availableStock);
        model.addAttribute("lowStockCount", lowStockCount);
        model.addAttribute("todaySales", todaySales);

        return "pharmacist/dashboard";
    }

    @GetMapping("/medicines")
    public String viewMedicines(Model model, @RequestParam(value = "query", required = false) String query) {
        if (query != null && !query.trim().isEmpty()) {
            model.addAttribute("medicines", medicineService.searchMedicines(query));
            model.addAttribute("query", query);
        } else {
            model.addAttribute("medicines", medicineService.getAllMedicines());
        }
        return "pharmacist/medicines";
    }

    // --- BILLING / POS SYSTEM ---
    @GetMapping("/billing")
    public String billingPage(Model model) {
        // We will pass an empty Sale object
        model.addAttribute("sale", new Sale());
        // Get all active, in-stock, and non-expired medicines
        List<Medicine> medicines = medicineService.getAllMedicines().stream()
                .filter(m -> "Active".equalsIgnoreCase(m.getStatus()) && m.getQuantity() > 0 && !m.isExpired())
                .collect(Collectors.toList());
        model.addAttribute("availableMedicines", medicines);
        return "pharmacist/billing";
    }

    // AJAX Endpoint for live searching medicines in billing page
    @GetMapping("/api/medicines/search")
    @ResponseBody
    public ResponseEntity<List<Medicine>> searchMedicinesApi(@RequestParam("term") String query) {
        List<Medicine> list = medicineService.searchMedicines(query).stream()
                .filter(m -> "Active".equalsIgnoreCase(m.getStatus()) && m.getQuantity() > 0 && !m.isExpired())
                .collect(Collectors.toList());
        return ResponseEntity.ok(list);
    }

    @PostMapping("/sell")
    public String processSale(@RequestParam(value = "medicineIds", required = false) List<Long> medicineIds,
                              @RequestParam(value = "quantities", required = false) List<Integer> quantities,
                              @RequestParam(value = "customerName", required = false) String customerName,
                              @RequestParam(value = "customerPhone", required = false) String customerPhone,
                              HttpSession session, RedirectAttributes redirectAttributes) {
        try {
            if (medicineIds == null || medicineIds.isEmpty() || quantities == null || quantities.isEmpty()) {
                throw new IllegalArgumentException("No items selected to sell!");
            }
            if (medicineIds.size() != quantities.size()) {
                throw new IllegalArgumentException("Items and quantities do not match!");
            }

            User pharmacist = (User) session.getAttribute("currentUser");
            Sale sale = new Sale();
            sale.setCustomerName(customerName);
            sale.setCustomerPhone(customerPhone);

            for (int i = 0; i < medicineIds.size(); i++) {
                Long medId = medicineIds.get(i);
                Integer qty = quantities.get(i);
                if (qty == null || qty <= 0) continue;

                Medicine medicine = medicineService.getMedicineById(medId)
                        .orElseThrow(() -> new IllegalArgumentException("Medicine not found with ID: " + medId));

                SaleItem item = new SaleItem();
                item.setMedicine(medicine);
                item.setQuantity(qty);
                item.setUnitPrice(medicine.getSellingPrice());
                item.setTotalPrice(qty * medicine.getSellingPrice());

                sale.addSaleItem(item);
            }

            if (sale.getSaleItems().isEmpty()) {
                throw new IllegalArgumentException("Invoice cannot be empty!");
            }

            Sale savedSale = saleService.createSale(sale, pharmacist);
            redirectAttributes.addFlashAttribute("success", "Invoice generated successfully!");
            return "redirect:/pharmacist/invoice/" + savedSale.getInvoiceNumber();

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/pharmacist/billing";
        }
    }

    @GetMapping("/invoice/{invoiceNumber}")
    public String viewInvoice(@PathVariable("invoiceNumber") String invoiceNumber, Model model) {
        Sale sale = saleService.getSaleByInvoiceNumber(invoiceNumber)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found: " + invoiceNumber));
        model.addAttribute("sale", sale);
        return "pharmacist/invoice";
    }

    @GetMapping("/sales-history")
    public String salesHistory(Model model, @RequestParam(value = "query", required = false) String query) {
        if (query != null && !query.trim().isEmpty()) {
            model.addAttribute("sales", saleService.searchSales(query));
            model.addAttribute("query", query);
        } else {
            model.addAttribute("sales", saleService.getAllSales());
        }
        return "pharmacist/sales_history";
    }
}
