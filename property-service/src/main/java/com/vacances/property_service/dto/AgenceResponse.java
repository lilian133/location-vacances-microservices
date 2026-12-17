package com.vacances.property_service.dto;

import com.vacances.property_service.model.Agence;

public record AgenceResponse(Long id, String nom, String ville, String telephone, String email) {

    public static AgenceResponse from(Agence a) {
        return new AgenceResponse(a.getId(), a.getNom(), a.getVille(), a.getTelephone(), a.getEmail());
    }
}
