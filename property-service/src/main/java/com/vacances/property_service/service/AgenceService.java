package com.vacances.property_service.service;

import com.vacances.property_service.dto.AgenceRequest;
import com.vacances.property_service.dto.AgenceResponse;
import com.vacances.property_service.exception.ResourceNotFoundException;
import com.vacances.property_service.model.Agence;
import com.vacances.property_service.repository.AgenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AgenceService {

    private final AgenceRepository repository;

    public AgenceResponse creer(AgenceRequest req) {
        Agence a = new Agence();
        appliquer(a, req);
        return AgenceResponse.from(repository.save(a));
    }

    public List<AgenceResponse> lister() {
        return repository.findAll().stream().map(AgenceResponse::from).toList();
    }

    public AgenceResponse trouver(Long id) {
        return AgenceResponse.from(chercher(id));
    }

    public AgenceResponse modifier(Long id, AgenceRequest req) {
        Agence a = chercher(id);
        appliquer(a, req);
        return AgenceResponse.from(repository.save(a));
    }

    public void supprimer(Long id) {
        repository.delete(chercher(id));
    }

    private Agence chercher(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Agence introuvable : " + id));
    }

    private void appliquer(Agence a, AgenceRequest req) {
        a.setNom(req.nom());
        a.setVille(req.ville());
        a.setTelephone(req.telephone());
        a.setEmail(req.email());
    }
}
