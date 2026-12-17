package com.vacances.paymentservice.service;

import com.vacances.paymentservice.dto.PaiementRequest;
import com.vacances.paymentservice.dto.PaiementResponse;
import com.vacances.paymentservice.exception.BadRequestException;
import com.vacances.paymentservice.exception.ConflictException;
import com.vacances.paymentservice.exception.ForbiddenException;
import com.vacances.paymentservice.exception.ResourceNotFoundException;
import com.vacances.paymentservice.model.MethodePaiement;
import com.vacances.paymentservice.model.Paiement;
import com.vacances.paymentservice.model.StatutPaiement;
import com.vacances.paymentservice.repository.PaiementRepository;
import com.vacances.paymentservice.security.Acteur;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class PaiementService {

    private final PaiementRepository repository;

    /**
     * Paiement simulé : une carte dont le numéro se termine par 0002 est refusée,
     * toutes les autres sont acceptées. Le numéro de carte n'est jamais enregistré ni journalisé.
     */
    public PaiementResponse payer(PaiementRequest req) {
        if (req.methode() == MethodePaiement.CARTE && req.numeroCarte() == null) {
            throw new BadRequestException("Le numéro de carte est obligatoire pour un paiement par carte");
        }
        if (repository.existsByReservationIdAndStatut(req.reservationId(), StatutPaiement.PAYE)) {
            throw new ConflictException("La réservation " + req.reservationId() + " est déjà payée");
        }
        Paiement p = new Paiement();
        p.setReservationId(req.reservationId());
        p.setClientId(req.clientId());
        p.setMontant(req.montant());
        p.setMethode(req.methode());
        p.setReference("PAY-" + UUID.randomUUID());
        p.setDatePaiement(LocalDateTime.now());

        boolean refuse = req.methode() == MethodePaiement.CARTE && req.numeroCarte().endsWith("0002");
        if (refuse) {
            p.setStatut(StatutPaiement.ECHOUE);
            p.setMotifEchec("Carte refusée par la banque (simulation)");
        } else {
            p.setStatut(StatutPaiement.PAYE);
        }
        return PaiementResponse.from(repository.save(p));
    }

    // Idempotent : un appel répété renvoie le remboursement déjà effectué
    public PaiementResponse rembourser(Long reservationId) {
        return repository.findFirstByReservationIdAndStatutOrderByDatePaiementDesc(reservationId, StatutPaiement.PAYE)
                .map(p -> {
                    p.setStatut(StatutPaiement.REMBOURSE);
                    return PaiementResponse.from(repository.save(p));
                })
                .or(() -> repository.findFirstByReservationIdAndStatutOrderByDatePaiementDesc(
                        reservationId, StatutPaiement.REMBOURSE).map(PaiementResponse::from))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucun paiement à rembourser pour la réservation " + reservationId));
    }

    @Transactional(readOnly = true)
    public List<PaiementResponse> lister(Acteur acteur) {
        List<Paiement> paiements;
        if (acteur.estStaff()) {
            paiements = repository.findAllByOrderByDatePaiementDesc();
        } else if (acteur.estClient()) {
            paiements = repository.findByClientIdOrderByDatePaiementDesc(acteur.userId());
        } else {
            throw new ForbiddenException("Accès refusé");
        }
        return paiements.stream().map(PaiementResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PaiementResponse trouver(Long id, Acteur acteur) {
        Paiement p = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Paiement introuvable : " + id));
        verifierAcces(p, acteur);
        return PaiementResponse.from(p);
    }

    @Transactional(readOnly = true)
    public List<PaiementResponse> parReservation(Long reservationId, Acteur acteur) {
        List<Paiement> paiements = repository.findByReservationIdOrderByDatePaiementDesc(reservationId);
        paiements.forEach(p -> verifierAcces(p, acteur));
        return paiements.stream().map(PaiementResponse::from).toList();
    }

    private void verifierAcces(Paiement p, Acteur acteur) {
        if (acteur.estStaff()) {
            return;
        }
        if (acteur.estClient() && p.getClientId().equals(acteur.userId())) {
            return;
        }
        throw new ForbiddenException("Accès refusé à ce paiement");
    }
}
