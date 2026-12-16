package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.GeoUtils;
import com.wsyska.kmichalak.routegenerator.graph.Graph;
import com.wsyska.kmichalak.routegenerator.graph.SpatialIndex;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class StartSelector {

    public record Start(int node, double offsetM, boolean movedPastNearest) {
    }

    static final int MAX_TRIES = 30;

    private final Graph graph;
    private final SpatialIndex index;
    private final LoopDiagnostics diagnostics;

    public StartSelector(Graph graph, SpatialIndex index) {
        this.graph = graph;
        this.index = index;
        this.diagnostics = new LoopDiagnostics(graph);
    }

    public Optional<Start> select(double lat, double lon, double radiusM, double loopM, EdgeCost cost) {
        int[] candidates = index.withinRadius(lat, lon, radiusM, v -> hasUsableEdge(graph, cost, v));
        if (candidates.length == 0) {
            return Optional.empty();
        }
        List<IntHashSet> closedAreas = new ArrayList<>();
        int tries = 0;
        for (int node : candidates) {
            if (closedAreas.stream().anyMatch(area -> area.contains(node))) {
                continue;
            }
            if (tries++ == MAX_TRIES) {
                break;
            }
            IntHashSet visited = new IntHashSet(256);
            if (diagnostics.connected(node, loopM, cost, visited)) {
                return Optional.of(start(node, lat, lon, node != candidates[0]));
            }
            closedAreas.add(visited);
        }
        return Optional.of(start(candidates[0], lat, lon, false));
    }

    private Start start(int node, double lat, double lon, boolean moved) {
        return new Start(node, GeoUtils.haversineMeters(lat, lon, graph.lat(node), graph.lon(node)), moved);
    }

    public static boolean hasUsableEdge(Graph graph, EdgeCost cost, int node) {
        for (int e = graph.firstEdge(node); e < graph.endEdge(node); e++) {
            if (!EdgeCost.isForbidden(cost.cost(graph, e))) {
                return true;
            }
        }
        return false;
    }
}
