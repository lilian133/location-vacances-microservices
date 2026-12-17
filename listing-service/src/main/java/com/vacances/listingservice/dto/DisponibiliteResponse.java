package com.vacances.listingservice.dto;

import java.math.BigDecimal;

public record DisponibiliteResponse(
        Long annonceId,
        boolean disponible,
        String raison,
        int nbNuits,
        BigDecimal prixTotal,
        int capacite) {
}
