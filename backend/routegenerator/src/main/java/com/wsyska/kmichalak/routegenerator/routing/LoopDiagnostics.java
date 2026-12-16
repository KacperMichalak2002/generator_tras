package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.GeoUtils;
import com.wsyska.kmichalak.routegenerator.graph.Graph;

import java.util.Arrays;

public final class LoopDiagnostics {

    public enum Reason { START_ISOLATED, NETWORK_TOO_SMALL, AREA_TOO_SMALL, UNKNOWN }

    public record Diagnosis(Reason reason, double reachableKm, double reachKm, double distanceKm) {

        public double suggestedMaxKm() {
            double byNetwork = reachableKm / NETWORK_FACTOR;
            double byArea = reachKm / AREA_FACTOR * LOOP_KM_PER_RADIUS_KM;
            return Math.floor(Math.min(byNetwork, byArea));
        }
    }

    static final double ISOLATED_FACTOR = 0.5;
    static final double NETWORK_FACTOR = 1.5;
    static final double AREA_FACTOR = 0.6;
    static final double LOOP_KM_PER_RADIUS_KM = 2 * Math.PI * LoopGenerator.Options.defaults().detourFactor();
    private static final double ENOUGH_FACTOR = 2.0;

    private record Reach(double roadLengthM, double farthestM) {
    }

    private final Graph graph;

    public LoopDiagnostics(Graph graph) {
        this.graph = graph;
    }

    public Diagnosis diagnose(int start, double distanceM, EdgeCost cost) {
        double neededRadiusM = distanceM / LOOP_KM_PER_RADIUS_KM;
        Reach reach = explore(start, distanceM, AREA_FACTOR * neededRadiusM, cost);
        Reason reason;
        if (reach.roadLengthM() < ISOLATED_FACTOR * distanceM) {
            reason = Reason.START_ISOLATED;
        } else if (reach.roadLengthM() < NETWORK_FACTOR * distanceM) {
            reason = Reason.NETWORK_TOO_SMALL;
        } else if (reach.farthestM() < AREA_FACTOR * neededRadiusM) {
            reason = Reason.AREA_TOO_SMALL;
        } else {
            reason = Reason.UNKNOWN;
        }
        return new Diagnosis(reason, reach.roadLengthM() / 1000, reach.farthestM() / 1000, distanceM / 1000);
    }

    private Reach explore(int start, double distanceM, double wantedReachM, EdgeCost cost) {
        double startLat = graph.lat(start);
        double startLon = graph.lon(start);
        SearchBounds bounds = SearchBounds.circle(startLat, startLon, LoopGenerator.BOUNDS_FACTOR * distanceM);
        double enough = ENOUGH_FACTOR * distanceM;
        IntHashSet visited = new IntHashSet(256);
        IntHashSet segments = new IntHashSet(256);
        int[] queue = new int[256];
        int head = 0;
        int tail = 0;
        queue[tail++] = start;
        visited.add(start);
        double total = 0;
        double farthest = 0;
        while (head < tail && (total < enough || farthest < wantedReachM)) {
            int v = queue[head++];
            for (int e = graph.firstEdge(v); e < graph.endEdge(v); e++) {
                if (EdgeCost.isForbidden(cost.cost(graph, e))) {
                    continue;
                }
                int w = graph.edgeTarget(e);
                if (!bounds.contains(graph.lat(w), graph.lon(w))) {
                    continue;
                }
                if (segments.add(graph.edgeSegment(e))) {
                    total += graph.edgeLength(e);
                }
                if (visited.add(w)) {
                    farthest = Math.max(farthest,
                            GeoUtils.haversineMeters(startLat, startLon, graph.lat(w), graph.lon(w)));
                    if (tail == queue.length) {
                        queue = Arrays.copyOf(queue, tail * 2);
                    }
                    queue[tail++] = w;
                }
            }
        }
        return new Reach(total, farthest);
    }
}
