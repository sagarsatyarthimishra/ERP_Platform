package com.erp.chat_service.repository;

import com.erp.chat_service.entity.ChatMessage;
import com.erp.chat_service.entity.MessageStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByChatRoomIdOrderByCreatedAtAsc(String chatRoomId);

    List<ChatMessage> findByChatRoomId(String chatRoomId);

    @Query("SELECT cm FROM ChatMessage cm WHERE cm.chatRoomId = :chatRoomId AND :userId NOT MEMBER OF cm.deletedForUsers ORDER BY cm.createdAt ASC")
    List<ChatMessage> findByChatRoomIdAndNotDeletedForUser(@Param("chatRoomId") String chatRoomId, @Param("userId") String userId);

    @Query("SELECT cm FROM ChatMessage cm WHERE cm.chatRoomId = :chatRoomId ORDER BY cm.createdAt DESC LIMIT 1")
    Optional<ChatMessage> findLastMessageByChatRoomId(@Param("chatRoomId") String chatRoomId);

    List<ChatMessage> findByReceiverIdAndStatus(String receiverId, MessageStatus status);

    @Modifying
    @Query("UPDATE ChatMessage cm SET cm.status = :status WHERE cm.id IN :messageIds")
    void updateMessageStatus(@Param("messageIds") List<Long> messageIds, @Param("status") MessageStatus status);

    @Query("SELECT COUNT(cm) FROM ChatMessage cm WHERE cm.receiverId = :receiverId AND cm.status = 'SENT' AND :receiverId NOT MEMBER OF cm.deletedForUsers")
    Long countUnreadMessages(@Param("receiverId") String receiverId);

    @Query("SELECT COUNT(cm) FROM ChatMessage cm WHERE cm.chatRoomId = :chatRoomId AND cm.receiverId = :receiverId AND cm.status = 'SENT' AND :receiverId NOT MEMBER OF cm.deletedForUsers")
    Long countUnreadMessagesInChatRoom(@Param("chatRoomId") String chatRoomId, @Param("receiverId") String receiverId);

    @Query("SELECT cm FROM ChatMessage cm WHERE cm.createdAt < :beforeDate")
    List<ChatMessage> findMessagesOlderThan(@Param("beforeDate") LocalDateTime beforeDate);
}