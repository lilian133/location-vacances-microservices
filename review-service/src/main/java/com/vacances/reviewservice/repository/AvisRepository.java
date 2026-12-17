package com.vacances.reviewservice.repository;

import com.vacances.reviewservice.model.Avis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AvisRepository extends JpaRepository<Avis, Long> {

    boolean existsBySejourId(Long sejourId);

    List<Avis> findAllByOrderByIdDesc();

    List<Avis> findByLogementIdOrderByIdDesc(Long logementId);
}
