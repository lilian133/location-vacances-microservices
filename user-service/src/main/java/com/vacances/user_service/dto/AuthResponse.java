package com.vacances.user_service.dto;

public record AuthResponse(
        String token,
        String type,
        long expiresInMs,
        UtilisateurResponse utilisateur) {
}