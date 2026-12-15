package com.wsyska.kmichalak.routegenerator.dto;

import java.time.Instant;

public record SavedRouteSummary(Long id, String name, String subprofile, double distanceKm, Instant createdAt) {
}
