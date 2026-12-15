package com.wsyska.kmichalak.routegenerator.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

public record SaveRouteRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank String subprofile,
        @NotNull @Positive Double distanceKm,
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double startLat,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double startLon,
        Long seed,
        @NotNull JsonNode geometry) {
}
