package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.GeoUtils;
import com.wsyska.kmichalak.routegenerator.graph.Graph;

public final class CurvatureIndex {

    private static final double MIN_PIECE_M = 5;

    private final float[] degPerKm;

    private CurvatureIndex(float[] degPerKm) {
        this.degPerKm = degPerKm;
    }

    public static CurvatureIndex build(Graph graph) {
        int segments = 0;
        for (int e = 0; e < graph.edgeCount(); e++) {
            segments = Math.max(segments, graph.edgeSegment(e) + 1);
        }
        float[] values = new float[segments];
        boolean[] done = new boolean[segments];
        for (int e = 0; e < graph.edgeCount(); e++) {
            int seg = graph.edgeSegment(e);
            if (!done[seg]) {
                done[seg] = true;
                values[seg] = (float) degreesPerKm(graph, e);
            }
        }
        return new CurvatureIndex(values);
    }

    public double degreesPerKm(int segment) {
        return degPerKm[segment];
    }

    public int segmentCount() {
        return degPerKm.length;
    }

    static double degreesPerKm(Graph graph, int edge) {
        int n = graph.edgePointCount(edge);
        double length = graph.edgeLength(edge);
        if (n < 3 || length <= 0) {
            return 0;
        }
        double metersPerDegLat = Math.toRadians(GeoUtils.EARTH_RADIUS_M);
        double metersPerDegLon = metersPerDegLat * Math.cos(Math.toRadians(graph.edgePointLat(edge, 0)));

        double turning = 0;
        double previousBearing = Double.NaN;
        double ax = 0;
        double ay = 0;
        for (int i = 1; i < n; i++) {
            double bx = (graph.edgePointLon(edge, i) - graph.edgePointLon(edge, 0)) * metersPerDegLon;
            double by = (graph.edgePointLat(edge, i) - graph.edgePointLat(edge, 0)) * metersPerDegLat;
            boolean last = i == n - 1;
            if (Math.hypot(bx - ax, by - ay) < MIN_PIECE_M && !last) {
                continue;
            }
            if (Math.hypot(bx - ax, by - ay) > 0) {
                double bearing = Math.atan2(by - ay, bx - ax);
                if (!Double.isNaN(previousBearing)) {
                    turning += Math.abs(Math.toDegrees(TurnCounter.normalize(bearing - previousBearing)));
                }
                previousBearing = bearing;
            }
            ax = bx;
            ay = by;
        }
        return turning / (length / 1000);
    }
}
