package com.vacances.reviewservice.service;

import com.vacances.reviewservice.client.BookingClient;
import com.vacances.reviewservice.client.SejourDto;
import com.vacances.reviewservice.dto.AvisRequest;
import com.vacances.reviewservice.dto.AvisResponse;
import com.vacances.reviewservice.dto.AvisUpdateRequest;
import com.vacances.reviewservice.dto.MoyenneResponse;
import com.vacances.reviewservice.exception.ConflictException;
import com.vacances.reviewservice.exception.ForbiddenException;
import com.vacances.reviewservice.exception.ResourceNotFoundException;
import com.vacances.reviewservice.model.Avis;
import com.vacances.reviewservice.repository.AvisRepository;
import com.vacances.reviewservice.security.Acteur;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AvisService {

    private final AvisRepository repository;
    private final BookingClient bookingClient;

    /**
     * Règle RG7 : seul le client d'un séjour terminé peut laisser un avis, une seule fois par séjour.
     */
    public AvisResponse creer(AvisRequest req, Acteur acteur) {
        if (!acteur.estClient()) {
            throw new ForbiddenException("Seul un client peut déposer un avis");
        }
        SejourDto sejour = bookingClient.trouverSejour(req.sejourId());
        if (!sejour.clientId().equals(acteur.userId())) {
            throw new ForbiddenException("Ce séjour n'est pas le vôtre");
        }
        if (!"TERMINE".equals(sejour.statut())) {
            throw new ConflictException("Vous ne pouvez donner votre avis qu'une fois le séjour terminé");
        }
        if (repository.existsBySejourId(req.sejourId())) {
            throw new ConflictException("Un avis a déjà été déposé pour ce séjour");
        }
        Avis a = new Avis();
        a.setSejourId(sejour.id());
        a.setClientId(acteur.userId());
        a.setLogementId(sejour.logementId());
        a.setNote(req.note());
        a.setCommentaire(req.commentaire());
        a.setDateAvis(LocalDate.now());
        return AvisResponse.from(repository.save(a));
    }

    @Transactional(readOnly = true)
    public List<AvisResponse> lister(Long logementId) {
        List<Avis> avis = logementId != null
                ? repository.findByLogementIdOrderByIdDesc(logementId)
                : repository.findAllByOrderByIdDesc();
        return avis.stream().map(AvisResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AvisResponse trouver(Long id) {
        return AvisResponse.from(chercher(id));
    }

    @Transactional(readOnly = true)
    public MoyenneResponse moyenne(Long logementId) {
        List<Avis> avis = repository.findByLogementIdOrderByIdDesc(logementId);
        double moyenne = avis.stream().mapToInt(Avis::getNote).average().orElse(0);
        return new MoyenneResponse(logementId, Math.round(moyenne * 10) / 10.0, avis.size());
    }

    // Seul l'auteur de l'avis peut le modifier
    public AvisResponse modifier(Long id, AvisUpdateRequest req, Acteur acteur) {
        Avis a = chercher(id);
        if (!acteur.estClient() || !a.getClientId().equals(acteur.userId())) {
            throw new ForbiddenException("Vous ne pouvez modifier que vos propres avis");
        }
        a.setNote(req.note());
        a.setCommentaire(req.commentaire());
        return AvisResponse.from(repository.save(a));
    }

    // L'auteur supprime son avis ; l'administrateur peut modérer n'importe quel avis
    public void supprimer(Long id, Acteur acteur) {
        Avis a = chercher(id);
        boolean admin = "ADMIN".equals(acteur.role());
        boolean auteur = acteur.estClient() && a.getClientId().equals(acteur.userId());
        if (!admin && !auteur) {
            throw new ForbiddenException("Vous ne pouvez supprimer que vos propres avis");
        }
        repository.delete(a);
    }

    private Avis chercher(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Avis introuvable : " + id));
    }
}
