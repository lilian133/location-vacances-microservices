package com.vacances.property_service.repository;

import com.vacances.property_service.model.Equipement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipementRepository extends JpaRepository<Equipement, Long> {

    boolean existsByNom(String nom);
}
