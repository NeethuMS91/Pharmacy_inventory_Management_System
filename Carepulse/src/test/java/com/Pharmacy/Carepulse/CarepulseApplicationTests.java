package com.Pharmacy.Carepulse;

import com.Pharmacy.Carepulse.model.*;
import com.Pharmacy.Carepulse.repository.MedicineRepository;
import com.Pharmacy.Carepulse.repository.SaleRepository;
import com.Pharmacy.Carepulse.service.impl.SaleServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CarepulseApplicationTests {

    @Mock
    private SaleRepository saleRepository;

    @Mock
    private MedicineRepository medicineRepository;

    @InjectMocks
    private SaleServiceImpl saleService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testSellExpiredMedicineThrowsException() {
        // Arrange
        User pharmacist = new User();
        pharmacist.setRole(Role.PHARMACIST);

        Medicine expiredMedicine = new Medicine();
        expiredMedicine.setId(1L);
        expiredMedicine.setName("Paracetamol");
        expiredMedicine.setExpiryDate(LocalDate.now().minusDays(5)); // Expired
        expiredMedicine.setQuantity(10);
        expiredMedicine.setSellingPrice(15.0);

        SaleItem item = new SaleItem();
        item.setMedicine(expiredMedicine);
        item.setQuantity(2);

        Sale sale = new Sale();
        sale.addSaleItem(item);

        when(medicineRepository.findById(1L)).thenReturn(Optional.of(expiredMedicine));

        // Act & Assert
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            saleService.createSale(sale, pharmacist);
        });

        assertTrue(exception.getMessage().contains("Cannot sell expired medicine"));
        verify(saleRepository, never()).save(any(Sale.class));
    }

    @Test
    void testSellZeroStockMedicineThrowsException() {
        // Arrange
        User pharmacist = new User();
        pharmacist.setRole(Role.PHARMACIST);

        Medicine outOfStockMedicine = new Medicine();
        outOfStockMedicine.setId(2L);
        outOfStockMedicine.setName("Amoxicillin");
        outOfStockMedicine.setExpiryDate(LocalDate.now().plusMonths(5));
        outOfStockMedicine.setQuantity(0); // Zero Stock
        outOfStockMedicine.setSellingPrice(20.0);

        SaleItem item = new SaleItem();
        item.setMedicine(outOfStockMedicine);
        item.setQuantity(1);

        Sale sale = new Sale();
        sale.addSaleItem(item);

        when(medicineRepository.findById(2L)).thenReturn(Optional.of(outOfStockMedicine));

        // Act & Assert
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            saleService.createSale(sale, pharmacist);
        });

        assertTrue(exception.getMessage().contains("is out of stock"));
    }

    @Test
    void testSellQuantityExceedsAvailableStockThrowsException() {
        // Arrange
        User pharmacist = new User();
        pharmacist.setRole(Role.PHARMACIST);

        Medicine medicine = new Medicine();
        medicine.setId(3L);
        medicine.setName("Cough Syrup");
        medicine.setExpiryDate(LocalDate.now().plusMonths(5));
        medicine.setQuantity(5); // Available: 5
        medicine.setSellingPrice(50.0);

        SaleItem item = new SaleItem();
        item.setMedicine(medicine);
        item.setQuantity(6); // Requested: 6 (Exceeds stock)

        Sale sale = new Sale();
        sale.addSaleItem(item);

        when(medicineRepository.findById(3L)).thenReturn(Optional.of(medicine));

        // Act & Assert
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            saleService.createSale(sale, pharmacist);
        });

        assertTrue(exception.getMessage().contains("Insufficient stock"));
    }

    @Test
    void testSuccessfulSaleDecrementsStock() {
        // Arrange
        User pharmacist = new User();
        pharmacist.setRole(Role.PHARMACIST);

        Medicine medicine = new Medicine();
        medicine.setId(4L);
        medicine.setName("Vitamin C");
        medicine.setExpiryDate(LocalDate.now().plusMonths(12));
        medicine.setQuantity(20); // Available: 20
        medicine.setSellingPrice(5.0);

        SaleItem item = new SaleItem();
        item.setMedicine(medicine);
        item.setQuantity(5); // Sell: 5

        Sale sale = new Sale();
        sale.addSaleItem(item);

        when(medicineRepository.findById(4L)).thenReturn(Optional.of(medicine));
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Sale createdSale = saleService.createSale(sale, pharmacist);

        // Assert
        assertEquals(15, medicine.getQuantity()); // Stock decremented by 5
        assertEquals(25.0, createdSale.getTotalAmount()); // 5 * ₹5 = ₹25.0
        verify(medicineRepository, times(1)).save(medicine);
        verify(saleRepository, times(1)).save(sale);
    }
}
