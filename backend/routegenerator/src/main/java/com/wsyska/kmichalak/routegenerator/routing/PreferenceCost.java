package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.Graph;

import java.util.Arrays;
import java.util.Set;

public final class PreferenceCost {

    public record Preferences(double curviness, boolean avoidMainRoads) {

        public Preferences {
            if (!(curviness >= 0 && curviness <= 1)) {
                throw new IllegalArgumentException("Krętość musi być w przedziale [0, 1]: " + curviness);
            }
        }

        public static Preferences neutral() {
            return new Preferences(0.5, false);
        }
    }

    static final double CURVY_DEG_PER_KM = 300;
    static final double CURVINESS_STRENGTH = 0.6;
    static final double ROAD_CLASS_STRENGTH = 0.3;
    static final double MAIN_ROAD_PENALTY = 2.5;

    private static final Set<String> MAIN_ROADS = Set.of(
            "motorway", "motorway_link", "trunk", "trunk_link",
            "primary", "primary_link", "secondary", "secondary_link");

    private static final Set<String> MAJOR_ROADS = Set.of(
            "motorway", "motorway_link", "trunk", "trunk_link",
            "primary", "primary_link", "secondary", "secondary_link", "tertiary", "tertiary_link");

    private PreferenceCost() {
    }

    public static EdgeCost wrap(Graph graph, EdgeCost base, CurvatureIndex curvature, Preferences preferences) {
        double w = 2 * preferences.curviness() - 1;
        int attributes = graph.attributeCount();
        double[] classFactor = new double[attributes];
        for (int a = 0; a < attributes; a++) {
            String highway = graph.attributeTags(a).get("highway");
            double f = 1;
            if (highway != null && MAJOR_ROADS.contains(highway)) {
                f *= 1 + ROAD_CLASS_STRENGTH * w;
            }
            if (preferences.avoidMainRoads() && highway != null && MAIN_ROADS.contains(highway)) {
                f *= MAIN_ROAD_PENALTY;
            }
            classFactor[a] = f;
        }
        double minClassFactor = Arrays.stream(classFactor).min().orElse(1);
        double min = base.minCostPerMeter() * Math.min(1, minClassFactor) * (1 - CURVINESS_STRENGTH * Math.abs(w));
        return EdgeCost.withMinCostPerMeter((g, e) -> {
            double c = base.cost(g, e);
            if (EdgeCost.isForbidden(c)) {
                return c;
            }
            return c * classFactor[g.edgeAttributes(e)] * curvinessFactor(w, curvature.degreesPerKm(g.edgeSegment(e)));
        }, min);
    }

    static double curvinessFactor(double w, double degreesPerKm) {
        double curvy = Math.min(1, degreesPerKm / CURVY_DEG_PER_KM);
        return 1 + CURVINESS_STRENGTH * w * (1 - 2 * curvy);
    }
}
