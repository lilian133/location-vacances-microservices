package com.vacances.bookingservice.controller;

import com.vacances.bookingservice.dto.PaiementDemande;
import com.vacances.bookingservice.dto.ReservationRequest;
import com.vacances.bookingservice.dto.ReservationResponse;
import com.vacances.bookingservice.model.StatutReservation;
import com.vacances.bookingservice.security.Acteur;
import com.vacances.bookingservice.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService service;

    // 201 si la réservation est confirmée, 402 si le paiement a échoué (réservation en attente)
    @PostMapping
    public ResponseEntity<ReservationResponse> reserver(
            @Valid @RequestBody ReservationRequest req,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        ReservationResponse r = service.reserver(req, Acteur.de(userId, role));
        HttpStatus statut = r.statut() == StatutReservation.CONFIRMEE ? HttpStatus.CREATED : HttpStatus.PAYMENT_REQUIRED;
        return ResponseEntity.status(statut).body(r);
    }

    @GetMapping
    public List<ReservationResponse> lister(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.lister(Acteur.de(userId, role));
    }

    @GetMapping("/{id}")
    public ReservationResponse trouver(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.trouver(id, Acteur.de(userId, role));
    }

    @PostMapping("/{id}/payer")
    public ResponseEntity<ReservationResponse> payer(
            @PathVariable Long id,
            @Valid @RequestBody PaiementDemande demande,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        ReservationResponse r = service.payer(id, demande, Acteur.de(userId, role));
        HttpStatus statut = r.statut() == StatutReservation.CONFIRMEE ? HttpStatus.OK : HttpStatus.PAYMENT_REQUIRED;
        return ResponseEntity.status(statut).body(r);
    }

    @PostMapping("/{id}/annuler")
    public ReservationResponse annuler(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.annuler(id, Acteur.de(userId, role));
    }
}
