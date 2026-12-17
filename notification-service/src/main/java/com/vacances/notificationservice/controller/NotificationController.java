package com.vacances.notificationservice.controller;

import com.vacances.notificationservice.dto.CompteurResponse;
import com.vacances.notificationservice.dto.NotificationRequest;
import com.vacances.notificationservice.dto.NotificationResponse;
import com.vacances.notificationservice.security.Acteur;
import com.vacances.notificationservice.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService service;

    // Appelé par booking-service (réservé à l'ADMIN via la gateway)
    @PostMapping
    public ResponseEntity<NotificationResponse> creer(@Valid @RequestBody NotificationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(req));
    }

    @GetMapping
    public List<NotificationResponse> lister(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.lister(Acteur.de(userId, role));
    }

    @GetMapping("/non-lues/count")
    public CompteurResponse compterNonLues(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.compterNonLues(Acteur.de(userId, role));
    }

    @PatchMapping("/lues")
    public CompteurResponse toutMarquerLu(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.toutMarquerLu(Acteur.de(userId, role));
    }

    @PatchMapping("/{id}/lue")
    public NotificationResponse marquerLue(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.marquerLue(id, Acteur.de(userId, role));
    }
}
