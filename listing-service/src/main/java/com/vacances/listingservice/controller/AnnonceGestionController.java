package com.vacances.listingservice.controller;

import com.vacances.listingservice.dto.AnnonceResponse;
import com.vacances.listingservice.model.StatutAnnonce;
import com.vacances.listingservice.service.AnnonceGestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GET /api/annonces/gestion : toutes les annonces, brouillons compris (le GET /api/annonces public ne renvoie que les
 * annonces PUBLIEE). La gateway réserve cette route aux rôles ADMIN et AGENT.
 */
@RestController
@RequestMapping("/api/annonces/gestion")
@RequiredArgsConstructor
public class AnnonceGestionController {

    private final AnnonceGestionService service;

    @GetMapping
    public List<AnnonceResponse> lister(@RequestParam(required = false) StatutAnnonce statut,
                                        @RequestParam(required = false) Long logementId) {
        return service.lister(statut, logementId);
    }
}
