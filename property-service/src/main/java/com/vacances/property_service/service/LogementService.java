package com.vacances.property_service.service;

import com.vacances.property_service.dto.LogementRequest;
import com.vacances.property_service.dto.LogementResponse;
import com.vacances.property_service.exception.ResourceNotFoundException;
import com.vacances.property_service.model.Agence;
import com.vacances.property_service.model.Equipement;
import com.vacances.property_service.model.Logement;
import com.vacances.property_service.model.Photo;
import com.vacances.property_service.model.Proprietaire;
import com.vacances.property_service.repository.AgenceRepository;
import com.vacances.property_service.repository.EquipementRepository;
import com.vacances.property_service.repository.LogementRepository;
import com.vacances.property_service.repository.ProprietaireRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class LogementService {

    private final LogementRepository logementRepository;
    private final AgenceRepository agenceRepository;
    private final ProprietaireRepository proprietaireRepository;
    private final EquipementRepository equipementRepository;

    public LogementResponse creer(LogementRequest req) {
        Logement l = new Logement();
        appliquer(l, req);
        return LogementResponse.from(logementRepository.save(l));
    }

    @Transactional(readOnly = true)
    public List<LogementResponse> lister(Long proprietaireId, Long agenceId) {
        List<Logement> logements;
        if (proprietaireId != null) {
            logements = logementRepository.findByProprietaireId(proprietaireId);
        } else if (agenceId != null) {
            logements = logementRepository.findByAgenceId(agenceId);
        } else {
            logements = logementRepository.findAll();
        }
        return logements.stream().map(LogementResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public LogementResponse trouver(Long id) {
        return LogementResponse.from(chercher(id));
    }

    public LogementResponse modifier(Long id, LogementRequest req) {
        Logement l = chercher(id);
        appliquer(l, req);
        return LogementResponse.from(logementRepository.save(l));
    }

    public LogementResponse changerStatut(Long id, boolean actif) {
        Logement l = chercher(id);
        l.setActif(actif);
        return LogementResponse.from(logementRepository.save(l));
    }

    public void supprimer(Long id) {
        logementRepository.delete(chercher(id));
    }

    public LogementResponse ajouterPhoto(Long id, String url) {
        Logement l = chercher(id);
        Photo p = new Photo();
        p.setUrl(url);
        p.setLogement(l);
        l.getPhotos().add(p);
        return LogementResponse.from(logementRepository.save(l));
    }

    public LogementResponse supprimerPhoto(Long id, Long photoId) {
        Logement l = chercher(id);
        boolean retiree = l.getPhotos().removeIf(p -> p.getId().equals(photoId));
        if (!retiree) {
            throw new ResourceNotFoundException("Photo introuvable : " + photoId);
        }
        return LogementResponse.from(logementRepository.save(l));
    }

    private Logement chercher(Long id) {
        return logementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Logement introuvable : " + id));
    }

    private void appliquer(Logement l, LogementRequest req) {
        Agence agence = agenceRepository.findById(req.agenceId())
                .orElseThrow(() -> new ResourceNotFoundException("Agence introuvable : " + req.agenceId()));
        Proprietaire proprietaire = proprietaireRepository.findById(req.proprietaireId())
                .orElseThrow(() -> new ResourceNotFoundException("Propriétaire introuvable : " + req.proprietaireId()));

        Set<Long> ids = req.equipementIds() == null ? Set.of() : req.equipementIds();
        List<Equipement> equipements = equipementRepository.findAllById(ids);
        if (equipements.size() != ids.size()) {
            throw new ResourceNotFoundException("Un ou plusieurs équipements sont introuvables");
        }

        l.setNom(req.nom());
        l.setAdresse(req.adresse());
        l.setVille(req.ville());
        l.setCapacite(req.capacite());
        l.setNombreChambres(req.nombreChambres());
        l.setPrixParNuit(req.prixParNuit());
        l.setDescription(req.description());
        l.setType(req.type());
        l.setAgence(agence);
        l.setProprietaire(proprietaire);
        l.setEquipements(new HashSet<>(equipements));
    }
}
