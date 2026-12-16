package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.GeoUtils;

public final class SearchBounds {

    private static final double METERS_PER_DEG = Math.toRadians(GeoUtils.EARTH_RADIUS_M);

    private final double centerLat;
    private final double centerLon;
    private final double cosLat;
    private final double radiusSq;

    private SearchBounds(double centerLat, double centerLon, double radiusM) {
        this.centerLat = centerLat;
        this.centerLon = centerLon;
        this.cosLat = Math.cos(Math.toRadians(centerLat));
        this.radiusSq = radiusM * radiusM;
    }

    public static SearchBounds circle(double lat, double lon, double radiusM) {
        if (!(radiusM > 0)) {
            throw new IllegalArgumentException("Promień musi być dodatni: " + radiusM);
        }
        return new SearchBounds(lat, lon, radiusM);
    }

    public boolean contains(double lat, double lon) {
        double dy = (lat - centerLat) * METERS_PER_DEG;
        double dx = (lon - centerLon) * METERS_PER_DEG * cosLat;
        return dx * dx + dy * dy <= radiusSq;
    }
}
