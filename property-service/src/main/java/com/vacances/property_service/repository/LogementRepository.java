package com.vacances.property_service.repository;

import com.vacances.property_service.model.Logement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LogementRepository extends JpaRepository<Logement, Long> {

    List<Logement> findByProprietaireId(Long proprietaireId);

    List<Logement> findByAgenceId(Long agenceId);
}
