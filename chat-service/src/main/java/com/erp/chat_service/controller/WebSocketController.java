package com.erp.chat_service.controller;

import com.erp.chat_service.entity.ChatMessage;
import com.erp.chat_service.repository.ChatMessageRepository;
import com.erp.chat_service.service.WebSocketService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.Optional;

@Slf4j
@Controller
public class WebSocketController {

    @Autowired
    private WebSocketService webSocketService;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @MessageMapping("/chat.typing")
    @SendToUser("/queue/typing")
    public WebSocketService.TypingIndicator handleTyping(
            @Payload WebSocketService.TypingIndicator typingIndicator,
            Principal principal) {

        String currentUserId = principal.getName(); // Changed from Long to String
        log.debug("User {} typing: {}", currentUserId, typingIndicator.isTyping());

        // Set the sender ID from principal to ensure security
        typingIndicator.setSenderId(currentUserId);

        return typingIndicator;
    }

    @MessageMapping("/chat.online")
    public void handleOnlineStatus(
            @Payload WebSocketService.OnlineStatusUpdate statusUpdate,
            Principal principal) {

        String currentUserId = principal.getName();
        log.debug("User {} online status: {}", currentUserId, statusUpdate.isOnline());

        // Set the employee ID from principal to ensure security
        statusUpdate.setEmployeeId(currentUserId);

        // Broadcast online status to all users
        webSocketService.sendOnlineStatus(currentUserId, statusUpdate.isOnline());
    }

    @MessageMapping("/chat.read-receipt")
    public void handleReadReceipt(
            @Payload WebSocketService.MessageStatusUpdate statusUpdate,
            Principal principal) {

        String currentUserId = principal.getName();
        log.debug("User {} marked message {} as {}", currentUserId, statusUpdate.getMessageId(), statusUpdate.getStatus());

        // Notify the sender about read receipt
        webSocketService.sendMessageStatusUpdate(
                statusUpdate.getMessageId(),
                getSenderIdFromMessage(statusUpdate.getMessageId()),
                statusUpdate.getStatus()
        );
    }

    @MessageMapping("/chat.message.delivered")
    public void handleMessageDelivered(
            @Payload WebSocketService.MessageStatusUpdate statusUpdate,
            Principal principal) {

        String currentUserId = principal.getName();
        log.debug("User {} confirmed message {} delivered", currentUserId, statusUpdate.getMessageId());

        // Notify the sender about delivery receipt
        webSocketService.sendMessageStatusUpdate(
                statusUpdate.getMessageId(),
                getSenderIdFromMessage(statusUpdate.getMessageId()),
                statusUpdate.getStatus()
        );
    }

    // Helper method - implemented with database access
    private String getSenderIdFromMessage(Long messageId) {
        try {
            Optional<ChatMessage> messageOpt = chatMessageRepository.findById(messageId);
            if (messageOpt.isPresent()) {
                ChatMessage message = messageOpt.get();
                return message.getSenderId(); // Returns String senderId
            } else {
                log.warn("Message not found with ID: {}", messageId);
                return "unknown"; // Return default value if message not found
            }
        } catch (Exception e) {
            log.error("Error fetching sender ID for message {}: {}", messageId, e.getMessage());
            return "unknown"; // Return default value in case of error
        }
    }
}