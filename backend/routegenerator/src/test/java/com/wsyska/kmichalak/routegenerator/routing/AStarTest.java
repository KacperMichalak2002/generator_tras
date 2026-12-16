package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.CsrGraph;
import com.wsyska.kmichalak.routegenerator.graph.GeoUtils;
import com.wsyska.kmichalak.routegenerator.graph.Graph;
import com.wsyska.kmichalak.routegenerator.graph.GraphBuilder;
import com.wsyska.kmichalak.routegenerator.profile.Profile;
import com.wsyska.kmichalak.routegenerator.profile.ProfileCost;
import com.wsyska.kmichalak.routegenerator.profile.ProfileReader;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AStarTest {

    @Test
    void findsTheSameCostAsDijkstraOnRandomGraphs() {
        SplittableRandom random = new SplittableRandom(77);
        for (int round = 0; round < 30; round++) {
            CsrGraph g = randomGraph(random, 60 + random.nextInt(300), round % 3 == 0);
            List<EdgeCost> costs = List.of(
                    EdgeCost.DISTANCE,
                    EdgeCost.withMinCostPerMeter((graph, e) -> graph.edgeSegment(e) % 7 == 0
                            ? Double.POSITIVE_INFINITY
                            : graph.edgeLength(e) * (0.5 + graph.edgeSegment(e) % 4), 0.5),
                    (graph, e) -> graph.edgeLength(e) * (1 + graph.edgeSegment(e) % 3));
            Dijkstra dijkstra = new Dijkstra(g);
            AStar astar = new AStar(g);
            for (EdgeCost cost : costs) {
                for (int q = 0; q < 15; q++) {
                    int s = random.nextInt(g.nodeCount());
                    int t = random.nextInt(g.nodeCount());
                    Optional<PathResult> expected = dijkstra.route(s, t, cost);
                    Optional<PathResult> actual = astar.route(s, t, cost);

                    assertEquals(expected.isPresent(), actual.isPresent(), "runda " + round + ": " + s + "→" + t);
                    if (expected.isPresent()) {
                        assertEquals(expected.get().cost(), actual.get().cost(), 1e-6, "runda " + round);
                        assertConnected(g, actual.get(), s, t);
                    }
                }
            }
        }
    }

    @Test
    void respectsSearchBounds() {
        CsrGraph g = randomGraph(new SplittableRandom(3), 400, false);
        AStar astar = new AStar(g);
        Dijkstra dijkstra = new Dijkstra(g);
        SearchBounds bounds = SearchBounds.circle(g.lat(0), g.lon(0), 4000);
        for (int t = 1; t < g.nodeCount(); t++) {
            Optional<PathResult> expected = dijkstra.route(0, t, EdgeCost.DISTANCE, bounds);
            Optional<PathResult> actual = astar.route(0, t, EdgeCost.DISTANCE, bounds);
            assertEquals(expected.map(PathResult::cost), actual.map(PathResult::cost));
        }
    }

    @Test
    void sourceEqualsTargetGivesEmptyPath() {
        CsrGraph g = randomGraph(new SplittableRandom(1), 50, false);

        PathResult path = new AStar(g).route(7, 7, EdgeCost.DISTANCE).orElseThrow();

        assertEquals(0, path.edges().length);
        assertEquals(0, path.cost());
    }

    @Test
    void rejectsUnknownNodes() {
        CsrGraph g = randomGraph(new SplittableRandom(1), 50, false);

        assertThrows(IndexOutOfBoundsException.class, () -> new AStar(g).route(0, g.nodeCount(), EdgeCost.DISTANCE));
    }

    @Test
    void declaredMinimumCostsAreTrueLowerBounds() {
        CsrGraph g = CurvyGrid.build();
        CurvatureIndex curvature = CurvatureIndex.build(g);
        for (String id : List.of("bike_road", "gravel", "mtb", "moto_road", "moto_offroad")) {
            Profile profile = ProfileReader.readResource("profiles/" + id + ".yaml");
            EdgeCost base = ProfileCost.of(profile, g);
            assertLowerBound(g, base, id);
            for (double curviness : new double[] {0, 0.3, 0.5, 1}) {
                for (boolean avoidMain : new boolean[] {false, true}) {
                    EdgeCost wrapped = PreferenceCost.wrap(g, base, curvature,
                            new PreferenceCost.Preferences(curviness, avoidMain));
                    assertLowerBound(g, wrapped, id + " " + curviness + " " + avoidMain);
                }
            }
        }
    }

    private static void assertLowerBound(Graph g, EdgeCost cost, String label) {
        assertTrue(cost.minCostPerMeter() > 0, label + ": brak dolnego ograniczenia");
        for (int e = 0; e < g.edgeCount(); e++) {
            double c = cost.cost(g, e);
            if (!EdgeCost.isForbidden(c)) {
                assertTrue(c >= cost.minCostPerMeter() * g.edgeLength(e) - 1e-9, label + ", krawędź " + e);
            }
        }
    }

    private static void assertConnected(Graph g, PathResult p, int s, int t) {
        int[] nodes = p.nodes();
        assertEquals(s, nodes[0]);
        assertEquals(t, nodes[nodes.length - 1]);
        for (int i = 0; i < p.edges().length; i++) {
            assertEquals(nodes[i], g.edgeSource(p.edges()[i]));
            assertEquals(nodes[i + 1], g.edgeTarget(p.edges()[i]));
        }
    }

    private static CsrGraph randomGraph(SplittableRandom random, int n, boolean shortcuts) {
        GraphBuilder b = new GraphBuilder();
        for (int i = 0; i < n; i++) {
            b.addNode(50.80 + random.nextDouble(0.1), 20.55 + random.nextDouble(0.15));
        }
        CsrGraph nodes = b.build();
        int attr = b.attributes(Map.of("highway", "residential"));
        for (int i = 0; i < n * 3; i++) {
            int u = random.nextInt(n);
            int v = random.nextInt(n);
            if (u == v) {
                continue;
            }
            double straight = GeoUtils.haversineMeters(nodes.lat(u), nodes.lon(u), nodes.lat(v), nodes.lon(v));
            double factor = shortcuts && random.nextInt(10) == 0 ? 0.3 : 1 + random.nextDouble(0.5);
            b.addWaySegment(u, v, straight * factor, attr, -1, new float[0], new float[0], 0);
        }
        return b.build();
    }
}
