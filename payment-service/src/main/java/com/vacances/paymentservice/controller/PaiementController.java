package com.vacances.paymentservice.controller;

import com.vacances.paymentservice.dto.PaiementRequest;
import com.vacances.paymentservice.dto.PaiementResponse;
import com.vacances.paymentservice.security.Acteur;
import com.vacances.paymentservice.service.PaiementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/paiements")
@RequiredArgsConstructor
public class PaiementController {

    private final PaiementService service;

    // Appelé par booking-service (réservé à l'ADMIN via la gateway)
    @PostMapping
    public ResponseEntity<PaiementResponse> payer(@Valid @RequestBody PaiementRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.payer(req));
    }

    // Appelé par booking-service lors d'une annulation éligible au remboursement
    @PostMapping("/reservation/{reservationId}/rembourser")
    public PaiementResponse rembourser(@PathVariable Long reservationId) {
        return service.rembourser(reservationId);
    }

    @GetMapping
    public List<PaiementResponse> lister(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.lister(Acteur.de(userId, role));
    }

    @GetMapping("/{id}")
    public PaiementResponse trouver(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.trouver(id, Acteur.de(userId, role));
    }

    @GetMapping("/reservation/{reservationId}")
    public List<PaiementResponse> parReservation(
            @PathVariable Long reservationId,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.parReservation(reservationId, Acteur.de(userId, role));
    }
}
