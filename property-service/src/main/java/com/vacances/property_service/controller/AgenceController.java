package com.vacances.property_service.controller;

import com.vacances.property_service.dto.AgenceRequest;
import com.vacances.property_service.dto.AgenceResponse;
import com.vacances.property_service.service.AgenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/agences")
@RequiredArgsConstructor
public class AgenceController {

    private final AgenceService service;

    @PostMapping
    public ResponseEntity<AgenceResponse> creer(@Valid @RequestBody AgenceRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(req));
    }

    @GetMapping
    public List<AgenceResponse> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    public AgenceResponse trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @PutMapping("/{id}")
    public AgenceResponse modifier(@PathVariable Long id, @Valid @RequestBody AgenceRequest req) {
        return service.modifier(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
