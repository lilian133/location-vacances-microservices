package com.vacances.property_service.dto;

import jakarta.validation.constraints.NotBlank;

public record EquipementRequest(@NotBlank String nom) {
}
