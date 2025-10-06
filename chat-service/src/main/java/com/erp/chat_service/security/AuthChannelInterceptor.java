package com.erp.chat_service.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.List;

@Component
public class AuthChannelInterceptor implements ChannelInterceptor {

    @Autowired
    private WebSocketSecurityConfig securityConfig;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            List<String> authHeaders = accessor.getNativeHeader("Authorization");

            if (authHeaders != null && !authHeaders.isEmpty()) {
                String token = authHeaders.get(0);
                if (token != null && token.startsWith("Bearer ")) {
                    token = token.substring(7);
                    if (securityConfig.validateToken(token)) {
                        String employeeId = securityConfig.getEmployeeIdFromToken(token); // Changed from Long to String
                        Principal principal = securityConfig.createPrincipal(employeeId);
                        accessor.setUser(principal);
                    } else {
                        throw new RuntimeException("Invalid WebSocket token");
                    }
                }
            } else {
                throw new RuntimeException("Authorization header missing for WebSocket connection");
            }
        }
        return message;
    }
}