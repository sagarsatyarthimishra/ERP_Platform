package com.erp.employee_service.repository;

import com.erp.employee_service.entity.notification.Notification;
import com.erp.employee_service.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByReceiverOrderByCreatedAtDesc(Employee receiver);

    void deleteBySenderEmployeeIdOrReceiverEmployeeId(String employeeId, String employeeId1);
}
