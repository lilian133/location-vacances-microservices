package com.vacances.notificationservice.dto;

import com.vacances.notificationservice.model.Notification;
import com.vacances.notificationservice.model.TypeNotification;

import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        Long destinataireId,
        TypeNotification type,
        String message,
        LocalDateTime dateEnvoi,
        boolean lue) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getDestinataireId(), n.getType(),
                n.getMessage(), n.getDateEnvoi(), n.isLue());
    }
}
