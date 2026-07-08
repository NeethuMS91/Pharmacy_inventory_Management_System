package com.Pharmacy.Carepulse.service.impl;

import com.Pharmacy.Carepulse.model.Sale;
import com.Pharmacy.Carepulse.model.SaleItem;
import com.Pharmacy.Carepulse.model.SmsNotification;
import com.Pharmacy.Carepulse.repository.SmsNotificationRepository;
import com.Pharmacy.Carepulse.service.SmsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SmsServiceImpl implements SmsService {

    @Autowired
    private SmsNotificationRepository smsNotificationRepository;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    @Override
    public void sendInvoiceSms(Sale sale) {
        String phone = sale.getCustomerPhone();
        if (phone == null || phone.trim().isEmpty()) {
            return; // No customer phone collected
        }

        String customerName = sale.getCustomerName();
        if (customerName == null || customerName.trim().isEmpty()) {
            customerName = "Customer";
        }

        String formattedDate = sale.getSaleDate().format(DATE_FORMATTER);

        // Build invoice item list text
        StringBuilder itemsDesc = new StringBuilder();
        for (SaleItem item : sale.getSaleItems()) {
            itemsDesc.append(item.getMedicine().getName())
                     .append(" x ")
                     .append(item.getQuantity())
                     .append("\n");
        }

        // 1. Send Main Purchase Receipt SMS
        String invoiceMsg = String.format(
            "Hello %s,\n\n" +
            "Thank you for shopping with Care Plus Pharmacy.\n\n" +
            "Your order has been successfully completed.\n\n" +
            "Medicines:\n%s" +
            "Amount: ₹%,.2f\n\n" +
            "Purchase Date: %s\n\n" +
            "Thank you for choosing Care Plus.",
            customerName, itemsDesc.toString(), sale.getGrandTotal(), formattedDate
        );

        smsNotificationRepository.save(new SmsNotification(customerName, phone, "Invoice", invoiceMsg));

        // 2. Process regular usage refill reminders
        for (SaleItem item : sale.getSaleItems()) {
            if (item.getMedicine().getRequiresRegularUsage()) {
                String refillMsg = String.format(
                    "Hello %s,\n\n" +
                    "This is a reminder from Care Plus.\n\n" +
                    "Your medicine refill may be due soon.\n\n" +
                    "Medicine:\n%s\n\n" +
                    "Last Purchase:\n%s\n\n" +
                    "Please visit Care Plus Pharmacy.",
                    customerName, item.getMedicine().getName(), formattedDate
                );
                smsNotificationRepository.save(new SmsNotification(customerName, phone, "Refill Reminder", refillMsg));
            }
        }

        // 3. Process near expiry reminders (e.g. expiring within 180 days of purchase)
        for (SaleItem item : sale.getSaleItems()) {
            if (item.getMedicine().getExpiryDate() != null) {
                java.time.LocalDate expiry = item.getMedicine().getExpiryDate();
                java.time.LocalDate today = java.time.LocalDate.now();
                if (expiry.isBefore(today.plusDays(180))) {
                    String expiryMsg = String.format(
                        "Dear Customer,\n\n" +
                        "The medicine purchased from Care Plus will expire soon.\n\n" +
                        "Medicine:\n%s\n\n" +
                        "Expiry Date:\n%s\n\n" +
                        "Please check before use.",
                        item.getMedicine().getName(), expiry.format(DATE_FORMATTER)
                    );
                    smsNotificationRepository.save(new SmsNotification(customerName, phone, "Expiry Warning", expiryMsg));
                }
            }
        }

        // 4. Loyalty points notification
        int points = (int) (sale.getGrandTotal() / 10);
        if (points > 0) {
            String loyaltyMsg = String.format(
                "Thank you for purchasing from Care Plus.\n\n" +
                "You earned:\n%d reward points\n\n" +
                "Next purchase:\n10%s discount available.",
                points, "%"
            );
            smsNotificationRepository.save(new SmsNotification(customerName, phone, "Loyalty Reward", loyaltyMsg));
        }
    }

    @Override
    public List<SmsNotification> getAllNotifications() {
        return smsNotificationRepository.findAllByOrderBySentAtDesc();
    }
}
