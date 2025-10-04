package com.erp.project_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "employee-service", path = "/api/notifications")
public interface NotificationClient {

    @PostMapping("/send")
    void sendNotification(@RequestBody SendNotificationRequest request);

    @PostMapping("/send-bulk")
    void sendBulkNotification(@RequestBody SendBulkNotificationRequest request);
}