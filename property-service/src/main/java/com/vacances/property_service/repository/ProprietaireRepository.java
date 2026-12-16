package com.vacances.property_service.repository;

import com.vacances.property_service.model.Proprietaire;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProprietaireRepository extends JpaRepository<Proprietaire, Long> {

    boolean existsByEmail(String email);

    Optional<Proprietaire> findByUtilisateurId(Long utilisateurId);
}
