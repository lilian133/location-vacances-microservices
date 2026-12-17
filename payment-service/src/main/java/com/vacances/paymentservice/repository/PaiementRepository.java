package com.vacances.paymentservice.repository;

import com.vacances.paymentservice.model.Paiement;
import com.vacances.paymentservice.model.StatutPaiement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaiementRepository extends JpaRepository<Paiement, Long> {

    List<Paiement> findAllByOrderByDatePaiementDesc();

    List<Paiement> findByClientIdOrderByDatePaiementDesc(Long clientId);

    List<Paiement> findByReservationIdOrderByDatePaiementDesc(Long reservationId);

    boolean existsByReservationIdAndStatut(Long reservationId, StatutPaiement statut);

    Optional<Paiement> findFirstByReservationIdAndStatutOrderByDatePaiementDesc(Long reservationId, StatutPaiement statut);
}
