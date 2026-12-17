package com.vacances.reviewservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SejourDto(Long id, Long clientId, Long logementId, String statut) {
}
