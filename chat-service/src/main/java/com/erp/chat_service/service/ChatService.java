package com.erp.chat_service.service;

import com.erp.chat_service.dto.ChatMessageResponse;
import com.erp.chat_service.dto.ChatRoomResponse;
import com.erp.chat_service.dto.SendMessageRequest;
import com.erp.chat_service.entity.*;
import com.erp.chat_service.repository.ChatMessageRepository;
import com.erp.chat_service.repository.ChatRoomRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional
public class ChatService {

    @Autowired
    private ChatMessageRepository messageRepository;

    @Autowired
    private ChatRoomRepository chatRoomRepository;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private WebSocketService webSocketService;

    @Autowired
    private EmployeeService employeeService;

    public ChatMessage sendMessage(SendMessageRequest request, String senderId) {
        try {
            // Validate request
            if (request.getReceiverId() == null) {
                throw new IllegalArgumentException("Receiver ID is required");
            }

            // Get or create chat room
            String chatRoomId = generateChatRoomId(senderId, request.getReceiverId());
            ChatRoom chatRoom = getOrCreateChatRoom(senderId, request.getReceiverId(), chatRoomId);

            // Handle file upload if present
            FileAttachment fileAttachment = null;
            MessageType messageType = request.getMessageType();

            if (request.getFile() != null && !request.getFile().isEmpty()) {
                fileAttachment = fileStorageService.uploadFile(request.getFile());
                messageType = getMessageTypeFromFile(request.getFile().getContentType());
            }

            // Create and save message
            ChatMessage message = new ChatMessage();
            message.setChatRoomId(chatRoomId);
            message.setSenderId(senderId);
            message.setReceiverId(request.getReceiverId());
            message.setContent(request.getContent());
            message.setMessageType(messageType);
            message.setFileAttachment(fileAttachment);
            message.setStatus(MessageStatus.SENT);

            ChatMessage savedMessage = messageRepository.save(message);
            log.info("Message sent from {} to {}", senderId, request.getReceiverId());

            // Send real-time notification
            webSocketService.sendMessageToUser(savedMessage, request.getReceiverId());

            return savedMessage;

        } catch (Exception e) {
            log.error("Error sending message from {} to {}", senderId, request.getReceiverId(), e);
            throw new RuntimeException("Failed to send message: " + e.getMessage());
        }
    }

    public void deleteMessageForUser(Long messageId, String employeeId) {
        try {
            ChatMessage message = messageRepository.findById(messageId)
                    .orElseThrow(() -> new IllegalArgumentException("Message not found"));

            // Check if user is either sender or receiver
            if (!message.getSenderId().equals(employeeId) && !message.getReceiverId().equals(employeeId)) {
                throw new IllegalArgumentException("You can only delete your own messages");
            }

            message.getDeletedForUsers().add(employeeId);
            messageRepository.save(message);
            log.info("Message {} deleted for user {}", messageId, employeeId);

        } catch (Exception e) {
            log.error("Error deleting message {} for user {}", messageId, employeeId, e);
            throw new RuntimeException("Failed to delete message: " + e.getMessage());
        }
    }
/*
    public List<ChatMessageResponse> getChatHistory(String currentUserId, String otherUserId) {
        try {
            String chatRoomId = generateChatRoomId(currentUserId, otherUserId);
            List<ChatMessage> messages = messageRepository.findByChatRoomIdAndNotDeletedForUser(chatRoomId, currentUserId);

            // Mark messages as delivered
            List<Long> undeliveredMessageIds = messages.stream()
                    .filter(msg -> msg.getReceiverId().equals(currentUserId) && msg.getStatus() == MessageStatus.SENT)
                    .map(ChatMessage::getId)
                    .collect(Collectors.toList());

            if (!undeliveredMessageIds.isEmpty()) {
                messageRepository.updateMessageStatus(undeliveredMessageIds, MessageStatus.DELIVERED);
            }

            return messages.stream()
                    .map(msg -> convertToResponse(msg, currentUserId))
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Error fetching chat history between {} and {}", currentUserId, otherUserId, e);
            throw new RuntimeException("Failed to fetch chat history: " + e.getMessage());
        }
    }
    */

    public List<ChatRoomResponse> getChatRooms(String employeeId) {
        try {
            List<ChatRoom> chatRooms = chatRoomRepository.findAllByEmployeeId(employeeId);

            return chatRooms.stream()
                    .map(chatRoom -> convertToChatRoomResponse(chatRoom, employeeId))
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Error fetching chat rooms for user {}", employeeId, e);
            throw new RuntimeException("Failed to fetch chat rooms: " + e.getMessage());
        }
    }


    public List<ChatMessageResponse> getChatHistory(String currentUserId, String otherUserId) {
        try {
            // Add null checks
            if (currentUserId == null) {
                throw new IllegalArgumentException("Current user ID cannot be null");
            }
            if (otherUserId == null) {
                throw new IllegalArgumentException("Other user ID cannot be null");
            }

            String chatRoomId = generateChatRoomId(currentUserId, otherUserId);
            List<ChatMessage> messages = messageRepository.findByChatRoomIdAndNotDeletedForUser(chatRoomId, currentUserId);

            // Mark messages as delivered
            List<Long> undeliveredMessageIds = messages.stream()
                    .filter(msg -> msg.getReceiverId().equals(currentUserId) && msg.getStatus() == MessageStatus.SENT)
                    .map(ChatMessage::getId)
                    .collect(Collectors.toList());

            if (!undeliveredMessageIds.isEmpty()) {
                messageRepository.updateMessageStatus(undeliveredMessageIds, MessageStatus.DELIVERED);
            }

            return messages.stream()
                    .map(msg -> convertToResponse(msg, currentUserId))
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Error fetching chat history between {} and {}", currentUserId, otherUserId, e);
            throw new RuntimeException("Failed to fetch chat history: " + e.getMessage());
        }
    }


