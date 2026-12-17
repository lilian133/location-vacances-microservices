package com.vacances.bookingservice.repository;

import com.vacances.bookingservice.model.Sejour;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SejourRepository extends JpaRepository<Sejour, Long> {

    Optional<Sejour> findByReservationId(Long reservationId);

    List<Sejour> findAllByOrderByIdDesc();

    List<Sejour> findByClientIdOrderByIdDesc(Long clientId);

    List<Sejour> findByLogementIdInOrderByIdDesc(Collection<Long> logementIds);
}
