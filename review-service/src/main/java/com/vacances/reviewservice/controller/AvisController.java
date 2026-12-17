package com.vacances.reviewservice.controller;

import com.vacances.reviewservice.dto.AvisRequest;
import com.vacances.reviewservice.dto.AvisResponse;
import com.vacances.reviewservice.dto.AvisUpdateRequest;
import com.vacances.reviewservice.dto.MoyenneResponse;
import com.vacances.reviewservice.security.Acteur;
import com.vacances.reviewservice.service.AvisService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/avis")
@RequiredArgsConstructor
public class AvisController {

    private final AvisService service;

    @PostMapping
    public ResponseEntity<AvisResponse> creer(
            @Valid @RequestBody AvisRequest req,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(req, Acteur.de(userId, role)));
    }

    @GetMapping
    public List<AvisResponse> lister(@RequestParam(required = false) Long logementId) {
        return service.lister(logementId);
    }

    @GetMapping("/{id}")
    public AvisResponse trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @GetMapping("/logement/{logementId}/resume")
    public MoyenneResponse moyenne(@PathVariable Long logementId) {
        return service.moyenne(logementId);
    }

    @PutMapping("/{id}")
    public AvisResponse modifier(
            @PathVariable Long id,
            @Valid @RequestBody AvisUpdateRequest req,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.modifier(id, req, Acteur.de(userId, role));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        service.supprimer(id, Acteur.de(userId, role));
        return ResponseEntity.noContent().build();
    }
}
