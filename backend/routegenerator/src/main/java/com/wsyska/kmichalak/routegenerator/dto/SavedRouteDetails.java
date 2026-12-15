package com.wsyska.kmichalak.routegenerator.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import com.wsyska.kmichalak.routegenerator.entities.SavedRoute;

import java.time.Instant;

public record SavedRouteDetails(
        Long id,
        String name,
        String subprofile,
        double distanceKm,
        double startLat,
        double startLon,
        Long seed,
        @JsonRawValue String geometry,
        Instant createdAt) {

    public static SavedRouteDetails from(SavedRoute route) {
        return new SavedRouteDetails(route.getId(), route.getName(), route.getSubprofile(), route.getDistanceKm(),
                route.getStartLat(), route.getStartLon(), route.getSeed(), route.getGeometry(), route.getCreatedAt());
    }
}
