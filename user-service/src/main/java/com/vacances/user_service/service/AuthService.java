package com.vacances.user_service.service;

import com.vacances.user_service.dto.*;
import com.vacances.user_service.exception.AccountDisabledException;
import com.vacances.user_service.exception.InvalidCredentialsException;
import com.vacances.user_service.model.Role;
import com.vacances.user_service.model.Utilisateur;
import com.vacances.user_service.repository.UtilisateurRepository;
import com.vacances.user_service.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UtilisateurService utilisateurService;
    private final UtilisateurRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthResponse inscrire(RegisterRequest req) {
        UtilisateurResponse u = utilisateurService.creer(new UtilisateurRequest(
                req.nom(), req.prenom(), req.email(), req.motDePasse(),
                req.telephone(), Role.CLIENT, null));
        return construireReponse(u);
    }

    public AuthResponse connecter(LoginRequest req) {
        Utilisateur u = repository.findByEmail(req.email())
                .filter(x -> passwordEncoder.matches(req.motDePasse(), x.getMotDePasse()))
                .orElseThrow(() -> new InvalidCredentialsException("Email ou mot de passe incorrect"));
        if (!u.isActif()) {
            throw new AccountDisabledException("Compte désactivé");
        }
        return construireReponse(UtilisateurResponse.from(u));
    }

    private AuthResponse construireReponse(UtilisateurResponse u) {
        String token = jwtService.generer(u.id(), u.email(), u.role());
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), u);
    }
}