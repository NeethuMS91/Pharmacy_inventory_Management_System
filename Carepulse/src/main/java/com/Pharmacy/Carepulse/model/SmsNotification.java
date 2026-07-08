package com.Pharmacy.Carepulse.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "sms_notifications")
public class SmsNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String recipientName;
    private String phoneNumber;
    private String type; // e.g. "Invoice", "Refill Reminder", "Expiry Warning", "Loyalty Reward", "AI Recommendation"

    @Lob
    @Column(columnDefinition = "TEXT")
    private String messageContent;

    private LocalDateTime sentAt;

    public SmsNotification() {
        this.sentAt = LocalDateTime.now();
    }

    public SmsNotification(String recipientName, String phoneNumber, String type, String messageContent) {
        this.recipientName = recipientName;
        this.phoneNumber = phoneNumber;
        this.type = type;
        this.messageContent = messageContent;
        this.sentAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public void setRecipientName(String recipientName) {
        this.recipientName = recipientName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getMessageContent() {
        return messageContent;
    }

    public void setMessageContent(String messageContent) {
        this.messageContent = messageContent;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public void setSentAt(LocalDateTime sentAt) {
        this.sentAt = sentAt;
    }
}
