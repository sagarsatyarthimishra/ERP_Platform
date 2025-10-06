package com.erp.chat_service.controller;

import com.erp.chat_service.dto.ChatMessageResponse;
import com.erp.chat_service.dto.ChatRoomResponse;
import com.erp.chat_service.dto.SendMessageRequest;
import com.erp.chat_service.service.ChatService;
import com.erp.chat_service.util.JwtUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/send")
    public ResponseEntity<ChatMessageResponse> sendMessage(
            @RequestHeader("Authorization") String authorizationHeader,
            @Valid @ModelAttribute SendMessageRequest request) {

        String senderId = extractEmployeeIdFromHeader(authorizationHeader);
        if (senderId == null) {
            return ResponseEntity.status(401).build();
        }

        log.info("Sending message from {} to {}", senderId, request.getReceiverId());
        ChatMessageResponse response = chatService.sendMessageAndGetResponse(request, senderId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/message/{messageId}")
    public ResponseEntity<Void> deleteMessage(
            @RequestHeader("Authorization") String authorizationHeader,
            @PathVariable Long messageId) {

        String employeeId = extractEmployeeIdFromHeader(authorizationHeader);
        if (employeeId == null) {
            return ResponseEntity.status(401).build();
        }

        log.info("Deleting message {} for user {}", messageId, employeeId);
        chatService.deleteMessageForUser(messageId, employeeId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/history/{otherEmployeeId}")
    public ResponseEntity<List<ChatMessageResponse>> getChatHistory(
            @RequestHeader("Authorization") String authorizationHeader,
            @PathVariable String otherEmployeeId) {

        String currentEmployeeId = extractEmployeeIdFromHeader(authorizationHeader);
        if (currentEmployeeId == null) {
            return ResponseEntity.status(401).build();
        }

        log.info("Fetching chat history between {} and {}", currentEmployeeId, otherEmployeeId);
        List<ChatMessageResponse> history = chatService.getChatHistory(currentEmployeeId, otherEmployeeId);
        return ResponseEntity.ok(history);
    }

    @GetMapping("/rooms")
    public ResponseEntity<List<ChatRoomResponse>> getChatRooms(
            @RequestHeader("Authorization") String authorizationHeader) {

        String employeeId = extractEmployeeIdFromHeader(authorizationHeader);
        if (employeeId == null) {
            return ResponseEntity.status(401).build();
        }

        log.info("Fetching chat rooms for user {}", employeeId);
        List<ChatRoomResponse> chatRooms = chatService.getChatRooms(employeeId);
        return ResponseEntity.ok(chatRooms);
    }

    @PostMapping("/mark-read/{otherEmployeeId}")
    public ResponseEntity<Void> markMessagesAsRead(
            @RequestHeader("Authorization") String authorizationHeader,
            @PathVariable String otherEmployeeId) {

        String currentEmployeeId = extractEmployeeIdFromHeader(authorizationHeader);
        if (currentEmployeeId == null) {
            return ResponseEntity.status(401).build();
        }

        log.info("Marking messages as read for user {} from {}", currentEmployeeId, otherEmployeeId);
        chatService.markMessagesAsRead(currentEmployeeId, otherEmployeeId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Chat Service is running");
    }

    private String extractEmployeeIdFromHeader(String authorizationHeader) {
        try {
            if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
                log.error("Invalid Authorization header: {}", authorizationHeader);
                return null;
            }

            String token = jwtUtil.extractTokenFromHeader(authorizationHeader);
            String employeeId = jwtUtil.extractEmployeeId(token);

            if (employeeId == null || employeeId.trim().isEmpty()) {
                log.error("Failed to extract employeeId from token");
                return null;
            }

            log.debug("Extracted employeeId: {}", employeeId);
            return employeeId;

        } catch (Exception e) {
            log.error("Error extracting employeeId from header: {}", e.getMessage());
            return null;
        }
    }
}