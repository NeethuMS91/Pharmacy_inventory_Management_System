package com.Pharmacy.Carepulse.controller;

import com.Pharmacy.Carepulse.model.Category;
import com.Pharmacy.Carepulse.model.Medicine;
import com.Pharmacy.Carepulse.model.Supplier;
import com.Pharmacy.Carepulse.service.CategoryService;
import com.Pharmacy.Carepulse.service.MedicineService;
import com.Pharmacy.Carepulse.service.SupplierService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/stock")
public class StockManagerController {

    private final MedicineService medicineService;
    private final CategoryService categoryService;
    private final SupplierService supplierService;
    private final com.Pharmacy.Carepulse.service.StorageLocationService storageLocationService;

    public StockManagerController(MedicineService medicineService, CategoryService categoryService, 
                                  SupplierService supplierService, com.Pharmacy.Carepulse.service.StorageLocationService storageLocationService) {
        this.medicineService = medicineService;
        this.categoryService = categoryService;
        this.supplierService = supplierService;
        this.storageLocationService = storageLocationService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        long totalMedicines = medicineService.getAllMedicines().size();
        long lowStockCount = medicineService.getLowStockMedicines().size();
        long expiredCount = medicineService.getExpiredMedicines().size();
        long suppliersCount = supplierService.getAllSuppliers().size();

        model.addAttribute("totalMedicines", totalMedicines);
        model.addAttribute("lowStockCount", lowStockCount);
        model.addAttribute("expiredCount", expiredCount);
        model.addAttribute("suppliersCount", suppliersCount);

        return "stock/dashboard";
    }

    // --- MEDICINES CRUD ---
    @GetMapping("/medicines")
    public String listMedicines(Model model, @RequestParam(value = "query", required = false) String query) {
        if (query != null && !query.trim().isEmpty()) {
            model.addAttribute("medicines", medicineService.searchMedicines(query));
            model.addAttribute("query", query);
        } else {
            model.addAttribute("medicines", medicineService.getAllMedicines());
        }
        model.addAttribute("newMedicine", new Medicine());
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("suppliers", supplierService.getAllSuppliers());
        model.addAttribute("storageLocations", storageLocationService.getAllStorageLocations());
        return "stock/medicines";
    }

