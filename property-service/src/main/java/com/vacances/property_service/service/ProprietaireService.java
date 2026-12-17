package com.vacances.property_service.service;

import com.vacances.property_service.dto.ProprietaireRequest;
import com.vacances.property_service.dto.ProprietaireResponse;
import com.vacances.property_service.exception.ConflictException;
import com.vacances.property_service.exception.ResourceNotFoundException;
import com.vacances.property_service.model.Proprietaire;
import com.vacances.property_service.repository.ProprietaireRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProprietaireService {

    private final ProprietaireRepository repository;

    public ProprietaireResponse creer(ProprietaireRequest req) {
        if (repository.existsByEmail(req.email())) {
            throw new ConflictException("Email déjà utilisé : " + req.email());
        }
        Proprietaire p = new Proprietaire();
        appliquer(p, req);
        return ProprietaireResponse.from(repository.save(p));
    }

    public List<ProprietaireResponse> lister() {
        return repository.findAll().stream().map(ProprietaireResponse::from).toList();
    }

    public ProprietaireResponse trouver(Long id) {
        return ProprietaireResponse.from(chercher(id));
    }

    public ProprietaireResponse trouverParUtilisateur(Long utilisateurId) {
        return repository.findByUtilisateurId(utilisateurId)
                .map(ProprietaireResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucun propriétaire lié à l'utilisateur " + utilisateurId));
    }

    public ProprietaireResponse modifier(Long id, ProprietaireRequest req) {
        Proprietaire p = chercher(id);
        if (!p.getEmail().equals(req.email()) && repository.existsByEmail(req.email())) {
            throw new ConflictException("Email déjà utilisé : " + req.email());
        }
        appliquer(p, req);
        return ProprietaireResponse.from(repository.save(p));
    }

    public void supprimer(Long id) {
        repository.delete(chercher(id));
    }

    private Proprietaire chercher(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Propriétaire introuvable : " + id));
    }

    private void appliquer(Proprietaire p, ProprietaireRequest req) {
        p.setNom(req.nom());
        p.setPrenom(req.prenom());
        p.setEmail(req.email());
        p.setTelephone(req.telephone());
        p.setAdresse(req.adresse());
        p.setUtilisateurId(req.utilisateurId());
    }
}
