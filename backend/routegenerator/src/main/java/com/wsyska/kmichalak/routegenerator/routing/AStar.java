package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.GeoUtils;
import com.wsyska.kmichalak.routegenerator.graph.Graph;

import java.util.Optional;

public final class AStar implements Router {

    private static final double SAFETY = 0.999;
    private static final double MIN_STRAIGHT_M = 10;

    private final Graph graph;
    private final double lengthPerStraightMeter;

    public AStar(Graph graph) {
        this.graph = graph;
        this.lengthPerStraightMeter = lengthPerStraightMeter(graph);
    }

    public static double lengthPerStraightMeter(Graph graph) {
        double min = 1;
        for (int e = 0; e < graph.edgeCount(); e++) {
            int u = graph.edgeSource(e);
            int v = graph.edgeTarget(e);
            double straight = GeoUtils.haversineMeters(graph.lat(u), graph.lon(u), graph.lat(v), graph.lon(v));
            if (straight >= MIN_STRAIGHT_M) {
                min = Math.min(min, graph.edgeLength(e) / straight);
            }
        }
        return Math.max(0, min) * SAFETY;
    }

    public double heuristicWeight(EdgeCost cost) {
        return cost.minCostPerMeter() * lengthPerStraightMeter;
    }

    @Override
    public Optional<PathResult> route(int source, int target, EdgeCost cost, SearchBounds bounds) {
        checkNode(source);
        checkNode(target);
        if (source != target && bounds != null && !bounds.contains(graph.lat(target), graph.lon(target))) {
            return Optional.empty();
        }
        double weight = heuristicWeight(cost);
        double targetLat = graph.lat(target);
        double targetLon = graph.lon(target);

        NodeLabels labels = new NodeLabels(1024);
        MinHeap heap = new MinHeap(1024);
        labels.set(labels.findOrAdd(source), 0, -1);
        heap.push(estimate(source, targetLat, targetLon, weight), source);

        while (!heap.isEmpty()) {
            int v = heap.pop();
            int slot = labels.find(v);
            if (labels.isClosed(slot)) {
                continue;
            }
            labels.close(slot);
            double d = labels.dist(slot);
            if (v == target) {
                return Optional.of(buildPath(source, target, d, labels));
            }
            for (int e = graph.firstEdge(v); e < graph.endEdge(v); e++) {
                double c = cost.cost(graph, e);
                if (EdgeCost.isForbidden(c)) {
                    continue;
                }
                if (c < 0 || Double.isNaN(c)) {
                    throw new IllegalStateException("Ujemny lub nieokreślony koszt krawędzi " + e + ": " + c);
                }
                int w = graph.edgeTarget(e);
                if (bounds != null && !bounds.contains(graph.lat(w), graph.lon(w))) {
                    continue;
                }
                double candidate = d + c;
                int ws = labels.findOrAdd(w);
                if (!labels.isClosed(ws) && candidate < labels.dist(ws)) {
                    labels.set(ws, candidate, e);
                    heap.push(candidate + estimate(w, targetLat, targetLon, weight), w);
                }
            }
        }
        return Optional.empty();
    }

    private double estimate(int node, double targetLat, double targetLon, double weight) {
        if (weight == 0) {
            return 0;
        }
        return weight * GeoUtils.haversineMeters(graph.lat(node), graph.lon(node), targetLat, targetLon);
    }

    private PathResult buildPath(int source, int target, double cost, NodeLabels labels) {
        int hops = 0;
        for (int v = target; v != source; v = graph.edgeSource(labels.prevEdge(labels.find(v)))) {
            hops++;
        }
        int[] nodes = new int[hops + 1];
        int[] edges = new int[hops];
        double length = 0;
        int v = target;
        for (int i = hops; i > 0; i--) {
            int e = labels.prevEdge(labels.find(v));
            nodes[i] = v;
            edges[i - 1] = e;
            length += graph.edgeLength(e);
            v = graph.edgeSource(e);
        }
        nodes[0] = source;
        return new PathResult(nodes, edges, cost, length);
    }

    private void checkNode(int node) {
        if (node < 0 || node >= graph.nodeCount()) {
            throw new IndexOutOfBoundsException("Nieznany węzeł: " + node);
        }
    }
}
