package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.CsrGraph;
import com.wsyska.kmichalak.routegenerator.graph.SpatialIndex;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoopPlannerTest {

    private CsrGraph graph;
    private LoopPlanner planner;

    @BeforeEach
    void setUp() {
        graph = CurvyGrid.build();
        LoopGenerator generator = new LoopGenerator(graph, SpatialIndex.build(graph, 200),
                LoopGenerator.Options.defaults());
        planner = new LoopPlanner(graph, generator, CurvatureIndex.build(graph), TurnCounter.defaults(),
                LoopPlanner.Options.defaults());
    }

    @Test
    void returnsThreeLoopsWithMetrics() {
        List<LoopPlanner.Variant> variants = planner.plan(request(0.5, 7));

        assertEquals(3, variants.size());
        for (LoopPlanner.Variant v : variants) {
            RouteMetrics m = v.metrics();
            assertEquals(v.loop().lengthM(), m.lengthM(), 1e-6);
            assertEquals(m.lengthM() / 1000 / 20 * 60, m.durationMin(), 1e-6);
            assertEquals(1.0, m.pavedShare() + m.unpavedShare() + m.unknownSurfaceShare(), 1e-9);
            assertTrue(Math.abs(v.loop().deviation()) <= 0.10, "odchyłka " + v.loop().deviation());
        }
    }

    @Test
    void sameSeedGivesSameVariants() {
        List<LoopPlanner.Variant> a = planner.plan(request(0.8, 11));
        List<LoopPlanner.Variant> b = planner.plan(request(0.8, 11));

        assertEquals(a.size(), b.size());
        for (int i = 0; i < a.size(); i++) {
            assertEquals(a.get(i).seed(), b.get(i).seed());
            assertArrayEquals(a.get(i).loop().path().edges(), b.get(i).loop().path().edges());
        }
    }

    @Test
    void manyTurnsGivesAtLeastOneAndHalfTimesMoreTurnsPerKm() {
        double low = 0;
        double high = 0;
        for (long seed = 1; seed <= 5; seed++) {
            low += averageTurnsPerKm(planner.plan(request(0.0, seed)));
            high += averageTurnsPerKm(planner.plan(request(1.0, seed)));
        }
        assertTrue(high >= 1.5 * low, "mało: " + low / 5 + ", dużo: " + high / 5 + " zakrętów/km");
    }

    @Test
    void avoidingMainRoadsKeepsLoopOffTheMainRoad() {
        int start = CurvyGrid.N / 2;
        double withMain = 0;
        double without = 0;
        for (long seed = 1; seed <= 5; seed++) {
            withMain += mainRoadMetres(planner.plan(new LoopPlanner.Request(start, 6000, EdgeCost.DISTANCE,
                    new PreferenceCost.Preferences(0.5, false), 20, seed)));
            without += mainRoadMetres(planner.plan(new LoopPlanner.Request(start, 6000, EdgeCost.DISTANCE,
                    new PreferenceCost.Preferences(0.5, true), 20, seed)));
        }
        assertTrue(without < withMain, "po drodze głównej: bez unikania " + withMain + " m, z unikaniem " + without + " m");
    }

    @Test
    void selectionFollowsTheSlider() {
        List<LoopPlanner.Candidate> candidates = List.of(
                candidate(1, 0.00, 1.0, new int[] {1, 2, 3}),
                candidate(2, 0.01, 4.0, new int[] {4, 5, 6}),
                candidate(3, 0.02, 8.0, new int[] {7, 8, 9}),
                candidate(4, 0.00, 12.0, new int[] {10, 11, 12}));
        LoopPlanner.Options options = new LoopPlanner.Options(1, 4, 0.10, 0.6);

        assertEquals(1, LoopPlanner.select(candidates, 0.0, options).get(0).seed());
        assertEquals(4, LoopPlanner.select(candidates, 1.0, options).get(0).seed());
    }

    @Test
    void selectionPrefersAccurateLengthAndDistinctRoutes() {
        List<LoopPlanner.Candidate> candidates = List.of(
                candidate(1, 0.30, 12.0, new int[] {1, 2, 3}),
                candidate(2, 0.02, 10.0, new int[] {4, 5, 6, 7}),
                candidate(3, 0.01, 9.0, new int[] {4, 5, 6, 8}),
                candidate(4, 0.03, 5.0, new int[] {9, 10, 11}),
                candidate(5, 0.04, 2.0, new int[] {12, 13, 14}));
        LoopPlanner.Options options = new LoopPlanner.Options(3, 5, 0.10, 0.6);

        List<Long> seeds = LoopPlanner.select(candidates, 1.0, options).stream()
                .map(LoopPlanner.Variant::seed)
                .toList();

        assertEquals(List.of(2L, 4L, 5L), seeds);
    }

    @Test
    void overlapIsMeasuredAgainstTheShorterRoute() {
        assertEquals(1.0, LoopPlanner.overlap(new int[] {1, 2}, new int[] {1, 2, 3, 4}), 1e-9);
        assertEquals(0.5, LoopPlanner.overlap(new int[] {1, 2, 3, 4}, new int[] {3, 4, 5, 6}), 1e-9);
        assertEquals(0.0, LoopPlanner.overlap(new int[] {1}, new int[] {}), 1e-9);
    }

    private LoopPlanner.Request request(double curviness, long seed) {
        return new LoopPlanner.Request(CurvyGrid.center(), 6000, EdgeCost.DISTANCE,
                new PreferenceCost.Preferences(curviness, false), 20, seed);
    }

    private static double averageTurnsPerKm(List<LoopPlanner.Variant> variants) {
        return variants.stream().mapToDouble(v -> v.metrics().turnsPerKm()).average().orElseThrow();
    }

    private double mainRoadMetres(List<LoopPlanner.Variant> variants) {
        double metres = 0;
        for (LoopPlanner.Variant v : variants) {
            for (int e : v.loop().path().edges()) {
                if ("secondary".equals(graph.edgeTag(e, "highway"))) {
                    metres += graph.edgeLength(e);
                }
            }
        }
        return metres;
    }

    private static LoopPlanner.Candidate candidate(long seed, double deviation, double turnsPerKm, int[] segments) {
        double target = 10_000;
        double length = target * (1 + deviation);
        PathResult path = new PathResult(new int[] {0}, new int[0], length, length);
        LoopGenerator.LoopResult loop = new LoopGenerator.LoopResult(path, new int[0], target, 1, 0);
        RouteMetrics metrics = new RouteMetrics(length, 0, (int) Math.round(turnsPerKm * length / 1000),
                turnsPerKm, 1, 0, 0);
        return new LoopPlanner.Candidate(new LoopPlanner.Variant(seed, loop, metrics), segments);
    }
}
