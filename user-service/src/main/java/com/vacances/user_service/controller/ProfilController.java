package com.vacances.user_service.controller;

import com.vacances.user_service.dto.PasswordChangeRequest;
import com.vacances.user_service.dto.ProfilRequest;
import com.vacances.user_service.dto.UtilisateurResponse;
import com.vacances.user_service.exception.ResourceNotFoundException;
import com.vacances.user_service.model.Utilisateur;
import com.vacances.user_service.repository.UtilisateurRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Profil de l'utilisateur connecté, quel que soit son rôle.
 * L'identité vient de l'en-tête X-User-Id, posé par la gateway après vérification du jeton :
 * personne ne peut donc modifier le profil d'un autre.
 */
@RestController
@RequestMapping("/api/auth/me")
@RequiredArgsConstructor
public class ProfilController {

    private final UtilisateurRepository repository;
    private final PasswordEncoder passwordEncoder;

    @GetMapping
    public UtilisateurResponse moi(@RequestHeader("X-User-Id") Long id) {
        return UtilisateurResponse.from(chercher(id));
    }

    @PutMapping
    public UtilisateurResponse modifier(@RequestHeader("X-User-Id") Long id,
                                        @Valid @RequestBody ProfilRequest req) {
        Utilisateur u = chercher(id);
        u.setNom(req.nom().trim());
        u.setPrenom(req.prenom().trim());
        u.setTelephone(req.telephone() == null || req.telephone().isBlank() ? null : req.telephone().trim());
        return UtilisateurResponse.from(repository.save(u));
    }

    /**
     * Mauvais ancien mot de passe : 400 et non 401, car un 401 signifie « jeton invalide »
     * et ferait déconnecter l'utilisateur côté interface.
     */
    @PutMapping("/password")
    public ResponseEntity<?> changerMotDePasse(@RequestHeader("X-User-Id") Long id,
                                               @Valid @RequestBody PasswordChangeRequest req) {
        Utilisateur u = chercher(id);
        if (!passwordEncoder.matches(req.ancienMotDePasse(), u.getMotDePasse())) {
            return ResponseEntity.badRequest().body(Map.of("erreur", "Le mot de passe actuel est incorrect"));
        }
        u.setMotDePasse(passwordEncoder.encode(req.nouveauMotDePasse()));
        repository.save(u);
        return ResponseEntity.noContent().build();
    }

    private Utilisateur chercher(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable : " + id));
    }
}
