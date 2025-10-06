package com.erp.chat_service.client;

import com.erp.chat_service.dto.EmployeeDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// use employee.service.url from application.yml
//@FeignClient(name = "employee-service", url = "${employee.service.url}")
@FeignClient(
        name = "employee-service",
        path = "/employee"
)
public interface EmployeeClient {

    @GetMapping("/meta/{employeeId}")
    EmployeeDTO getMeta(@PathVariable("employeeId") String employeeId);
    // DTO must match exactly the fields you asked for
}
