package com.Pharmacy.Carepulse.repository;

import com.Pharmacy.Carepulse.model.SmsNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SmsNotificationRepository extends JpaRepository<SmsNotification, Long> {
    List<SmsNotification> findAllByOrderBySentAtDesc();
    List<SmsNotification> findByPhoneNumberOrderBySentAtDesc(String phoneNumber);
}
