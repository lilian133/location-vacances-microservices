package com.vacances.property_service.dto;

import com.vacances.property_service.model.Photo;

public record PhotoResponse(Long id, String url) {

    public static PhotoResponse from(Photo p) {
        return new PhotoResponse(p.getId(), p.getUrl());
    }
}
