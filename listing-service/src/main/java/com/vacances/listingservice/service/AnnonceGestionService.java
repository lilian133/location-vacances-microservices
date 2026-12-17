package com.vacances.listingservice.service;

import com.vacances.listingservice.dto.AnnonceResponse;
import com.vacances.listingservice.model.Annonce;
import com.vacances.listingservice.model.StatutAnnonce;
import com.vacances.listingservice.repository.AnnonceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/** Lecture destinée au personnel : toutes les annonces, y compris les brouillons et les annonces retirées. */
@Service
@RequiredArgsConstructor
public class AnnonceGestionService {

    private final AnnonceRepository repository;

    @Transactional(readOnly = true)
    public List<AnnonceResponse> lister(StatutAnnonce statut, Long logementId) {
        return repository.findAll().stream()
                .filter(a -> statut == null || a.getStatut() == statut)
                .filter(a -> logementId == null || logementId.equals(a.getLogementId()))
                .sorted(Comparator.comparing(Annonce::getId).reversed())
                .map(AnnonceResponse::from)
                .toList();
    }
}
