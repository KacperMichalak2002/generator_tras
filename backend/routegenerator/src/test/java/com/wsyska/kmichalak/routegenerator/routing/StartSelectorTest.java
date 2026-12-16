package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.CsrGraph;
import com.wsyska.kmichalak.routegenerator.graph.GeoUtils;
import com.wsyska.kmichalak.routegenerator.graph.GraphBuilder;
import com.wsyska.kmichalak.routegenerator.graph.SpatialIndex;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StartSelectorTest {

    private static final int N = 12;
    private static final double STEP_LAT = 0.00135;
    private static final double STEP_LON = 0.00213;
    private static final EdgeCost NO_PRIVATE = (graph, e) -> "private".equals(graph.edgeTag(e, "access"))
            ? Double.POSITIVE_INFINITY : graph.edgeLength(e);

    private CsrGraph graph;
    private StartSelector selector;
    private int yard;
    private int yardEnd;

    @BeforeEach
    void setUp() {
        GraphBuilder b = new GraphBuilder();
        int open = b.attributes(Map.of("highway", "residential"));
        int gate = b.attributes(Map.of("highway", "service", "access", "private"));
        for (int r = 0; r < N; r++) {
            for (int c = 0; c < N; c++) {
                b.addNode(50.80 + r * STEP_LAT, 20.55 + c * STEP_LON);
            }
        }
        yard = b.addNode(50.80 - 0.0012, 20.55 + 5 * STEP_LON);
        yardEnd = b.addNode(50.80 - 0.0018, 20.55 + 5 * STEP_LON + 0.002);
        CsrGraph nodes = b.build();
        for (int r = 0; r < N; r++) {
            for (int c = 0; c < N; c++) {
                int v = r * N + c;
                if (c + 1 < N) {
                    road(b, nodes, v, v + 1, open);
                }
                if (r + 1 < N) {
                    road(b, nodes, v, v + N, open);
                }
            }
        }
        road(b, nodes, yard, yardEnd, open);
        road(b, nodes, yard, 5, gate);
        graph = b.build();
        selector = new StartSelector(graph, SpatialIndex.build(graph, 100));
    }

    @Test
    void movesFromClosedYardToTheConnectedRoad() {
        StartSelector.Start start = selector.select(graph.lat(yard), graph.lon(yard), 500, 10_000, NO_PRIVATE)
                .orElseThrow();

        assertEquals(5, start.node());
        assertTrue(start.movedPastNearest());
        assertEquals(GeoUtils.haversineMeters(graph.lat(yard), graph.lon(yard), graph.lat(5), graph.lon(5)),
                start.offsetM(), 1e-6);
    }

    @Test
    void keepsTheNearestRoadWhenItIsConnected() {
        StartSelector.Start start = selector.select(graph.lat(40) + 0.0001, graph.lon(40), 500, 10_000, NO_PRIVATE)
                .orElseThrow();

        assertEquals(40, start.node());
        assertFalse(start.movedPastNearest());
    }

    @Test
    void keepsTheNearestRoadWhenNothingBetterIsInRange() {
        StartSelector.Start start = selector.select(graph.lat(yard), graph.lon(yard), 100, 10_000, NO_PRIVATE)
                .orElseThrow();

        assertEquals(yard, start.node());
        assertFalse(start.movedPastNearest());
    }

    @Test
    void shortLoopFitsInsideTheYard() {
        StartSelector.Start start = selector.select(graph.lat(yard), graph.lon(yard), 500, 300, NO_PRIVATE)
                .orElseThrow();

        assertEquals(yard, start.node());
    }

    @Test
    void noUsableRoadInRange() {
        assertEquals(Optional.empty(), selector.select(51.5, 21.5, 500, 10_000, NO_PRIVATE));
    }

    @Test
    void radiusSearchReturnsNodesByDistance() {
        SpatialIndex index = SpatialIndex.build(graph, 100);

        int[] nodes = index.withinRadius(graph.lat(40), graph.lon(40), 200, v -> true);

        assertEquals(40, nodes[0]);
        assertEquals(5, nodes.length);
        for (int i = 1; i < nodes.length; i++) {
            assertTrue(distance(40, nodes[i - 1]) <= distance(40, nodes[i]));
        }
    }

    private double distance(int a, int b) {
        return GeoUtils.haversineMeters(graph.lat(a), graph.lon(a), graph.lat(b), graph.lon(b));
    }

    private static void road(GraphBuilder b, CsrGraph nodes, int u, int v, int attr) {
        double len = GeoUtils.haversineMeters(nodes.lat(u), nodes.lon(u), nodes.lat(v), nodes.lon(v));
        b.addWaySegment(u, v, len, attr, -1, new float[0], new float[0], 0);
    }
}
