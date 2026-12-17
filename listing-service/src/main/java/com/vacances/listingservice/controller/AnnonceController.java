package com.vacances.listingservice.controller;

import com.vacances.listingservice.dto.*;
import com.vacances.listingservice.service.AnnonceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/annonces")
@RequiredArgsConstructor
public class AnnonceController {

    private final AnnonceService service;

    // ---------------- annonces

    @PostMapping
    public ResponseEntity<AnnonceResponse> creer(@Valid @RequestBody AnnonceCreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(req));
    }

    @GetMapping
    public List<AnnonceResponse> rechercher(
            @RequestParam(required = false) String ville,
            @RequestParam(required = false) Integer voyageurs,
            @RequestParam(required = false) BigDecimal prixMax,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate arrivee,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate depart,
            @RequestParam(required = false) List<String> equipements) {
        return service.rechercher(ville, voyageurs, prixMax, arrivee, depart, equipements);
    }

    @GetMapping("/{id}")
    public AnnonceResponse trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @PutMapping("/{id}")
    public AnnonceResponse modifier(@PathVariable Long id, @Valid @RequestBody AnnonceUpdateRequest req) {
        return service.modifier(id, req);
    }

    @PostMapping("/{id}/publier")
    public AnnonceResponse publier(@PathVariable Long id) {
        return service.publier(id);
    }

    @PostMapping("/{id}/retirer")
    public AnnonceResponse retirer(@PathVariable Long id) {
        return service.retirer(id);
    }

    @PostMapping("/{id}/synchroniser")
    public AnnonceResponse synchroniser(@PathVariable Long id) {
        return service.synchroniser(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }

    // ---------------- disponibilités

    @GetMapping("/{id}/disponibilite")
    public DisponibiliteResponse disponibilite(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate arrivee,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate depart,
            @RequestParam(required = false) Integer voyageurs) {
        return service.disponibilite(id, arrivee, depart, voyageurs);
    }

    @GetMapping("/{id}/periodes")
    public List<PeriodeResponse> listerPeriodes(@PathVariable Long id) {
        return service.listerPeriodes(id);
    }

    @PostMapping("/{id}/periodes")
    public ResponseEntity<PeriodeResponse> ajouterPeriode(@PathVariable Long id,
                                                          @Valid @RequestBody PeriodeRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.ajouterPeriode(id, req));
    }

    @DeleteMapping("/{id}/periodes/{periodeId}")
    public ResponseEntity<Void> supprimerPeriode(@PathVariable Long id, @PathVariable Long periodeId) {
        service.supprimerPeriode(id, periodeId);
        return ResponseEntity.noContent().build();
    }

    // Endpoints appelés par booking-service
    @PostMapping("/{id}/reserver")
    public ResponseEntity<PeriodeResponse> reserver(@PathVariable Long id,
                                                    @Valid @RequestBody ReserverRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.reserver(id, req));
    }

    @DeleteMapping("/{id}/reservations/{reservationId}")
    public ResponseEntity<Void> liberer(@PathVariable Long id, @PathVariable Long reservationId) {
        service.liberer(id, reservationId);
        return ResponseEntity.noContent().build();
    }

    // ---------------- tarifs saisonniers

    @GetMapping("/{id}/tarifs")
    public List<TarifResponse> listerTarifs(@PathVariable Long id) {
        return service.listerTarifs(id);
    }

    @PostMapping("/{id}/tarifs")
    public ResponseEntity<TarifResponse> ajouterTarif(@PathVariable Long id,
                                                      @Valid @RequestBody TarifRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.ajouterTarif(id, req));
    }

    @DeleteMapping("/{id}/tarifs/{tarifId}")
    public ResponseEntity<Void> supprimerTarif(@PathVariable Long id, @PathVariable Long tarifId) {
        service.supprimerTarif(id, tarifId);
        return ResponseEntity.noContent().build();
    }
}
