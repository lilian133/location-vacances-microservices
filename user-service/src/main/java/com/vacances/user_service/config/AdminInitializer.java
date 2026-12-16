package com.vacances.user_service.config;

import com.vacances.user_service.model.Role;
import com.vacances.user_service.model.Utilisateur;
import com.vacances.user_service.repository.UtilisateurRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminInitializer {

    @Bean
    CommandLineRunner creerAdmin(UtilisateurRepository repository,
                                 PasswordEncoder encoder,
                                 @Value("${admin.email}") String email,
                                 @Value("${admin.password}") String motDePasse) {
        return args -> {
            if (email.isBlank() || motDePasse.isBlank() || repository.existsByEmail(email)) {
                return;
            }
            Utilisateur admin = new Utilisateur();
            admin.setNom("Administrateur");
            admin.setPrenom("Plateforme");
            admin.setEmail(email);
            admin.setMotDePasse(encoder.encode(motDePasse));
            admin.setRole(Role.ADMIN);
            repository.save(admin);
        };
    }
}