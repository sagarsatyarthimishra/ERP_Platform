package com.erp.auth_service.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class LoginResponse {
    private String accessToken;
    private String refreshToken;
    private String role;
    private String employeeId;

    public LoginResponse(String accessToken,String refreshToken ,String role, String employeeId) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.role = role;
        this.employeeId = employeeId;
    }
}