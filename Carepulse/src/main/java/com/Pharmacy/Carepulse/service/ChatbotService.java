package com.Pharmacy.Carepulse.service;

import com.Pharmacy.Carepulse.model.Medicine;
import com.Pharmacy.Carepulse.model.Supplier;
import com.Pharmacy.Carepulse.repository.MedicineRepository;
import com.Pharmacy.Carepulse.repository.SupplierRepository;
import com.Pharmacy.Carepulse.repository.SaleRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ChatbotService {

    private final MedicineRepository medicineRepository;
    private final SupplierRepository supplierRepository;
    private final SaleRepository saleRepository;
    private final com.Pharmacy.Carepulse.repository.StorageLocationRepository storageLocationRepository;
    private final com.Pharmacy.Carepulse.repository.SaleItemRepository saleItemRepository;
    private final com.Pharmacy.Carepulse.repository.CategoryRepository categoryRepository;

    private final com.Pharmacy.Carepulse.repository.SmsNotificationRepository smsNotificationRepository;

    public ChatbotService(MedicineRepository medicineRepository, 
                          SupplierRepository supplierRepository, 
                          SaleRepository saleRepository,
                          com.Pharmacy.Carepulse.repository.StorageLocationRepository storageLocationRepository,
                          com.Pharmacy.Carepulse.repository.SaleItemRepository saleItemRepository,
                          com.Pharmacy.Carepulse.repository.CategoryRepository categoryRepository,
                          com.Pharmacy.Carepulse.repository.SmsNotificationRepository smsNotificationRepository) {
        this.medicineRepository = medicineRepository;
        this.supplierRepository = supplierRepository;
        this.saleRepository = saleRepository;
        this.storageLocationRepository = storageLocationRepository;
        this.saleItemRepository = saleItemRepository;
        this.categoryRepository = categoryRepository;
        this.smsNotificationRepository = smsNotificationRepository;
    }

    public String processQuery(String query) {
        if (query == null || query.trim().isEmpty()) {
            return "Hello! I am your Carepulse Pharmacy Assistant. Ask me about medicine availability, low stock, expired items, suppliers, or today's revenue!";
        }

        String lowerQuery = query.toLowerCase().trim();

        // 0. AI PERSONALIZED RECOMMENDATIONS & SMS SUGGESTIONS (Refills & History)
        if (lowerQuery.contains("sms recommendation") || lowerQuery.contains("sms suggestion") || lowerQuery.contains("personalized") || lowerQuery.contains("refill suggestion")) {
            String phone = "";
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\\d{10}").matcher(lowerQuery);
            if (matcher.find()) {
                phone = matcher.group();
            }

            if (phone.isEmpty()) {
                return "Please provide a valid 10-digit customer mobile number (e.g. \"Show SMS recommendations for 9876543210\").";
            }

            final String finalPhone = phone;
            List<com.Pharmacy.Carepulse.model.Sale> customerSales = saleRepository.findAll().stream()
                    .filter(s -> s.getCustomerPhone() != null && s.getCustomerPhone().trim().equals(finalPhone))
                    .collect(Collectors.toList());

            if (customerSales.isEmpty()) {
                return "Could not find any purchase history for customer phone number " + phone + ". Make sure it is entered correctly.";
            }

            List<String> purchasedNames = customerSales.stream()
                    .flatMap(s -> s.getSaleItems().stream())
                    .map(item -> item.getMedicine().getName())
                    .distinct()
                    .collect(Collectors.toList());

            Optional<com.Pharmacy.Carepulse.model.SaleItem> chronicItem = customerSales.stream()
                    .flatMap(s -> s.getSaleItems().stream())
                    .filter(item -> item.getMedicine().getRequiresRegularUsage())
                    .findFirst();

            String suggestedRefillMed = chronicItem.isPresent() ? chronicItem.get().getMedicine().getName() : (!purchasedNames.isEmpty() ? purchasedNames.get(0) : "Vitamin C");

            String historyList = purchasedNames.stream().map(name -> "• " + name).collect(Collectors.joining("\n"));

            return String.format(
                "Customer history:\n" +
                "Previously purchased:\n%s\n\n" +
                "AI Suggestion:\n" +
                "Customer may need %s refill after 30 days.\n\n" +
                "Recommended SMS Alert:\n" +
                "Hello,\n" +
                "This is a personalized health reminder from Care Plus. We notice your supply of %s may need a refill soon. Please visit us to replenish your stock.",
                historyList, suggestedRefillMed, suggestedRefillMed
            );
        }

        // 1. INTELLIGENT MEDICINE LOCATOR & CATEGORY LOCATOR (Enhancement 1 & 6)
        if (lowerQuery.contains("where is") || lowerQuery.contains("location of") || lowerQuery.contains("which rack contains") || lowerQuery.contains("which rack contains")) {
            // First check if query matches a category name (e.g., "painkillers", "antibiotics")
            List<com.Pharmacy.Carepulse.model.Category> categories = categoryRepository.findAll();
            com.Pharmacy.Carepulse.model.Category matchedCat = null;
            for (com.Pharmacy.Carepulse.model.Category cat : categories) {
                if (lowerQuery.contains(cat.getName().toLowerCase()) || 
                    (cat.getName().toLowerCase().contains("analgesic") && lowerQuery.contains("painkiller"))) {
                    matchedCat = cat;
                    break;
                }
            }

            if (matchedCat != null) {
                List<Medicine> meds = medicineRepository.findByCategoryId(matchedCat.getId());
                if (meds.isEmpty()) {
                    return "No medicines are registered under category " + matchedCat.getName() + " yet.";
                }
                StringBuilder sb = new StringBuilder("Medicines in Category " + matchedCat.getName() + ":\n");
                for (Medicine m : meds) {
                    String loc = m.getStorageLocation() != null 
                        ? String.format("Rack: %s, Shelf: %s", m.getStorageLocation().getRack(), m.getStorageLocation().getShelf()) 
                        : "Unassigned";
                    sb.append(String.format("• %s (%s)\n", m.getName(), loc));
                }
                return sb.toString().trim();
            }

            // Otherwise check if it matches a medicine name
            List<Medicine> medicines = medicineRepository.findAll();
            Optional<Medicine> match = medicines.stream()
                    .filter(m -> lowerQuery.contains(m.getName().toLowerCase()) || m.getName().toLowerCase().contains(lowerQuery))
                    .findFirst();

            if (match.isPresent()) {
                Medicine m = match.get();
                if (m.getStorageLocation() != null) {
                    return String.format("Medicine:\n%s\n\nLocation:\nRack: %s\n\nShelf:\n%s\n\nAvailable Quantity:\n%d tablets",
                            m.getName(), m.getStorageLocation().getRack(), m.getStorageLocation().getShelf(), m.getQuantity());
                } else {
                    return String.format("Medicine %s does not have a physical rack/shelf storage location allocated yet.", m.getName());
                }
            }
            return "Could not find that medicine or category in active inventory.";
        }

        // 2. SMART INVENTORY ASSISTANT (Enhancement 2 & 6)
        if (lowerQuery.contains("restock") || lowerQuery.contains("need restocking") || lowerQuery.contains("low stock")) {
            List<Medicine> lowStock = medicineRepository.findAll().stream()
                    .filter(m -> m.getQuantity() <= m.getReorderLevel())
                    .collect(Collectors.toList());

            if (lowStock.isEmpty()) {
                return "All medicines in inventory are currently well-stocked.";
            }

            StringBuilder sb = new StringBuilder("Low Stock Alert:\n\n");
            for (Medicine m : lowStock) {
                sb.append(String.format("%s:\n%d tablets remaining\n\n", m.getName(), m.getQuantity()));
            }
            sb.append("Recommendation:\nRestock these medicines.");
            return sb.toString().trim();
        }

        if (lowerQuery.contains("out of stock")) {
            List<Medicine> outOfStock = medicineRepository.findAll().stream()
                    .filter(m -> m.getQuantity() == 0)
                    .collect(Collectors.toList());

            if (outOfStock.isEmpty()) {
                return "No medicines are currently out of stock.";
            }

            StringBuilder sb = new StringBuilder("Out of Stock Medicines:\n");
            for (Medicine m : outOfStock) {
                sb.append(String.format("• %s\n", m.getName()));
            }
            return sb.toString().trim();
        }

        if (lowerQuery.contains("how many tablets") || lowerQuery.contains("left") || lowerQuery.contains("stock of") || lowerQuery.contains("stock quantity")) {
            List<Medicine> medicines = medicineRepository.findAll();
            Optional<Medicine> match = medicines.stream()
                    .filter(m -> lowerQuery.contains(m.getName().toLowerCase()))
                    .findFirst();

            if (match.isPresent()) {
                return String.format("Current stock level of %s is %d tablets.", match.get().getName(), match.get().getQuantity());
            }
        }

        // 3. STORAGE INTELLIGENCE (Enhancement 3)
        if (lowerQuery.contains("stored in rack") || lowerQuery.contains("stored in")) {
            List<com.Pharmacy.Carepulse.model.StorageLocation> locations = storageLocationRepository.findAll();
            com.Pharmacy.Carepulse.model.StorageLocation matchedLoc = null;
            for (com.Pharmacy.Carepulse.model.StorageLocation sl : locations) {
                if (lowerQuery.contains(sl.getRack().toLowerCase())) {
                    matchedLoc = sl;
                    break;
                }
            }

            if (matchedLoc != null) {
                List<Medicine> meds = medicineRepository.findByStorageLocation(matchedLoc);
                if (meds.isEmpty()) {
                    return "No medicines are currently stored in Rack " + matchedLoc.getRack() + ".";
                }
                StringBuilder sb = new StringBuilder("Medicines stored in Rack " + matchedLoc.getRack() + ":\n");
                for (Medicine m : meds) {
                    sb.append(String.format("• %s (%d tablets)\n", m.getName(), m.getQuantity()));
                }
                return sb.toString().trim();
            }
        }

        if (lowerQuery.contains("space available in") || lowerQuery.contains("space in rack")) {
            List<com.Pharmacy.Carepulse.model.StorageLocation> locations = storageLocationRepository.findAll();
            com.Pharmacy.Carepulse.model.StorageLocation matchedLoc = null;
            for (com.Pharmacy.Carepulse.model.StorageLocation sl : locations) {
                if (lowerQuery.contains(sl.getRack().toLowerCase())) {
                    matchedLoc = sl;
                    break;
                }
            }

            if (matchedLoc != null) {
                return String.format("Rack %s has %d tablets available.", matchedLoc.getRack(), matchedLoc.getAvailable());
            }
        }

        if (lowerQuery.contains("store new stock") || lowerQuery.contains("where to store") || lowerQuery.contains("racks with space") || lowerQuery.contains("available space")) {
            List<com.Pharmacy.Carepulse.model.StorageLocation> locations = storageLocationRepository.findAll().stream()
                    .filter(loc -> loc.getAvailable() > 0)
                    .collect(Collectors.toList());

            if (locations.isEmpty()) {
                return "All registered storage racks are currently fully occupied.";
            }

            StringBuilder sb = new StringBuilder("Available space for new stock:\n");
            for (com.Pharmacy.Carepulse.model.StorageLocation loc : locations) {
                sb.append(String.format("• Rack %s (%d tablets available)\n", loc.getRack(), loc.getAvailable()));
            }
            return sb.toString().trim();
        }

        // 4. EXPIRY MONITORING ASSISTANT (Enhancement 4)
        if (lowerQuery.contains("expiring soon") || lowerQuery.contains("going to expire") || lowerQuery.contains("near expiry")) {
            LocalDate today = LocalDate.now();
            LocalDate limit = today.plusDays(60);
            List<Medicine> nearExpiry = medicineRepository.findAll().stream()
                    .filter(m -> m.getExpiryDate() != null && !m.getExpiryDate().isBefore(today) && m.getExpiryDate().isBefore(limit))
                    .collect(Collectors.toList());

            if (nearExpiry.isEmpty()) {
                return "There are no medicines expiring within the next 60 days.";
            }

            StringBuilder sb = new StringBuilder("Near Expiry Medicines:\n\n");
            for (Medicine m : nearExpiry) {
                sb.append(String.format("%s\nExpiry:\nWithin 60 days (on %s)\n\n", m.getName(), m.getExpiryDate().toString()));
            }
            sb.append("Suggestion:\nPrioritize sales or return to supplier.");
            return sb.toString().trim();
        }

        if (lowerQuery.contains("expire") || lowerQuery.contains("expired") || lowerQuery.contains("out of date")) {
            LocalDate today = LocalDate.now();
            List<Medicine> expired = medicineRepository.findAll().stream()
                    .filter(m -> m.getExpiryDate() != null && m.getExpiryDate().isBefore(today))
                    .collect(Collectors.toList());

            if (expired.isEmpty()) {
                return "🟢 Great! There are no expired medicine batches in your active inventory.";
            }

            StringBuilder sb = new StringBuilder("🚨 **Expired Medicine Warning:**\n");
            for (Medicine m : expired) {
                sb.append(String.format("• **%s** (Batch: %s) — Expired on: **%s** | Qty in stock: **%d**\n",
                        m.getName(), m.getBatchNumber(), m.getExpiryDate().toString(), m.getQuantity()));
            }
            return sb.toString();
        }

        // 5. SALES-BASED SUGGESTIONS (Enhancement 5)
        if (lowerQuery.contains("fast moving") || lowerQuery.contains("frequently sold") || lowerQuery.contains("popular")) {
            List<Object[]> popular = saleItemRepository.getFastMovingMedicines(org.springframework.data.domain.PageRequest.of(0, 5));
            if (popular.isEmpty()) {
                return "No sales records are registered yet to calculate popular medicines.";
            }

            StringBuilder sb = new StringBuilder("Frequently Sold Medicines:\n\n");
            int rank = 1;
            for (Object[] row : popular) {
                sb.append(String.format("%d. %s\n", rank++, row[0]));
            }
            sb.append("\nRecommendation:\nMaintain higher stock levels.");
            return sb.toString().trim();
        }

        // 6. REVENUE / SALES INTENT
        if (lowerQuery.contains("revenue") || lowerQuery.contains("sales") || lowerQuery.contains("income") || lowerQuery.contains("money")) {
            java.time.LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
            java.time.LocalDateTime endOfDay = LocalDate.now().atTime(23, 59, 59);
            Double todaySales = saleRepository.getSalesAmountBetween(startOfDay, endOfDay);
            if (todaySales == null) todaySales = 0.0;

            java.time.LocalDateTime startOfMonth = LocalDate.now().withDayOfMonth(1).atStartOfDay();
            Double monthlySales = saleRepository.getSalesAmountBetween(startOfMonth, endOfDay);
            if (monthlySales == null) monthlySales = 0.0;

            return String.format("📊 **Sales Analytics Summary:**\n" +
                                 "• **Today's Revenue:** ₹%,.2f\n" +
                                 "• **Monthly Accrued Revenue:** ₹%,.2f", todaySales, monthlySales);
        }

        // 7. SUPPLIER LOOKUP INTENT
        if (lowerQuery.contains("supplier") || lowerQuery.contains("supplies") || lowerQuery.contains("who distributes") || lowerQuery.contains("vendor")) {
            List<Medicine> medicines = medicineRepository.findAll();
            Optional<Medicine> match = medicines.stream()
                    .filter(m -> lowerQuery.contains(m.getName().toLowerCase()))
                    .findFirst();

            if (match.isPresent()) {
                Supplier s = match.get().getSupplier();
                return String.format("🚚 **Supplier for %s:**\n" +
                                     "• **Supplier Name:** %s\n" +
                                     "• **Contact Person:** %s\n" +
                                     "• **Phone:** %s\n" +
                                     "• **Email:** %s\n" +
                                     "• **Address:** %s", 
                                     match.get().getName(), s.getName(), s.getContactPerson(), s.getPhone(), s.getEmail(), s.getAddress());
            }

            List<Supplier> suppliers = supplierRepository.findAll();
            if (suppliers.isEmpty()) {
                return "No suppliers are registered in the system yet.";
            }

            StringBuilder sb = new StringBuilder("🚚 **Registered Pharmacy Suppliers:**\n");
            for (Supplier s : suppliers) {
                sb.append(String.format("• **%s** — Contact: %s (%s) | %s\n", s.getName(), s.getContactPerson(), s.getPhone(), s.getEmail()));
            }
            return sb.toString();
        }

        // 8. HELP INTENT (Fallback search by drug name)
        if (lowerQuery.contains("help") || lowerQuery.equals("hi") || lowerQuery.equals("hello")) {
            return "I can assist you with your pharmacy inventory. Try asking me:\n" +
                   "• \"Where is Crocin 650?\"\n" +
                   "• \"Which medicines need restocking?\"\n" +
                   "• \"Is there space available in Rack A-1?\"\n" +
                   "• \"Which medicines are stored in Rack A-1?\"\n" +
                   "• \"Show medicines expiring soon.\"\n" +
                   "• \"Which medicines are fast moving?\"\n" +
                   "• \"Do we have Paracetamol?\"";
        }

        List<Medicine> allMeds = medicineRepository.findAll();
        List<Medicine> matchedMeds = allMeds.stream()
                .filter(m -> lowerQuery.contains(m.getName().toLowerCase()) || m.getName().toLowerCase().contains(lowerQuery))
                .collect(Collectors.toList());

        if (!matchedMeds.isEmpty()) {
            StringBuilder sb = new StringBuilder("💊 **Medicine Availability Results:**\n");
            for (Medicine m : matchedMeds) {
                String status = m.isExpired() ? "🚨 EXPIRED" : (m.getQuantity() <= 0 ? "❌ OUT OF STOCK" : "✅ AVAILABLE");
                sb.append(String.format("• **%s** (Batch: %s)\n" +
                                       "  - **Status:** %s\n" +
                                       "  - **Available Quantity:** %d units\n" +
                                       "  - **Retail Price:** ₹%,.2f\n" +
                                       "  - **Expiry Date:** %s\n" +
                                       "  - **Rack Location:** %s\n",
                        m.getName(), m.getBatchNumber(), status, m.getQuantity(), m.getSellingPrice(), m.getExpiryDate().toString(), 
                        m.getStorageLocation() != null ? ("Rack " + m.getStorageLocation().getRack() + ", Shelf: " + m.getStorageLocation().getShelf()) : "Unassigned"));
            }
            return sb.toString();
        }

        // FALLBACK
        return "I'm not sure about that query. You can ask me:\n" +
               "1. \"Where is Crocin 650?\"\n" +
               "2. \"Which medicines need restocking?\"\n" +
               "3. \"Is there space available in Rack A-05?\"\n" +
               "4. \"Show medicines expiring soon.\"\n" +
               "5. \"Which medicines are fast moving?\"";
    }
}
