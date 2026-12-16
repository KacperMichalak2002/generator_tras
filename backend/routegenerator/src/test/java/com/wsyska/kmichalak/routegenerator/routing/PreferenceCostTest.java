package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.CsrGraph;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreferenceCostTest {

    private CsrGraph graph;
    private CurvatureIndex curvature;
    private int straightEdge;
    private int curvyEdge;
    private int mainEdge;

    @BeforeEach
    void setUp() {
        graph = CurvyGrid.build();
        curvature = CurvatureIndex.build(graph);
        straightEdge = edgeWith("residential");
        curvyEdge = edgeWith("unclassified");
        mainEdge = edgeWith("secondary");
    }

    @Test
    void curvatureSeparatesWavyFromStraightRoads() {
        assertEquals(0, curvature.degreesPerKm(graph.edgeSegment(straightEdge)), 1e-6);
        assertTrue(curvature.degreesPerKm(graph.edgeSegment(curvyEdge)) > PreferenceCost.CURVY_DEG_PER_KM,
                "krętość falistej drogi: " + curvature.degreesPerKm(graph.edgeSegment(curvyEdge)));
    }

    @Test
    void neutralPreferencesKeepTheProfileCost() {
        EdgeCost cost = PreferenceCost.wrap(graph, EdgeCost.DISTANCE, curvature, PreferenceCost.Preferences.neutral());

        for (int e : new int[] {straightEdge, curvyEdge, mainEdge}) {
            assertEquals(graph.edgeLength(e), cost.cost(graph, e), 1e-9);
        }
    }

    @Test
    void manyTurnsMakesCurvyRoadsCheaperPerMetre() {
        EdgeCost cost = PreferenceCost.wrap(graph, EdgeCost.DISTANCE, curvature,
                new PreferenceCost.Preferences(1.0, false));

        assertTrue(perMetre(cost, curvyEdge) < 0.5);
        assertTrue(perMetre(cost, straightEdge) > 1.5);
        assertTrue(perMetre(cost, mainEdge) > perMetre(cost, straightEdge), "droga wyższej klasy drożeje");
    }

    @Test
    void fewTurnsMakesStraightRoadsCheaperPerMetre() {
        EdgeCost cost = PreferenceCost.wrap(graph, EdgeCost.DISTANCE, curvature,
                new PreferenceCost.Preferences(0.0, false));

        assertTrue(perMetre(cost, straightEdge) < 0.5);
        assertTrue(perMetre(cost, curvyEdge) > 1.5);
        assertTrue(perMetre(cost, mainEdge) < perMetre(cost, straightEdge), "droga wyższej klasy tanieje");
    }

    @Test
    void avoidingMainRoadsPenalisesOnlyMainRoads() {
        EdgeCost cost = PreferenceCost.wrap(graph, EdgeCost.DISTANCE, curvature,
                new PreferenceCost.Preferences(0.5, true));

        assertEquals(PreferenceCost.MAIN_ROAD_PENALTY, perMetre(cost, mainEdge), 1e-9);
        assertEquals(1.0, perMetre(cost, straightEdge), 1e-9);
    }

    @Test
    void forbiddenEdgesStayForbidden() {
        EdgeCost nothingAllowed = (g, e) -> Double.POSITIVE_INFINITY;
        EdgeCost cost = PreferenceCost.wrap(graph, nothingAllowed, curvature,
                new PreferenceCost.Preferences(1.0, true));

        assertTrue(EdgeCost.isForbidden(cost.cost(graph, curvyEdge)));
        assertTrue(EdgeCost.isForbidden(cost.cost(graph, mainEdge)));
    }

    @Test
    void curvinessOutsideRangeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PreferenceCost.Preferences(1.5, false));
        assertThrows(IllegalArgumentException.class, () -> new PreferenceCost.Preferences(Double.NaN, false));
    }

    @Test
    void surfaceComesFromTagsOrRoadClass() {
        assertEquals(Surface.PAVED, Surface.of(Map.of("highway", "residential", "surface", "asphalt")));
        assertEquals(Surface.UNPAVED, Surface.of(Map.of("highway", "residential", "surface", "gravel")));
        assertEquals(Surface.PAVED, Surface.of(Map.of("highway", "secondary")));
        assertEquals(Surface.UNPAVED, Surface.of(Map.of("highway", "track")));
        assertEquals(Surface.PAVED, Surface.of(Map.of("highway", "track", "tracktype", "grade1")));
        assertEquals(Surface.UNKNOWN, Surface.of(Map.of("highway", "residential")));
        assertEquals(Surface.UNKNOWN, Surface.of(Map.of("highway", "path", "surface", "something_odd")));
    }

    private double perMetre(EdgeCost cost, int edge) {
        return cost.cost(graph, edge) / graph.edgeLength(edge);
    }

    private int edgeWith(String highway) {
        for (int e = 0; e < graph.edgeCount(); e++) {
            if (highway.equals(graph.edgeTag(e, "highway"))) {
                return e;
            }
        }
        throw new IllegalStateException("Brak krawędzi " + highway);
    }
}
