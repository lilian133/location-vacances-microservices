package com.vacances.reviewservice.security;

/**
 * Identité de l'appelant, transmise par l'API Gateway dans les en-têtes X-User-Id et X-User-Role.
 */
public record Acteur(Long userId, String role) {

    public static Acteur de(String userId, String role) {
        Long id = null;
        if (userId != null && !userId.isBlank()) {
            try {
                id = Long.valueOf(userId);
            } catch (NumberFormatException ignored) {
                // identifiant invalide : traité comme absent
            }
        }
        return new Acteur(id, role);
    }

    public boolean estClient() {
        return "CLIENT".equals(role) && userId != null;
    }
}
