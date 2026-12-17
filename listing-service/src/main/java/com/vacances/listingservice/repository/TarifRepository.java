package com.vacances.listingservice.repository;

import com.vacances.listingservice.model.TarifSaisonnier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TarifRepository extends JpaRepository<TarifSaisonnier, Long> {

    List<TarifSaisonnier> findByAnnonceIdOrderByDateDebut(Long annonceId);
}
