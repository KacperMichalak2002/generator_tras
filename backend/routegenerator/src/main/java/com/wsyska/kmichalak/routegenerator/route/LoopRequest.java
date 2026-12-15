package com.wsyska.kmichalak.routegenerator.route;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record LoopRequest(
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double lon,
        @NotBlank String subprofile,
        @NotNull @Positive @DecimalMax("500") Double distanceKm,
        @Min(0) @Max(100) Integer curviness,
        Boolean avoidMainRoads,
        Long seed) {
}
