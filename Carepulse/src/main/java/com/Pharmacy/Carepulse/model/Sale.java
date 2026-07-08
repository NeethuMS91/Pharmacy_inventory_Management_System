package com.Pharmacy.Carepulse.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "sales")
public class Sale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Invoice number is required")
    @Column(unique = true, nullable = false)
    private String invoiceNumber;

    @NotNull(message = "Sale date is required")
    @Column(nullable = false)
    private LocalDateTime saleDate;

    @ManyToOne(optional = false)
    @JoinColumn(name = "pharmacist_id", nullable = false)
    private User pharmacist;

    @NotNull(message = "Total amount is required")
    @Column(nullable = false)
    private Double totalAmount = 0.0;

    @NotNull(message = "GST amount is required")
    @Column(nullable = false)
    private Double gstAmount = 0.0;

    @NotNull(message = "Grand total is required")
    @Column(nullable = false)
    private Double grandTotal = 0.0;

    private String customerName;
    private String customerPhone;

    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SaleItem> saleItems = new ArrayList<>();

    public Sale() {
        this.saleDate = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public LocalDateTime getSaleDate() {
        return saleDate;
    }

    public void setSaleDate(LocalDateTime saleDate) {
        this.saleDate = saleDate;
    }

    public User getPharmacist() {
        return pharmacist;
    }

    public void setPharmacist(User pharmacist) {
        this.pharmacist = pharmacist;
    }

    public Double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(Double totalAmount) {
        this.totalAmount = totalAmount;
    }

    public Double getGstAmount() {
        return gstAmount;
    }

    public void setGstAmount(Double gstAmount) {
        this.gstAmount = gstAmount;
    }

    public Double getGrandTotal() {
        return grandTotal;
    }

    public void setGrandTotal(Double grandTotal) {
        this.grandTotal = grandTotal;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public List<SaleItem> getSaleItems() {
        return saleItems;
    }

    public void setSaleItems(List<SaleItem> saleItems) {
        this.saleItems = saleItems;
    }

    public void addSaleItem(SaleItem item) {
        saleItems.add(item);
        item.setSale(this);
        calculateTotals();
    }

    public void removeSaleItem(SaleItem item) {
        saleItems.remove(item);
        item.setSale(null);
        calculateTotals();
    }

    public void calculateTotals() {
        double subtotal = 0.0;
        for (SaleItem item : saleItems) {
            subtotal += item.getTotalPrice();
        }
        this.totalAmount = subtotal;
        // GST Calculation (18% flat rate for simple layout, can make custom)
        this.gstAmount = Math.round(subtotal * 0.18 * 100.0) / 100.0;
        this.grandTotal = Math.round((subtotal + this.gstAmount) * 100.0) / 100.0;
    }
}
