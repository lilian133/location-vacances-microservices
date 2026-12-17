package com.vacances.property_service.service;

import com.vacances.property_service.dto.EquipementRequest;
import com.vacances.property_service.dto.EquipementResponse;
import com.vacances.property_service.exception.ConflictException;
import com.vacances.property_service.exception.ResourceNotFoundException;
import com.vacances.property_service.model.Equipement;
import com.vacances.property_service.repository.EquipementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EquipementService {

    private final EquipementRepository repository;

    public EquipementResponse creer(EquipementRequest req) {
        if (repository.existsByNom(req.nom())) {
            throw new ConflictException("Équipement déjà existant : " + req.nom());
        }
        Equipement e = new Equipement();
        e.setNom(req.nom());
        return EquipementResponse.from(repository.save(e));
    }

    public List<EquipementResponse> lister() {
        return repository.findAll().stream().map(EquipementResponse::from).toList();
    }

    public EquipementResponse modifier(Long id, EquipementRequest req) {
        Equipement e = chercher(id);
        if (!e.getNom().equals(req.nom()) && repository.existsByNom(req.nom())) {
            throw new ConflictException("Équipement déjà existant : " + req.nom());
        }
        e.setNom(req.nom());
        return EquipementResponse.from(repository.save(e));
    }

    public void supprimer(Long id) {
        repository.delete(chercher(id));
    }

    private Equipement chercher(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Équipement introuvable : " + id));
    }
}
