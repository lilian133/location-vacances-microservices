package com.vacances.property_service.controller;

import com.vacances.property_service.dto.LogementRequest;
import com.vacances.property_service.dto.LogementResponse;
import com.vacances.property_service.dto.PhotoRequest;
import com.vacances.property_service.service.LogementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/logements")
@RequiredArgsConstructor
public class LogementController {

    private final LogementService service;

    @PostMapping
    public ResponseEntity<LogementResponse> creer(@Valid @RequestBody LogementRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(req));
    }

    @GetMapping
    public List<LogementResponse> lister(@RequestParam(required = false) Long proprietaireId,
                                         @RequestParam(required = false) Long agenceId) {
        return service.lister(proprietaireId, agenceId);
    }

    @GetMapping("/{id}")
    public LogementResponse trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @PutMapping("/{id}")
    public LogementResponse modifier(@PathVariable Long id, @Valid @RequestBody LogementRequest req) {
        return service.modifier(id, req);
    }

    @PatchMapping("/{id}/statut")
    public LogementResponse changerStatut(@PathVariable Long id, @RequestParam boolean actif) {
        return service.changerStatut(id, actif);
    }

    @PostMapping("/{id}/photos")
    public ResponseEntity<LogementResponse> ajouterPhoto(@PathVariable Long id,
                                                         @Valid @RequestBody PhotoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.ajouterPhoto(id, req.url()));
    }

    @DeleteMapping("/{id}/photos/{photoId}")
    public LogementResponse supprimerPhoto(@PathVariable Long id, @PathVariable Long photoId) {
        return service.supprimerPhoto(id, photoId);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
