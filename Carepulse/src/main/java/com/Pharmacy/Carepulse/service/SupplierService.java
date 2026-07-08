package com.Pharmacy.Carepulse.service;

import com.Pharmacy.Carepulse.model.Supplier;
import java.util.List;
import java.util.Optional;

public interface SupplierService {
    Supplier saveSupplier(Supplier supplier);
    Optional<Supplier> getSupplierById(Long id);
    Optional<Supplier> getSupplierByName(String name);
    List<Supplier> getAllSuppliers();
    List<Supplier> searchSuppliers(String query);
    void deleteSupplier(Long id);
}
