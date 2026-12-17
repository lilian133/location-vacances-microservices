package com.vacances.bookingservice.repository;

import com.vacances.bookingservice.model.Reservation;
import com.vacances.bookingservice.model.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findAllByOrderByDateCreationDesc();

    List<Reservation> findByClientIdOrderByDateCreationDesc(Long clientId);

    List<Reservation> findByLogementIdInOrderByDateCreationDesc(Collection<Long> logementIds);

    List<Reservation> findByStatutAndDateExpirationBefore(StatutReservation statut, LocalDateTime limite);
}
