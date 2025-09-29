package com.erp.project_service.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Set;
import java.util.stream.Collectors;

public final class SecurityUtils {
    private SecurityUtils() {}

    public static String getCurrentUserId() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a == null ? null : (String) a.getPrincipal();
    }

    public static Set<String> getCurrentUserRoles() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null) return Set.of();
        return a.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
    }

    public static boolean isAdmin() {
        return getCurrentUserRoles().stream().anyMatch(r -> r.equals("ROLE_ADMIN"));
    }
}
