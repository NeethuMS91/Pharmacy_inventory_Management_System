package com.Pharmacy.Carepulse.controller;

import com.Pharmacy.Carepulse.service.ChatbotService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/chatbot")
public class ChatbotController {

    private final ChatbotService chatbotService;

    public ChatbotController(ChatbotService chatbotService) {
        this.chatbotService = chatbotService;
    }

    @PostMapping("/ask")
    public ResponseEntity<Map<String, String>> askChatbot(@RequestBody Map<String, String> requestPayload) {
        String query = requestPayload.get("query");
        String reply = chatbotService.processQuery(query);
        
        Map<String, String> responsePayload = new HashMap<>();
        responsePayload.put("response", reply);
        
        return ResponseEntity.ok(responsePayload);
    }
}
