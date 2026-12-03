package com.gpdf.catalog.controller;

import org.springframework.security.core.Authentication;

final class Roles {

    private Roles() {}

    static boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
