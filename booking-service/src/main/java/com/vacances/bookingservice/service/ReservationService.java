package com.vacances.bookingservice.service;

import com.vacances.bookingservice.client.*;
import com.vacances.bookingservice.dto.PaiementDemande;
import com.vacances.bookingservice.dto.ReservationRequest;
import com.vacances.bookingservice.dto.ReservationResponse;
import com.vacances.bookingservice.exception.BadRequestException;
import com.vacances.bookingservice.exception.ConflictException;
import com.vacances.bookingservice.exception.ForbiddenException;
import com.vacances.bookingservice.exception.ResourceNotFoundException;
import com.vacances.bookingservice.model.*;
import com.vacances.bookingservice.repository.ReservationRepository;
import com.vacances.bookingservice.repository.SejourRepository;
import com.vacances.bookingservice.security.Acteur;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final SejourRepository sejourRepository;
    private final ListingClient listingClient;
    private final PaymentClient paymentClient;
    private final PropertyClient propertyClient;
    private final NotificationClient notificationClient;

    @Value("${booking.expiration-minutes:1440}")
    private long expirationMinutes;

    @Value("${booking.annulation-gratuite-jours:7}")
    private long joursAnnulationGratuite;

    // ------------------------------------------------------------------ réservation

    /**
     * Scénario principal : vérification de la disponibilité (listing-service), création de la
     * réservation EN_ATTENTE, blocage des dates, paiement (payment-service), puis confirmation.
     */
    @Transactional
    public ReservationResponse reserver(ReservationRequest req, Acteur acteur) {
        Long clientId = determinerClient(req, acteur);
        verifierDates(req.dateArrivee(), req.dateDepart());
        verifierCarte(req.methode(), req.numeroCarte());

        AnnonceDto annonce = listingClient.trouverAnnonce(req.annonceId());
        DisponibiliteDto dispo = listingClient.disponibilite(
                req.annonceId(), req.dateArrivee(), req.dateDepart(), req.nbVoyageurs());
        if (!dispo.disponible()) {
            throw new ConflictException(dispo.raison());
        }

        LocalDateTime maintenant = LocalDateTime.now();
        Reservation r = new Reservation();
        r.setClientId(clientId);
        r.setAnnonceId(annonce.id());
        r.setLogementId(annonce.logementId());
        r.setDateArrivee(req.dateArrivee());
        r.setDateDepart(req.dateDepart());
        r.setNbVoyageurs(req.nbVoyageurs());
        r.setPrixTotal(dispo.prixTotal());
        r.setStatut(StatutReservation.EN_ATTENTE);
        r.setDateCreation(maintenant);
        r.setDateExpiration(maintenant.plusMinutes(expirationMinutes));
        r = reservationRepository.saveAndFlush(r);

        // Blocage des dates : échoue (409) si une autre réservation vient de les prendre
        listingClient.reserver(annonce.id(), req.dateArrivee(), req.dateDepart(), r.getId());

        PaiementDto paiement;
        try {
            paiement = paymentClient.payer(r.getId(), clientId, r.getPrixTotal(), req.methode(), req.numeroCarte());
        } catch (RuntimeException e) {
            // Compensation : le paiement n'a pas pu être traité, on libère les dates
            libererSansErreur(r);
            throw e;
        }
        traiterResultatPaiement(r, paiement);
        return ReservationResponse.from(r);
    }

    // Nouvelle tentative de paiement d'une réservation EN_ATTENTE
    @Transactional
    public ReservationResponse payer(Long id, PaiementDemande demande, Acteur acteur) {
        Reservation r = chercher(id);
        verifierAcces(r, acteur, true);
        if (r.getStatut() != StatutReservation.EN_ATTENTE) {
            throw new ConflictException("La réservation n'est pas en attente de paiement (statut : " + r.getStatut() + ")");
        }
        if (r.getDateExpiration() != null && r.getDateExpiration().isBefore(LocalDateTime.now())) {
            throw new ConflictException("La réservation a expiré");
        }
        verifierCarte(demande.methode(), demande.numeroCarte());
        PaiementDto paiement = paymentClient.payer(r.getId(), r.getClientId(), r.getPrixTotal(),
                demande.methode(), demande.numeroCarte());
        traiterResultatPaiement(r, paiement);
        return ReservationResponse.from(r);
    }

    // ------------------------------------------------------------------ annulation

    /**
     * Annulation : remboursement intégral si l'arrivée est dans au moins N jours (règle de gestion RG6),
     * aucun remboursement sinon. Les appels sont idempotents afin de pouvoir réessayer en cas de panne.
     */
    @Transactional
    public ReservationResponse annuler(Long id, Acteur acteur) {
        Reservation r = chercher(id);
        verifierAcces(r, acteur, true);
        if (r.getStatut() != StatutReservation.EN_ATTENTE && r.getStatut() != StatutReservation.CONFIRMEE) {
            throw new ConflictException("Annulation impossible : la réservation est " + r.getStatut());
        }
        boolean etaitConfirmee = r.getStatut() == StatutReservation.CONFIRMEE;

        BigDecimal rembourse = null;
        if (etaitConfirmee && !LocalDate.now().plusDays(joursAnnulationGratuite).isAfter(r.getDateArrivee())) {
            rembourse = paymentClient.rembourser(r.getId()).montant();
        }
        listingClient.liberer(r.getAnnonceId(), r.getId());

        r.setStatut(StatutReservation.ANNULEE);
        r.setDateAnnulation(LocalDateTime.now());
        r.setMontantRembourse(rembourse);
        reservationRepository.save(r);
        sejourRepository.findByReservationId(r.getId()).ifPresent(sejourRepository::delete);

        String detail = rembourse != null
                ? "Un remboursement de " + rembourse + " vous sera versé."
                : "Aucun remboursement n'est applicable.";
        notificationClient.envoyer(r.getClientId(), "RESERVATION_ANNULEE",
                "Votre réservation n°" + r.getId() + " est annulée. " + detail);
        return ReservationResponse.from(r);
    }

    // Libère les réservations non payées dans le délai (tâche planifiée)
    @Transactional
    public int expirerReservations() {
        List<Reservation> expirees = reservationRepository
                .findByStatutAndDateExpirationBefore(StatutReservation.EN_ATTENTE, LocalDateTime.now());
        int nombre = 0;
        for (Reservation r : expirees) {
            try {
                listingClient.liberer(r.getAnnonceId(), r.getId());
                r.setStatut(StatutReservation.ANNULEE);
                r.setDateAnnulation(LocalDateTime.now());
                reservationRepository.save(r);
                notificationClient.envoyer(r.getClientId(), "RESERVATION_ANNULEE",
                        "Votre réservation n°" + r.getId() + " a expiré faute de paiement.");
                nombre++;
            } catch (RuntimeException e) {
                log.warn("Expiration de la réservation {} reportée : {}", r.getId(), e.getMessage());
            }
        }
        return nombre;
    }

    // ------------------------------------------------------------------ consultation

    @Transactional(readOnly = true)
    public List<ReservationResponse> lister(Acteur acteur) {
        List<Reservation> reservations;
        if (acteur.estStaff()) {
            reservations = reservationRepository.findAllByOrderByDateCreationDesc();
        } else if (acteur.estClient()) {
            reservations = reservationRepository.findByClientIdOrderByDateCreationDesc(acteur.userId());
        } else if (acteur.estProprietaire()) {
            List<Long> logements = propertyClient.idsLogementsDuProprietaire(acteur.userId());
            reservations = logements.isEmpty() ? List.of()
                    : reservationRepository.findByLogementIdInOrderByDateCreationDesc(logements);
        } else {
            throw new ForbiddenException("Accès refusé");
        }
        return reservations.stream().map(ReservationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ReservationResponse trouver(Long id, Acteur acteur) {
        Reservation r = chercher(id);
        verifierAcces(r, acteur, false);
        return ReservationResponse.from(r);
    }

    // ------------------------------------------------------------------ méthodes internes

    private void traiterResultatPaiement(Reservation r, PaiementDto paiement) {
        if ("PAYE".equals(paiement.statut())) {
            r.setStatut(StatutReservation.CONFIRMEE);
            reservationRepository.save(r);
            if (sejourRepository.findByReservationId(r.getId()).isEmpty()) {
                Sejour s = new Sejour();
                s.setReservation(r);
                s.setClientId(r.getClientId());
                s.setLogementId(r.getLogementId());
                s.setDateArrivee(r.getDateArrivee());
                s.setDateDepart(r.getDateDepart());
                s.setStatut(StatutSejour.A_VENIR);
                sejourRepository.save(s);
            }
            notificationClient.envoyer(r.getClientId(), "RESERVATION_CONFIRMEE",
                    "Votre réservation n°" + r.getId() + " est confirmée du " + r.getDateArrivee()
                            + " au " + r.getDateDepart() + ".");
        } else {
            notificationClient.envoyer(r.getClientId(), "PAIEMENT_ECHOUE",
                    "Le paiement de la réservation n°" + r.getId() + " a échoué. Vous pouvez réessayer avant son expiration.");
        }
    }

    private void libererSansErreur(Reservation r) {
        try {
            listingClient.liberer(r.getAnnonceId(), r.getId());
        } catch (RuntimeException e) {
            log.error("Dates de la réservation {} non libérées : {}", r.getId(), e.getMessage());
        }
    }

    private Long determinerClient(ReservationRequest req, Acteur acteur) {
        if (acteur.estProprietaire()) {
            throw new ForbiddenException("Un propriétaire ne peut pas effectuer de réservation");
        }
        if (acteur.estClient()) {
            return acteur.userId();
        }
        if (req.clientId() == null) {
            throw new BadRequestException("clientId obligatoire pour une réservation faite par un agent");
        }
        return req.clientId();
    }

    private void verifierDates(LocalDate arrivee, LocalDate depart) {
        if (arrivee.isBefore(LocalDate.now())) {
            throw new BadRequestException("La date d'arrivée ne peut pas être dans le passé");
        }
        if (!depart.isAfter(arrivee)) {
            throw new BadRequestException("La date de départ doit être postérieure à la date d'arrivée");
        }
    }

    private void verifierCarte(MethodePaiement methode, String numeroCarte) {
        if (methode == MethodePaiement.CARTE && (numeroCarte == null || numeroCarte.isBlank())) {
            throw new BadRequestException("Le numéro de carte est obligatoire pour un paiement par carte");
        }
    }

    private Reservation chercher(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation introuvable : " + id));
    }

    private void verifierAcces(Reservation r, Acteur acteur, boolean ecriture) {
        if (acteur.estStaff()) {
            return;
        }
        if (acteur.estClient() && r.getClientId().equals(acteur.userId())) {
            return;
        }
        if (!ecriture && acteur.estProprietaire()
                && propertyClient.idsLogementsDuProprietaire(acteur.userId()).contains(r.getLogementId())) {
            return;
        }
        throw new ForbiddenException("Accès refusé à cette réservation");
    }
}
