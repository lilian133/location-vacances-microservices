package com.vacances.property_service.controller;

import com.vacances.property_service.dto.ProprietaireRequest;
import com.vacances.property_service.dto.ProprietaireResponse;
import com.vacances.property_service.service.ProprietaireService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/proprietaires")
@RequiredArgsConstructor
public class ProprietaireController {

    private final ProprietaireService service;

    @PostMapping
    public ResponseEntity<ProprietaireResponse> creer(@Valid @RequestBody ProprietaireRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(req));
    }

    @GetMapping
    public List<ProprietaireResponse> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    public ProprietaireResponse trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @GetMapping("/par-utilisateur/{utilisateurId}")
    public ProprietaireResponse trouverParUtilisateur(@PathVariable Long utilisateurId) {
        return service.trouverParUtilisateur(utilisateurId);
    }

    @PutMapping("/{id}")
    public ProprietaireResponse modifier(@PathVariable Long id, @Valid @RequestBody ProprietaireRequest req) {
        return service.modifier(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