    public void markMessagesAsRead(String currentUserId, String otherUserId) {
        try {
            String chatRoomId = generateChatRoomId(currentUserId, otherUserId);
            List<ChatMessage> messages = messageRepository.findByChatRoomId(chatRoomId);

            List<ChatMessage> unreadMessages = messages.stream()
                    .filter(msg -> msg.getReceiverId().equals(currentUserId) &&
                            msg.getStatus() == MessageStatus.SENT)
                    .collect(Collectors.toList());

            if (!unreadMessages.isEmpty()) {
                List<Long> messageIds = unreadMessages.stream()
                        .map(ChatMessage::getId)
                        .collect(Collectors.toList());

                messageRepository.updateMessageStatus(messageIds, MessageStatus.READ);

                // Notify sender about read status
                unreadMessages.forEach(msg -> {
                    webSocketService.sendMessageStatusUpdate(msg.getId(), msg.getSenderId(), MessageStatus.READ);
                });

                log.info("Marked {} messages as read for user {}", unreadMessages.size(), currentUserId);
            }

        } catch (Exception e) {
            log.error("Error marking messages as read for user {}", currentUserId, e);
            throw new RuntimeException("Failed to mark messages as read: " + e.getMessage());
        }
    }

    // Helper methods
    private String generateChatRoomId(String emp1, String emp2) {
        // String comparison for sorting
        int comparison = emp1.compareTo(emp2);
        if (comparison < 0) {
            return emp1 + "_" + emp2;
        } else {
            return emp2 + "_" + emp1;
        }
    }

    private ChatRoom getOrCreateChatRoom(String participant1Id, String participant2Id, String chatRoomId) {
        return chatRoomRepository.findChatRoomBetweenEmployees(participant1Id, participant2Id)
                .orElseGet(() -> {
                    ChatRoom newChatRoom = new ChatRoom();
                    newChatRoom.setId(chatRoomId);

                    // Sort participants for consistent storage
                    int comparison = participant1Id.compareTo(participant2Id);
                    if (comparison < 0) {
                        newChatRoom.setParticipant1Id(participant1Id);
                        newChatRoom.setParticipant2Id(participant2Id);
                    } else {
                        newChatRoom.setParticipant1Id(participant2Id);
                        newChatRoom.setParticipant2Id(participant1Id);
                    }

                    return chatRoomRepository.save(newChatRoom);
                });
    }

    private MessageType getMessageTypeFromFile(String contentType) {
        if (contentType == null) return MessageType.FILE;

        if (contentType.startsWith("image/")) {
            return MessageType.IMAGE;
        } else {
            return MessageType.FILE;
        }
    }

    private ChatMessageResponse convertToResponse(ChatMessage message, String currentUserId) {
        ChatMessageResponse response = new ChatMessageResponse();
        response.setId(message.getId());
        response.setChatRoomId(message.getChatRoomId());
        response.setSenderId(message.getSenderId());
        response.setReceiverId(message.getReceiverId());
        response.setContent(message.getContent());
        response.setMessageType(message.getMessageType());
        response.setStatus(message.getStatus());
        response.setCreatedAt(message.getCreatedAt());
        response.setDeletedForCurrentUser(message.getDeletedForUsers().contains(currentUserId));

        // Add employee details
        response.setSenderDetails(employeeService.getEmployeeMeta(message.getSenderId()));
        response.setReceiverDetails(employeeService.getEmployeeMeta(message.getReceiverId()));

        return response;
    }

    private ChatRoomResponse convertToChatRoomResponse(ChatRoom chatRoom, String currentUserId) {
        ChatRoomResponse response = new ChatRoomResponse();
        response.setId(chatRoom.getId());
        response.setParticipant1Id(chatRoom.getParticipant1Id());
        response.setParticipant2Id(chatRoom.getParticipant2Id());
        response.setUpdatedAt(chatRoom.getUpdatedAt());

        // Set participant details
        response.setParticipant1Details(employeeService.getEmployeeMeta(chatRoom.getParticipant1Id()));
        response.setParticipant2Details(employeeService.getEmployeeMeta(chatRoom.getParticipant2Id()));

        // Get last message
        Optional<ChatMessage> lastMessage = messageRepository.findLastMessageByChatRoomId(chatRoom.getId());
        lastMessage.ifPresent(message ->
                response.setLastMessage(convertToResponse(message, currentUserId)));

        // Get unread count
        Long unreadCount = messageRepository.countUnreadMessagesInChatRoom(chatRoom.getId(), currentUserId);
        response.setUnreadCount(unreadCount);

        return response;
    }

    public ChatMessageResponse sendMessageAndGetResponse(SendMessageRequest request, String senderId) {
        ChatMessage message = sendMessage(request, senderId);
        return convertToResponse(message, senderId);
    }
}