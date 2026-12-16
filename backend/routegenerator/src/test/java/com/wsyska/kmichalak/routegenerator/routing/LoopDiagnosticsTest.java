package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.CsrGraph;
import com.wsyska.kmichalak.routegenerator.graph.GeoUtils;
import com.wsyska.kmichalak.routegenerator.graph.GraphBuilder;
import com.wsyska.kmichalak.routegenerator.graph.SpatialIndex;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoopDiagnosticsTest {

    private static final double STEP_LAT = 0.00135;
    private static final double STEP_LON = 0.00213;

    @Test
    void startInSmallClosedAreaIsIsolated() {
        GraphBuilder b = new GraphBuilder();
        int open = b.attributes(Map.of("highway", "residential"));
        int gate = b.attributes(Map.of("highway", "service", "access", "private"));
        grid(b, 12, 50.80, 20.55, open);
        int yard = b.addNode(50.80 - 0.003, 20.55);
        int yardEnd = b.addNode(50.80 - 0.003, 20.554);
        CsrGraph nodes = b.build();
        road(b, nodes, yard, yardEnd, open);
        road(b, nodes, yard, 0, gate);
        CsrGraph g = b.build();
        EdgeCost noPrivate = (graph, e) -> "private".equals(graph.edgeTag(e, "access"))
                ? Double.POSITIVE_INFINITY : graph.edgeLength(e);

        LoopDiagnostics.Diagnosis d = new LoopDiagnostics(g).diagnose(yard, 10_000, noPrivate);

        assertEquals(LoopDiagnostics.Reason.START_ISOLATED, d.reason());
        assertEquals(0.28, d.reachableKm(), 0.02);
        assertEquals(10, d.distanceKm(), 1e-9);
    }

    @Test
    void smallNetworkSuggestsShorterLoop() {
        GraphBuilder b = new GraphBuilder();
        grid(b, 10, 50.80, 20.55, b.attributes(Map.of("highway", "residential")));
        CsrGraph g = b.build();

        LoopDiagnostics.Diagnosis d = new LoopDiagnostics(g).diagnose(55, 25_000, EdgeCost.DISTANCE);

        assertEquals(LoopDiagnostics.Reason.NETWORK_TOO_SMALL, d.reason());
        assertEquals(27.0, d.reachableKm(), 1.0);
        assertTrue(d.suggestedMaxKm() >= 10 && d.suggestedMaxKm() <= Math.floor(d.reachableKm() / 1.5),
                "sugestia " + d.suggestedMaxKm());
    }

    @Test
    void denseButSmallAreaIsTooSmallForALongLoop() {
        CsrGraph g = CurvyGrid.build();

        LoopDiagnostics.Diagnosis d = new LoopDiagnostics(g).diagnose(CurvyGrid.center(), 150_000, EdgeCost.DISTANCE);

        assertEquals(LoopDiagnostics.Reason.AREA_TOO_SMALL, d.reason());
        assertTrue(d.reachKm() < 4, "zasięg " + d.reachKm());
        assertTrue(d.suggestedMaxKm() >= 20 && d.suggestedMaxKm() < 60, "sugestia " + d.suggestedMaxKm());
    }

    @Test
    void largeNetworkIsNotBlamed() {
        CsrGraph g = CurvyGrid.build();

        LoopDiagnostics.Diagnosis d = new LoopDiagnostics(g).diagnose(CurvyGrid.center(), 6000, EdgeCost.DISTANCE);

        assertEquals(LoopDiagnostics.Reason.UNKNOWN, d.reason());
        assertTrue(d.reachableKm() >= 12, "przeszukanie kończy się po zebraniu dwukrotności dystansu");
    }

    @Test
    void plannerFindsNothingWhereDiagnosisSaysIsolated() {
        GraphBuilder b = new GraphBuilder();
        int open = b.attributes(Map.of("highway", "residential"));
        int a = b.addNode(50.80, 20.55);
        int c = b.addNode(50.801, 20.551);
        CsrGraph nodes = b.build();
        road(b, nodes, a, c, open);
        CsrGraph g = b.build();
        LoopPlanner planner = new LoopPlanner(g,
                new LoopGenerator(g, SpatialIndex.build(g, 200), LoopGenerator.Options.defaults()),
                CurvatureIndex.build(g), TurnCounter.defaults(), LoopPlanner.Options.defaults());

        List<LoopPlanner.Variant> variants = planner.plan(new LoopPlanner.Request(a, 8000, EdgeCost.DISTANCE,
                PreferenceCost.Preferences.neutral(), 20, 1));

        assertTrue(variants.isEmpty());
        assertEquals(LoopDiagnostics.Reason.START_ISOLATED,
                new LoopDiagnostics(g).diagnose(a, 8000, EdgeCost.DISTANCE).reason());
    }

    @Test
    void warningsGoIntoTheFeatureCollection() {
        String withWarning = GeoJson.featureCollection(List.of(), List.of("Za \"krótka\" trasa"));
        String without = GeoJson.featureCollection(List.of(), List.of());

        assertEquals("{\"type\":\"FeatureCollection\",\"warnings\":[\"Za \\\"krótka\\\" trasa\"],\"features\":[]}",
                withWarning);
        assertEquals("{\"type\":\"FeatureCollection\",\"features\":[]}", without);
    }

    private static void grid(GraphBuilder b, int n, double lat0, double lon0, int attr) {
        int first = b.nodeCount();
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                b.addNode(lat0 + r * STEP_LAT, lon0 + c * STEP_LON);
            }
        }
        CsrGraph nodes = b.build();
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                int v = first + r * n + c;
                if (c + 1 < n) {
                    road(b, nodes, v, v + 1, attr);
                }
                if (r + 1 < n) {
                    road(b, nodes, v, v + n, attr);
                }
            }
        }
    }

    private static void road(GraphBuilder b, CsrGraph nodes, int u, int v, int attr) {
        double len = GeoUtils.haversineMeters(nodes.lat(u), nodes.lon(u), nodes.lat(v), nodes.lon(v));
        b.addWaySegment(u, v, len, attr, -1, new float[0], new float[0], 0);
    }
}
