package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.Graph;

import java.util.EnumMap;
import java.util.Map;

public record RouteMetrics(double lengthM, double durationMin, int turns, double turnsPerKm,
                           double pavedShare, double unpavedShare, double unknownSurfaceShare) {

    public static RouteMetrics measure(Graph graph, PathResult path, double speedKmh, TurnCounter turnCounter) {
        if (!(speedKmh > 0)) {
            throw new IllegalArgumentException("Prędkość musi być dodatnia: " + speedKmh);
        }
        double[][] line = polyline(graph, path);
        int turns = turnCounter.count(line[0], line[1]);

        Map<Surface, Double> bySurface = new EnumMap<>(Surface.class);
        double length = 0;
        for (int e : path.edges()) {
            double len = graph.edgeLength(e);
            length += len;
            bySurface.merge(Surface.of(graph.edgeTags(e)), len, Double::sum);
        }
        double km = length / 1000;
        return new RouteMetrics(
                length,
                km / speedKmh * 60,
                turns,
                km == 0 ? 0 : turns / km,
                share(bySurface, Surface.PAVED, length),
                share(bySurface, Surface.UNPAVED, length),
                share(bySurface, Surface.UNKNOWN, length));
    }

    public static double[][] polyline(Graph graph, PathResult path) {
        int[] edges = path.edges();
        if (edges.length == 0) {
            int node = path.source();
            return new double[][] {{graph.lat(node)}, {graph.lon(node)}};
        }
        int count = 1;
        for (int e : edges) {
            count += graph.edgePointCount(e) - 1;
        }
        double[] lat = new double[count];
        double[] lon = new double[count];
        int k = 0;
        for (int i = 0; i < edges.length; i++) {
            int e = edges[i];
            for (int p = i == 0 ? 0 : 1; p < graph.edgePointCount(e); p++) {
                lat[k] = graph.edgePointLat(e, p);
                lon[k] = graph.edgePointLon(e, p);
                k++;
            }
        }
        return new double[][] {lat, lon};
    }

    private static double share(Map<Surface, Double> bySurface, Surface surface, double total) {
        return total == 0 ? 0 : bySurface.getOrDefault(surface, 0.0) / total;
    }
}
