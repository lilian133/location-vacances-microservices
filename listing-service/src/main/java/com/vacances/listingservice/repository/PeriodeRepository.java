package com.vacances.listingservice.repository;

import com.vacances.listingservice.model.PeriodeDisponibilite;
import com.vacances.listingservice.model.StatutPeriode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface PeriodeRepository extends JpaRepository<PeriodeDisponibilite, Long> {

    List<PeriodeDisponibilite> findByAnnonceIdOrderByDateDebut(Long annonceId);

    List<PeriodeDisponibilite> findByAnnonceIdAndReservationId(Long annonceId, Long reservationId);

    // Une période du statut donné contient entièrement [arrivee, depart]
    boolean existsByAnnonceIdAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
            Long annonceId, StatutPeriode statut, LocalDate arrivee, LocalDate depart);

    // Une période de l'un des statuts donnés chevauche [arrivee, depart[
    boolean existsByAnnonceIdAndStatutInAndDateDebutLessThanAndDateFinGreaterThan(
            Long annonceId, Collection<StatutPeriode> statuts, LocalDate depart, LocalDate arrivee);
}
