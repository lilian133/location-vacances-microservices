package com.vacances.notificationservice.dto;

import com.vacances.notificationservice.model.TypeNotification;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NotificationRequest(
        @NotNull Long destinataireId,
        @NotNull TypeNotification type,
        @NotBlank @Size(max = 1000) String message) {
}
