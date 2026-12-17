package com.vacances.bookingservice.controller;

import com.vacances.bookingservice.dto.SejourResponse;
import com.vacances.bookingservice.security.Acteur;
import com.vacances.bookingservice.service.SejourService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sejours")
@RequiredArgsConstructor
public class SejourController {

    private final SejourService service;

    @GetMapping
    public List<SejourResponse> lister(
            @RequestParam(required = false) Long clientId,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.lister(Acteur.de(userId, role), clientId);
    }

    @GetMapping("/{id}")
    public SejourResponse trouver(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.trouver(id, Acteur.de(userId, role));
    }

    @PostMapping("/{id}/check-in")
    public SejourResponse checkIn(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.checkIn(id, Acteur.de(userId, role));
    }

    @PostMapping("/{id}/check-out")
    public SejourResponse checkOut(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.checkOut(id, Acteur.de(userId, role));
    }
}
