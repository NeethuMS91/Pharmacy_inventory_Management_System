package com.Pharmacy.Carepulse.service;

import com.Pharmacy.Carepulse.model.Sale;
import com.Pharmacy.Carepulse.model.SmsNotification;
import java.util.List;

public interface SmsService {
    void sendInvoiceSms(Sale sale);
    List<SmsNotification> getAllNotifications();
}
