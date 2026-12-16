package com.vacances.user_service.service;

import com.vacances.user_service.dto.UtilisateurRequest;
import com.vacances.user_service.dto.UtilisateurResponse;
import com.vacances.user_service.dto.UtilisateurUpdateRequest;
import com.vacances.user_service.exception.EmailAlreadyUsedException;
import com.vacances.user_service.exception.ResourceNotFoundException;
import com.vacances.user_service.model.Utilisateur;
import com.vacances.user_service.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UtilisateurService {

    private final UtilisateurRepository repository;
    private final PasswordEncoder passwordEncoder;

    public UtilisateurResponse creer(UtilisateurRequest req) {
        if (repository.existsByEmail(req.email())) {
            throw new EmailAlreadyUsedException("Email déjà utilisé : " + req.email());
        }
        Utilisateur u = new Utilisateur();
        u.setNom(req.nom());
        u.setPrenom(req.prenom());
        u.setEmail(req.email());
        u.setMotDePasse(passwordEncoder.encode(req.motDePasse()));
        u.setTelephone(req.telephone());
        u.setRole(req.role());
        u.setAgenceId(req.agenceId());
        return UtilisateurResponse.from(repository.save(u));
    }

    public List<UtilisateurResponse> lister() {
        return repository.findAll().stream().map(UtilisateurResponse::from).toList();
    }

    public UtilisateurResponse trouver(Long id) {
        return UtilisateurResponse.from(chercher(id));
    }

    public UtilisateurResponse modifier(Long id, UtilisateurUpdateRequest req) {
        Utilisateur u = chercher(id);
        u.setNom(req.nom());
        u.setPrenom(req.prenom());
        u.setTelephone(req.telephone());
        u.setRole(req.role());
        u.setAgenceId(req.agenceId());
        return UtilisateurResponse.from(repository.save(u));
    }

    public UtilisateurResponse changerStatut(Long id, boolean actif) {
        Utilisateur u = chercher(id);
        u.setActif(actif);
        return UtilisateurResponse.from(repository.save(u));
    }

    public void supprimer(Long id) {
        repository.delete(chercher(id));
    }

    private Utilisateur chercher(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable : " + id));
    }
}