    @PostMapping("/medicines/add")
    public String addMedicine(@ModelAttribute("newMedicine") Medicine medicine, RedirectAttributes redirectAttributes) {
        try {
            medicineService.saveMedicine(medicine);
            redirectAttributes.addFlashAttribute("success", "Medicine added successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/stock/medicines";
    }

    @PostMapping("/medicines/edit")
    public String editMedicine(@ModelAttribute("medicine") Medicine medicine, RedirectAttributes redirectAttributes) {
        try {
            Medicine existing = medicineService.getMedicineById(medicine.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Medicine not found"));
            existing.setName(medicine.getName());
            existing.setCategory(medicine.getCategory());
            existing.setSupplier(medicine.getSupplier());
            existing.setBatchNumber(medicine.getBatchNumber());
            existing.setMfgDate(medicine.getMfgDate());
            existing.setExpiryDate(medicine.getExpiryDate());
            existing.setPurchasePrice(medicine.getPurchasePrice());
            existing.setSellingPrice(medicine.getSellingPrice());
            existing.setQuantity(medicine.getQuantity());
            existing.setReorderLevel(medicine.getReorderLevel());
            existing.setDescription(medicine.getDescription());
            existing.setStatus(medicine.getStatus());
            existing.setStorageLocation(medicine.getStorageLocation());
            existing.setRequiresRegularUsage(medicine.getRequiresRegularUsage());

            medicineService.saveMedicine(existing);
            redirectAttributes.addFlashAttribute("success", "Medicine updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/stock/medicines";
    }

    @PostMapping("/medicines/add-stock")
    public String receiveNewStock(@RequestParam("id") Long id, @RequestParam("qty") Integer qty, RedirectAttributes redirectAttributes) {
        try {
            if (qty <= 0) {
                throw new IllegalArgumentException("Received quantity must be positive!");
            }
            medicineService.updateStock(id, qty);
            redirectAttributes.addFlashAttribute("success", "Stock replenished successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/stock/medicines";
    }

    @GetMapping("/medicines/delete/{id}")
    public String deleteMedicine(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            medicineService.deleteMedicine(id);
            redirectAttributes.addFlashAttribute("success", "Medicine deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/stock/medicines";
    }

    // --- CATEGORIES CRUD ---
    @GetMapping("/categories")
    public String listCategories(Model model, @RequestParam(value = "query", required = false) String query) {
        if (query != null && !query.trim().isEmpty()) {
            model.addAttribute("categories", categoryService.searchCategories(query));
            model.addAttribute("query", query);
        } else {
            model.addAttribute("categories", categoryService.getAllCategories());
        }
        model.addAttribute("newCategory", new Category());
        return "stock/categories";
    }

    @PostMapping("/categories/add")
    public String addCategory(@ModelAttribute("newCategory") Category category, RedirectAttributes redirectAttributes) {
        try {
            if (categoryService.getCategoryByName(category.getName()).isPresent()) {
                redirectAttributes.addFlashAttribute("error", "Category name already exists!");
                return "redirect:/stock/categories";
            }
            categoryService.saveCategory(category);
            redirectAttributes.addFlashAttribute("success", "Category created successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/stock/categories";
    }

    @PostMapping("/categories/edit")
    public String editCategory(@ModelAttribute("category") Category category, RedirectAttributes redirectAttributes) {
        try {
            Category existing = categoryService.getCategoryById(category.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Category not found"));
            existing.setName(category.getName());
            existing.setDescription(category.getDescription());
            categoryService.saveCategory(existing);
            redirectAttributes.addFlashAttribute("success", "Category updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/stock/categories";
    }

    @GetMapping("/categories/delete/{id}")
    public String deleteCategory(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            categoryService.deleteCategory(id);
            redirectAttributes.addFlashAttribute("success", "Category deleted successfully!");
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("error", "Cannot delete category: It is currently linked to one or more active medicines. Please delete or reassign those medicines first.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/stock/categories";
    }

    // --- SUPPLIERS CRUD ---
    @GetMapping("/suppliers")
    public String listSuppliers(Model model, @RequestParam(value = "query", required = false) String query) {
        if (query != null && !query.trim().isEmpty()) {
            model.addAttribute("suppliers", supplierService.searchSuppliers(query));
            model.addAttribute("query", query);
        } else {
            model.addAttribute("suppliers", supplierService.getAllSuppliers());
        }
        model.addAttribute("newSupplier", new Supplier());
        return "stock/suppliers";
    }

    @PostMapping("/suppliers/add")
    public String addSupplier(@ModelAttribute("newSupplier") Supplier supplier, RedirectAttributes redirectAttributes) {
        try {
            if (supplierService.getSupplierByName(supplier.getName()).isPresent()) {
                redirectAttributes.addFlashAttribute("error", "Supplier name already exists!");
                return "redirect:/stock/suppliers";
            }
            supplierService.saveSupplier(supplier);
            redirectAttributes.addFlashAttribute("success", "Supplier created successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/stock/suppliers";
    }

    @PostMapping("/suppliers/edit")
    public String editSupplier(@ModelAttribute("supplier") Supplier supplier, RedirectAttributes redirectAttributes) {
        try {
            Supplier existing = supplierService.getSupplierById(supplier.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Supplier not found"));
            existing.setName(supplier.getName());
            existing.setContactPerson(supplier.getContactPerson());
            existing.setPhone(supplier.getPhone());
            existing.setEmail(supplier.getEmail());
            existing.setAddress(supplier.getAddress());
            supplierService.saveSupplier(existing);
            redirectAttributes.addFlashAttribute("success", "Supplier updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/stock/suppliers";
    }

    @GetMapping("/suppliers/delete/{id}")
    public String deleteSupplier(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            supplierService.deleteSupplier(id);
            redirectAttributes.addFlashAttribute("success", "Supplier deleted successfully!");
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("error", "Cannot delete supplier: It is currently linked to one or more active medicines. Please delete or reassign those medicines first.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/stock/suppliers";
    }

    // --- ALERTS VIEWS ---
    @GetMapping("/reports/low-stock")
    public String lowStockReport(Model model) {
        model.addAttribute("medicines", medicineService.getLowStockMedicines());
        return "stock/low-stock";
    }

    @GetMapping("/reports/expired")
    public String expiredReport(Model model) {
        model.addAttribute("medicines", medicineService.getExpiredMedicines());
        return "stock/expired";
    }
}
