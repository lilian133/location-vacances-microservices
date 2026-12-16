package com.vacances.property_service.dto;

import com.vacances.property_service.model.Equipement;

public record EquipementResponse(Long id, String nom) {

    public static EquipementResponse from(Equipement e) {
        return new EquipementResponse(e.getId(), e.getNom());
    }
}
