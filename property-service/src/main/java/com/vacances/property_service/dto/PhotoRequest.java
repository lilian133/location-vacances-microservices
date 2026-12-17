package com.vacances.property_service.dto;

import jakarta.validation.constraints.NotBlank;

public record PhotoRequest(@NotBlank String url) {
}
