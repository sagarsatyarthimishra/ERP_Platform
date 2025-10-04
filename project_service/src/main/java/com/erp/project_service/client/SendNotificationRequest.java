package com.erp.project_service.client;

import lombok.Data;

@Data
public class SendNotificationRequest {
    private String senderEmployeeId;
    private String receiverEmployeeId;
    private String title;
    private String message;
    private String type;
}