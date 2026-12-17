package com.vacances.property_service.controller;

import com.vacances.property_service.dto.EquipementRequest;
import com.vacances.property_service.dto.EquipementResponse;
import com.vacances.property_service.service.EquipementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/equipements")
@RequiredArgsConstructor
public class EquipementController {

    private final EquipementService service;

    @PostMapping
    public ResponseEntity<EquipementResponse> creer(@Valid @RequestBody EquipementRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(req));
    }

    @GetMapping
    public List<EquipementResponse> lister() {
        return service.lister();
    }

    @PutMapping("/{id}")
    public EquipementResponse modifier(@PathVariable Long id, @Valid @RequestBody EquipementRequest req) {
        return service.modifier(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
