package com.vacances.bookingservice.service;

import com.vacances.bookingservice.client.PropertyClient;
import com.vacances.bookingservice.dto.SejourResponse;
import com.vacances.bookingservice.exception.ConflictException;
import com.vacances.bookingservice.exception.ForbiddenException;
import com.vacances.bookingservice.exception.ResourceNotFoundException;
import com.vacances.bookingservice.model.Sejour;
import com.vacances.bookingservice.model.StatutReservation;
import com.vacances.bookingservice.model.StatutSejour;
import com.vacances.bookingservice.repository.SejourRepository;
import com.vacances.bookingservice.security.Acteur;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class SejourService {

    private final SejourRepository sejourRepository;
    private final PropertyClient propertyClient;

    @Transactional(readOnly = true)
    public List<SejourResponse> lister(Acteur acteur, Long clientId) {
        List<Sejour> sejours;
        if (acteur.estStaff()) {
            sejours = clientId != null
                    ? sejourRepository.findByClientIdOrderByIdDesc(clientId)
                    : sejourRepository.findAllByOrderByIdDesc();
        } else if (acteur.estClient()) {
            sejours = sejourRepository.findByClientIdOrderByIdDesc(acteur.userId());
        } else if (acteur.estProprietaire()) {
            List<Long> logements = propertyClient.idsLogementsDuProprietaire(acteur.userId());
            sejours = logements.isEmpty() ? List.of()
                    : sejourRepository.findByLogementIdInOrderByIdDesc(logements);
        } else {
            throw new ForbiddenException("Accès refusé");
        }
        return sejours.stream().map(SejourResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public SejourResponse trouver(Long id, Acteur acteur) {
        Sejour s = chercher(id);
        if (!acteur.estStaff()) {
            boolean proprietaire = acteur.estProprietaire()
                    && propertyClient.idsLogementsDuProprietaire(acteur.userId()).contains(s.getLogementId());
            boolean client = acteur.estClient() && s.getClientId().equals(acteur.userId());
            if (!proprietaire && !client) {
                throw new ForbiddenException("Accès refusé à ce séjour");
            }
        }
        return SejourResponse.from(s);
    }

    public SejourResponse checkIn(Long id, Acteur acteur) {
        exigerStaff(acteur);
        Sejour s = chercher(id);
        if (s.getStatut() != StatutSejour.A_VENIR) {
            throw new ConflictException("Le séjour n'est pas à venir (statut : " + s.getStatut() + ")");
        }
        s.setStatut(StatutSejour.EN_COURS);
        s.setDateCheckIn(LocalDateTime.now());
        return SejourResponse.from(sejourRepository.save(s));
    }

    public SejourResponse checkOut(Long id, Acteur acteur) {
        exigerStaff(acteur);
        Sejour s = chercher(id);
        if (s.getStatut() != StatutSejour.EN_COURS) {
            throw new ConflictException("Le séjour n'est pas en cours (statut : " + s.getStatut() + ")");
        }
        s.setStatut(StatutSejour.TERMINE);
        s.setDateCheckOut(LocalDateTime.now());
        s.getReservation().setStatut(StatutReservation.TERMINEE);
        return SejourResponse.from(sejourRepository.save(s));
    }

    private Sejour chercher(Long id) {
        return sejourRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Séjour introuvable : " + id));
    }

    private void exigerStaff(Acteur acteur) {
        if (!acteur.estStaff()) {
            throw new ForbiddenException("Opération réservée aux agents et administrateurs");
        }
    }
}
