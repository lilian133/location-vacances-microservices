package com.vacances.reviewservice.dto;

import com.vacances.reviewservice.model.Avis;

import java.time.LocalDate;

// L'identité de l'auteur n'est volontairement pas exposée publiquement
public record AvisResponse(Long id, Long logementId, int note, String commentaire, LocalDate dateAvis) {

    public static AvisResponse from(Avis a) {
        return new AvisResponse(a.getId(), a.getLogementId(), a.getNote(), a.getCommentaire(), a.getDateAvis());
    }
}
