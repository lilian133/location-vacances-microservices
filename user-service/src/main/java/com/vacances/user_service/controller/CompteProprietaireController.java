package com.vacances.user_service.controller;

import com.vacances.user_service.dto.CompteProprietaireRequest;
import com.vacances.user_service.dto.UtilisateurRequest;
import com.vacances.user_service.dto.UtilisateurResponse;
import com.vacances.user_service.model.Role;
import com.vacances.user_service.service.UtilisateurService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Permet à un agent (et à l'administrateur) de créer le compte de connexion d'un propriétaire.
 * Le rôle PROPRIETAIRE est fixé ici : un agent ne peut donc pas s'en servir pour créer un compte ADMIN ou AGENT.
 * La gateway réserve cette route aux rôles ADMIN et AGENT.
 */
@RestController
@RequestMapping("/api/users/proprietaire")
@RequiredArgsConstructor
public class CompteProprietaireController {

    private final UtilisateurService service;

    @PostMapping
    public ResponseEntity<UtilisateurResponse> creer(@Valid @RequestBody CompteProprietaireRequest req) {
        UtilisateurResponse cree = service.creer(new UtilisateurRequest(
                req.nom(), req.prenom(), req.email(), req.motDePasse(), req.telephone(), Role.PROPRIETAIRE, null));
        return ResponseEntity.status(HttpStatus.CREATED).body(cree);
    }
}
