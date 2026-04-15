package com.transcriber.auth;

import java.util.UUID;

public record AuthPrincipal(UUID userId, String email, String role) {
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
