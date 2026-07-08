package com.Pharmacy.Carepulse.controller;

import com.Pharmacy.Carepulse.model.Role;
import com.Pharmacy.Carepulse.model.User;
import com.Pharmacy.Carepulse.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserService userService;
    private final MedicineService medicineService;
    private final SupplierService supplierService;
    private final SaleService saleService;
    private final CategoryService categoryService;
    private final com.Pharmacy.Carepulse.service.SmsService smsService;

    public AdminController(UserService userService, MedicineService medicineService,
                           SupplierService supplierService, SaleService saleService, CategoryService categoryService, com.Pharmacy.Carepulse.service.SmsService smsService) {
        this.userService = userService;
        this.medicineService = medicineService;
        this.supplierService = supplierService;
        this.saleService = saleService;
        this.categoryService = categoryService;
        this.smsService = smsService;
    }

    @GetMapping("/notifications")
    public String showNotifications(Model model) {
        model.addAttribute("notifications", smsService.getAllNotifications());
        return "notifications/list";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        // Fetch dashboard statistics
        long totalMedicines = medicineService.getAllMedicines().size();
        long availableStock = medicineService.getAllMedicines().stream()
                .mapToLong(m -> m.getQuantity() != null ? m.getQuantity() : 0)
                .sum();
        long lowStockCount = medicineService.getLowStockMedicines().size();
        long expiredCount = medicineService.getExpiredMedicines().size();
        long suppliersCount = supplierService.getAllSuppliers().size();

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().atTime(LocalTime.MAX);
        Double todaySales = saleService.getSalesTotalForDateRange(todayStart, todayEnd);

        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        Double monthlySales = saleService.getSalesTotalForDateRange(monthStart, todayEnd);

        model.addAttribute("totalMedicines", totalMedicines);
        model.addAttribute("availableStock", availableStock);
        model.addAttribute("lowStockCount", lowStockCount);
        model.addAttribute("expiredCount", expiredCount);
        model.addAttribute("suppliersCount", suppliersCount);
        model.addAttribute("todaySales", todaySales);
        model.addAttribute("monthlySales", monthlySales);

        return "admin/dashboard";
    }

    // --- USER MANAGEMENT ---
    @GetMapping("/users")
    public String listUsers(Model model) {
        model.addAttribute("users", userService.getStaffUsers());
        model.addAttribute("newUser", new User());
        model.addAttribute("roles", List.of(Role.PHARMACIST, Role.STOCK_MANAGER));
        return "admin/users";
    }

    @PostMapping("/users/add")
    public String addUser(@ModelAttribute("newUser") User user, RedirectAttributes redirectAttributes) {
        try {
            if (userService.getUserByUsername(user.getUsername()).isPresent()) {
                redirectAttributes.addFlashAttribute("error", "Username already exists!");
                return "redirect:/admin/users";
            }
            userService.saveUser(user);
            redirectAttributes.addFlashAttribute("success", "User created successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to create user: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/edit")
    public String editUser(@ModelAttribute("user") User user, RedirectAttributes redirectAttributes) {
        try {
            User existing = userService.getUserById(user.getId())
                    .orElseThrow(() -> new IllegalArgumentException("User not found"));
            
            existing.setFullName(user.getFullName());
            existing.setEmail(user.getEmail());
            existing.setPhone(user.getPhone());
            existing.setRole(user.getRole());
            
            // Only update password if a new one is provided
            if (user.getPassword() != null && !user.getPassword().trim().isEmpty()) {
                existing.setPassword(user.getPassword());
            }

            userService.saveUser(existing);
            redirectAttributes.addFlashAttribute("success", "User updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to update user: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/users/toggle-status/{id}")
    public String toggleUserStatus(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            User user = userService.toggleUserStatus(id);
            String status = user.isActive() ? "activated" : "deactivated";
            redirectAttributes.addFlashAttribute("success", "User " + user.getUsername() + " has been " + status + ".");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to toggle status: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/users/delete/{id}")
    public String deleteUser(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            userService.deleteUser(id);
            redirectAttributes.addFlashAttribute("success", "User deleted successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to delete user: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }

    // --- MEDICINE & INVENTORY VIEW ---
    @GetMapping("/medicines")
    public String viewMedicines(Model model, @RequestParam(value = "query", required = false) String query) {
        if (query != null && !query.trim().isEmpty()) {
            model.addAttribute("medicines", medicineService.searchMedicines(query));
            model.addAttribute("query", query);
        } else {
            model.addAttribute("medicines", medicineService.getAllMedicines());
        }
        return "admin/medicines";
    }

    // --- REPORTS ---
    @GetMapping("/reports")
    public String viewReports(Model model, 
                              @RequestParam(value = "reportType", defaultValue = "sales") String reportType,
                              @RequestParam(value = "startDate", required = false) String startDateStr,
                              @RequestParam(value = "endDate", required = false) String endDateStr) {
        
        LocalDate start = (startDateStr == null || startDateStr.isEmpty()) ? LocalDate.now().minusMonths(1) : LocalDate.parse(startDateStr);
        LocalDate end = (endDateStr == null || endDateStr.isEmpty()) ? LocalDate.now() : LocalDate.parse(endDateStr);
        
        model.addAttribute("startDate", start);
        model.addAttribute("endDate", end);
        model.addAttribute("reportType", reportType);

        switch (reportType) {
            case "low-stock":
                model.addAttribute("lowStockMedicines", medicineService.getLowStockMedicines());
                break;
            case "expired":
                model.addAttribute("expiredMedicines", medicineService.getExpiredMedicines());
                break;
            case "suppliers":
                model.addAttribute("suppliers", supplierService.getAllSuppliers());
                break;
            case "sales":
            default:
                LocalDateTime startDateTime = start.atStartOfDay();
                LocalDateTime endDateTime = end.atTime(LocalTime.MAX);
                model.addAttribute("sales", saleService.getSalesByDateRange(startDateTime, endDateTime));
                model.addAttribute("totalSalesAmount", saleService.getSalesTotalForDateRange(startDateTime, endDateTime));
                break;
        }

        return "admin/reports";
    }
}
