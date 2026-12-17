package com.vacances.listingservice.repository;

import com.vacances.listingservice.model.Annonce;
import com.vacances.listingservice.model.StatutAnnonce;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AnnonceRepository extends JpaRepository<Annonce, Long> {

    boolean existsByLogementId(Long logementId);

    List<Annonce> findByStatut(StatutAnnonce statut);

    // Verrou en écriture : empêche deux réservations simultanées des mêmes dates
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Annonce a where a.id = :id")
    Optional<Annonce> findByIdForUpdate(@Param("id") Long id);
}
