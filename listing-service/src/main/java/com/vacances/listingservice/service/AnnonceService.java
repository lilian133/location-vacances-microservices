package com.vacances.listingservice.service;

import com.vacances.listingservice.client.LogementDto;
import com.vacances.listingservice.client.PropertyClient;
import com.vacances.listingservice.dto.*;
import com.vacances.listingservice.exception.BadRequestException;
import com.vacances.listingservice.exception.ConflictException;
import com.vacances.listingservice.exception.ResourceNotFoundException;
import com.vacances.listingservice.model.*;
import com.vacances.listingservice.repository.AnnonceRepository;
import com.vacances.listingservice.repository.PeriodeRepository;
import com.vacances.listingservice.repository.TarifRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class AnnonceService {

    private final AnnonceRepository annonceRepository;
    private final PeriodeRepository periodeRepository;
    private final TarifRepository tarifRepository;
    private final PropertyClient propertyClient;

    // ------------------------------------------------------------------ annonces

    public AnnonceResponse creer(AnnonceCreateRequest req) {
        if (annonceRepository.existsByLogementId(req.logementId())) {
            throw new ConflictException("Une annonce existe déjà pour le logement " + req.logementId());
        }
        LogementDto logement = propertyClient.trouverLogement(req.logementId());
        if (!logement.actif()) {
            throw new BadRequestException("Le logement " + req.logementId() + " est désactivé");
        }
        Annonce a = new Annonce();
        a.setLogementId(req.logementId());
        a.setTitre(req.titre());
        a.setDescription(req.description());
        copierDepuis(a, logement);
        return AnnonceResponse.from(annonceRepository.save(a));
    }

    @Transactional(readOnly = true)
    public AnnonceResponse trouver(Long id) {
        return AnnonceResponse.from(chercher(id));
    }

    public AnnonceResponse modifier(Long id, AnnonceUpdateRequest req) {
        Annonce a = chercher(id);
        a.setTitre(req.titre());
        a.setDescription(req.description());
        return AnnonceResponse.from(annonceRepository.save(a));
    }

    public AnnonceResponse publier(Long id) {
        Annonce a = chercher(id);
        if (a.getStatut() == StatutAnnonce.PUBLIEE) {
            throw new ConflictException("L'annonce est déjà publiée");
        }
        a.setStatut(StatutAnnonce.PUBLIEE);
        a.setDatePublication(LocalDate.now());
        return AnnonceResponse.from(annonceRepository.save(a));
    }

    public AnnonceResponse retirer(Long id) {
        Annonce a = chercher(id);
        a.setStatut(StatutAnnonce.RETIREE);
        return AnnonceResponse.from(annonceRepository.save(a));
    }

    // Met à jour les données copiées (ville, capacité, prix, équipements) depuis property-service
    public AnnonceResponse synchroniser(Long id) {
        Annonce a = chercher(id);
        copierDepuis(a, propertyClient.trouverLogement(a.getLogementId()));
        return AnnonceResponse.from(annonceRepository.save(a));
    }

    public void supprimer(Long id) {
        Annonce a = chercher(id);
        periodeRepository.deleteAll(periodeRepository.findByAnnonceIdOrderByDateDebut(id));
        tarifRepository.deleteAll(tarifRepository.findByAnnonceIdOrderByDateDebut(id));
        annonceRepository.delete(a);
    }

    // ------------------------------------------------------------------ recherche

    @Transactional(readOnly = true)
    public List<AnnonceResponse> rechercher(String ville, Integer voyageurs, BigDecimal prixMax,
                                            LocalDate arrivee, LocalDate depart, List<String> equipements) {
        boolean avecDates = arrivee != null || depart != null;
        if (avecDates) {
            verifierDates(arrivee, depart);
        }
        return annonceRepository.findByStatut(StatutAnnonce.PUBLIEE).stream()
                .filter(a -> ville == null || a.getVille().equalsIgnoreCase(ville))
                .filter(a -> voyageurs == null || a.getCapacite() >= voyageurs)
                .filter(a -> prixMax == null || a.getPrixParNuit().compareTo(prixMax) <= 0)
                .filter(a -> equipements == null || equipements.isEmpty() || contientTous(a, equipements))
                .filter(a -> !avecDates || evaluer(a, arrivee, depart, voyageurs).disponible())
                .sorted(Comparator.comparing(Annonce::getPrixParNuit))
                .map(AnnonceResponse::from)
                .toList();
    }

    // ------------------------------------------------------------------ disponibilités

    @Transactional(readOnly = true)
    public DisponibiliteResponse disponibilite(Long id, LocalDate arrivee, LocalDate depart, Integer voyageurs) {
        verifierDates(arrivee, depart);
        return evaluer(chercher(id), arrivee, depart, voyageurs);
    }

    @Transactional(readOnly = true)
    public List<PeriodeResponse> listerPeriodes(Long id) {
        chercher(id);
        return periodeRepository.findByAnnonceIdOrderByDateDebut(id).stream().map(PeriodeResponse::from).toList();
    }

    public PeriodeResponse ajouterPeriode(Long id, PeriodeRequest req) {
        Annonce a = chercher(id);
        verifierDates(req.dateDebut(), req.dateFin());
        if (req.statut() == StatutPeriode.RESERVEE) {
            throw new BadRequestException("Une période RESERVEE est créée uniquement par le service de réservation");
        }
        PeriodeDisponibilite p = new PeriodeDisponibilite();
        p.setAnnonce(a);
        p.setDateDebut(req.dateDebut());
        p.setDateFin(req.dateFin());
        p.setStatut(req.statut());
        return PeriodeResponse.from(periodeRepository.save(p));
    }

    public void supprimerPeriode(Long annonceId, Long periodeId) {
        PeriodeDisponibilite p = periodeRepository.findById(periodeId)
                .filter(x -> x.getAnnonce().getId().equals(annonceId))
                .orElseThrow(() -> new ResourceNotFoundException("Période introuvable : " + periodeId));
        if (p.getStatut() == StatutPeriode.RESERVEE) {
            throw new ConflictException("Période réservée : annulez d'abord la réservation");
        }
        periodeRepository.delete(p);
    }

    // Appelé par booking-service : réserve les dates (verrou pour éviter les doubles réservations)
    public PeriodeResponse reserver(Long annonceId, ReserverRequest req) {
        verifierDates(req.dateDebut(), req.dateFin());
        Annonce a = annonceRepository.findByIdForUpdate(annonceId)
                .orElseThrow(() -> new ResourceNotFoundException("Annonce introuvable : " + annonceId));
        DisponibiliteResponse d = evaluer(a, req.dateDebut(), req.dateFin(), null);
        if (!d.disponible()) {
            throw new ConflictException(d.raison());
        }
        PeriodeDisponibilite p = new PeriodeDisponibilite();
        p.setAnnonce(a);
        p.setDateDebut(req.dateDebut());
        p.setDateFin(req.dateFin());
        p.setStatut(StatutPeriode.RESERVEE);
        p.setReservationId(req.reservationId());
        return PeriodeResponse.from(periodeRepository.save(p));
    }

    // Appelé par booking-service lors d'une annulation ou d'une expiration (idempotent)
    public void liberer(Long annonceId, Long reservationId) {
        periodeRepository.deleteAll(periodeRepository.findByAnnonceIdAndReservationId(annonceId, reservationId));
    }

    // ------------------------------------------------------------------ tarifs

    @Transactional(readOnly = true)
    public List<TarifResponse> listerTarifs(Long id) {
        chercher(id);
        return tarifRepository.findByAnnonceIdOrderByDateDebut(id).stream().map(TarifResponse::from).toList();
    }

    public TarifResponse ajouterTarif(Long id, TarifRequest req) {
        Annonce a = chercher(id);
        verifierDates(req.dateDebut(), req.dateFin());
        TarifSaisonnier t = new TarifSaisonnier();
        t.setAnnonce(a);
        t.setDateDebut(req.dateDebut());
        t.setDateFin(req.dateFin());
        t.setPrixParNuit(req.prixParNuit());
        return TarifResponse.from(tarifRepository.save(t));
    }

    public void supprimerTarif(Long annonceId, Long tarifId) {
        TarifSaisonnier t = tarifRepository.findById(tarifId)
                .filter(x -> x.getAnnonce().getId().equals(annonceId))
                .orElseThrow(() -> new ResourceNotFoundException("Tarif introuvable : " + tarifId));
        tarifRepository.delete(t);
    }

    // ------------------------------------------------------------------ méthodes internes

    private Annonce chercher(Long id) {
        return annonceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Annonce introuvable : " + id));
    }

    private void copierDepuis(Annonce a, LogementDto logement) {
        a.setVille(logement.ville());
        a.setCapacite(logement.capacite());
        a.setPrixParNuit(logement.prixParNuit());
        a.getEquipements().clear();
        if (logement.equipements() != null) {
            logement.equipements().forEach(e -> a.getEquipements().add(e.nom()));
        }
    }

    private void verifierDates(LocalDate debut, LocalDate fin) {
        if (debut == null || fin == null || !fin.isAfter(debut)) {
            throw new BadRequestException("La date de fin doit être postérieure à la date de début");
        }
    }

    private boolean contientTous(Annonce a, List<String> demandes) {
        Set<String> disponibles = a.getEquipements().stream()
                .map(String::toLowerCase).collect(Collectors.toSet());
        return demandes.stream().map(e -> e.trim().toLowerCase()).allMatch(disponibles::contains);
    }

    /**
     * Une annonce est réservable sur [arrivee, depart[ si elle est publiée, si la capacité suffit,
     * si une période DISPONIBLE contient tout le séjour et si aucune période RESERVEE ou BLOQUEE ne le chevauche.
     */
    private DisponibiliteResponse evaluer(Annonce a, LocalDate arrivee, LocalDate depart, Integer voyageurs) {
        int nuits = (int) ChronoUnit.DAYS.between(arrivee, depart);
        if (a.getStatut() != StatutAnnonce.PUBLIEE) {
            return indisponible(a, nuits, "Annonce non publiée");
        }
        if (voyageurs != null && voyageurs > a.getCapacite()) {
            return indisponible(a, nuits, "Capacité dépassée (maximum " + a.getCapacite() + " voyageurs)");
        }
        boolean ouverte = periodeRepository
                .existsByAnnonceIdAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
                        a.getId(), StatutPeriode.DISPONIBLE, arrivee, depart);
        if (!ouverte) {
            return indisponible(a, nuits, "Dates non ouvertes à la location");
        }
        boolean occupee = periodeRepository
                .existsByAnnonceIdAndStatutInAndDateDebutLessThanAndDateFinGreaterThan(
                        a.getId(), List.of(StatutPeriode.RESERVEE, StatutPeriode.BLOQUEE), depart, arrivee);
        if (occupee) {
            return indisponible(a, nuits, "Dates déjà réservées ou bloquées");
        }
        return new DisponibiliteResponse(a.getId(), true, null, nuits,
                calculerPrix(a, arrivee, depart), a.getCapacite());
    }

    private DisponibiliteResponse indisponible(Annonce a, int nuits, String raison) {
        return new DisponibiliteResponse(a.getId(), false, raison, nuits, null, a.getCapacite());
    }

    // Somme du prix de chaque nuit : tarif saisonnier s'il existe, prix de base sinon
    private BigDecimal calculerPrix(Annonce a, LocalDate arrivee, LocalDate depart) {
        List<TarifSaisonnier> tarifs = tarifRepository.findByAnnonceIdOrderByDateDebut(a.getId());
        BigDecimal total = BigDecimal.ZERO;
        for (LocalDate nuit = arrivee; nuit.isBefore(depart); nuit = nuit.plusDays(1)) {
            final LocalDate jour = nuit;
            BigDecimal prix = tarifs.stream()
                    .filter(t -> !jour.isBefore(t.getDateDebut()) && jour.isBefore(t.getDateFin()))
                    .map(TarifSaisonnier::getPrixParNuit)
                    .findFirst()
                    .orElse(a.getPrixParNuit());
            total = total.add(prix);
        }
        return total;
    }
}
