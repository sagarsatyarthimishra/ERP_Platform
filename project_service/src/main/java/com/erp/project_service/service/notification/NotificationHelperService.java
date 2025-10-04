package com.erp.project_service.service.notification;

import com.erp.project_service.client.NotificationClient;
import com.erp.project_service.client.SendBulkNotificationRequest;
import com.erp.project_service.client.SendNotificationRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationHelperService {

    private final NotificationClient notificationClient;

    @Async
    public void sendNotification(String senderEmployeeId, String receiverEmployeeId,
                                 String title, String message, String type) {
        try {
            SendNotificationRequest request = new SendNotificationRequest();
            request.setSenderEmployeeId(senderEmployeeId);
            request.setReceiverEmployeeId(receiverEmployeeId);
            request.setTitle(title);
            request.setMessage(message);
            request.setType(type);

            notificationClient.sendNotification(request);
            log.info("Notification sent to {}: {}", receiverEmployeeId, title);
        } catch (Exception e) {
            log.error("Failed to send notification to {}: {}", receiverEmployeeId, e.getMessage());
            // Don't throw exception - notification failure shouldn't break main operation
        }
    }

    @Async
    public void sendBulkNotification(String senderEmployeeId, List<String> receiverEmployeeIds,
                                     String title, String message, String type) {
        try {
            SendBulkNotificationRequest request = new SendBulkNotificationRequest();
            request.setSenderEmployeeId(senderEmployeeId);
            request.setReceiverEmployeeIds(receiverEmployeeIds);
            request.setTitle(title);
            request.setMessage(message);
            request.setType(type);

            notificationClient.sendBulkNotification(request);
            log.info("Bulk notification sent to {} employees: {}", receiverEmployeeIds.size(), title);
        } catch (Exception e) {
            log.error("Failed to send bulk notification: {}", e.getMessage());
            // Don't throw exception - notification failure shouldn't break main operation
        }
    }

    // Common notification templates
    public void notifyTaskCreated(String actor, List<String> assignedEmployees, String taskTitle, Long taskId) {
        String title = "New Task Assigned";
        String message = String.format("You have been assigned a new task: %s (ID: %d)", taskTitle, taskId);
        sendBulkNotification(actor, assignedEmployees, title, message, "TASK_ASSIGNED");
    }

    public void notifyTaskUpdated(String actor, List<String> assignedEmployees, String taskTitle, Long taskId) {
        String title = "Task Updated";
        String message = String.format("Task '%s' has been updated (ID: %d)", taskTitle, taskId);
        sendBulkNotification(actor, assignedEmployees, title, message, "TASK_UPDATED");
    }

    public void notifyTaskStatusChanged(String actor, List<String> assignedEmployees, String taskTitle, String newStatus) {
        String title = "Task Status Changed";
        String message = String.format("Task '%s' status changed to: %s", taskTitle, newStatus);
        sendBulkNotification(actor, assignedEmployees, title, message, "TASK_STATUS_CHANGE");
    }

    public void notifyProjectAssigned(String actor, List<String> assignedEmployees, String projectName, Long projectId) {
        String title = "Project Assignment";
        String message = String.format("You have been assigned to project: %s (ID: %d)", projectName, projectId);
        sendBulkNotification(actor, assignedEmployees, title, message, "PROJECT_ASSIGNED");
    }

    public void notifyTimeLogCreated(String actor, String employeeId, String projectName) {
        String title = "Time Log Created";
        String message = String.format("Time log created for project: %s", projectName);
        sendNotification(actor, employeeId, title, message, "TIMELOG_CREATED");
    }

    public void notifyRecurringTaskCreated(String actor, List<String> assignedEmployees, String taskTitle) {
        String title = "Recurring Task Assigned";
        String message = String.format("You have been assigned to recurring task: %s", taskTitle);
        sendBulkNotification(actor, assignedEmployees, title, message, "RECURRING_TASK_ASSIGNED");
    }

    // NotificationHelperService.java mein add karein
    public void notifyWeeklyTimesheet(String actor, String employeeId, String weekRange, Integer totalHours, String action) {
        String title = "";
        String message = "";

        if ("CREATED".equals(action)) {
            title = "📅 Weekly Timesheet Submitted";
            message = String.format(
                    "Your weekly timesheet for %s has been successfully submitted. " +
                            "Total hours logged: %d hours. The timesheet is now pending review.",
                    weekRange, totalHours
            );
        } else if ("UPDATED".equals(action)) {
            title = "📝 Weekly Timesheet Updated";
            message = String.format(
                    "Your weekly timesheet for %s has been updated. " +
                            "Total hours logged: %d hours. Changes have been saved successfully.",
                    weekRange, totalHours
            );
        }

        sendNotification(actor, employeeId, title, message, "WEEKLY_TIMESHEET");
    }
}