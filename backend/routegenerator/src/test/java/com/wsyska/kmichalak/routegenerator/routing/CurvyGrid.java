package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.CsrGraph;
import com.wsyska.kmichalak.routegenerator.graph.GeoUtils;
import com.wsyska.kmichalak.routegenerator.graph.GraphBuilder;

import java.util.Map;

final class CurvyGrid {

    static final int N = 30;
    private static final double STEP_LAT = 0.00135;
    private static final double STEP_LON = 0.00213;
    private static final double AMPLITUDE_M = 15;
    private static final int PILLARS = 15;

    private CurvyGrid() {
    }

    static CsrGraph build() {
        GraphBuilder b = new GraphBuilder();
        for (int r = 0; r < N; r++) {
            for (int c = 0; c < N; c++) {
                b.addNode(50.80 + r * STEP_LAT, 20.55 + c * STEP_LON);
            }
        }
        CsrGraph nodes = b.build();
        int straight = b.attributes(Map.of("highway", "residential", "surface", "asphalt"));
        int curvy = b.attributes(Map.of("highway", "unclassified", "surface", "gravel"));
        int main = b.attributes(Map.of("highway", "secondary"));
        for (int r = 0; r < N; r++) {
            for (int c = 0; c < N; c++) {
                int v = r * N + c;
                if (c + 1 < N) {
                    boolean wavy = r % 3 == 1;
                    road(b, nodes, v, v + 1, wavy, r == 0 ? main : wavy ? curvy : straight);
                }
                if (r + 1 < N) {
                    boolean wavy = c % 3 == 1;
                    road(b, nodes, v, v + N, wavy, wavy ? curvy : straight);
                }
            }
        }
        return b.build();
    }

    static int center() {
        return (N / 2) * N + N / 2;
    }

    private static void road(GraphBuilder b, CsrGraph nodes, int u, int v, boolean wavy, int attr) {
        double lat0 = nodes.lat(u);
        double lon0 = nodes.lon(u);
        double lat1 = nodes.lat(v);
        double lon1 = nodes.lon(v);
        if (!wavy) {
            b.addWaySegment(u, v, GeoUtils.haversineMeters(lat0, lon0, lat1, lon1), attr, -1,
                    new float[0], new float[0], 0);
            return;
        }
        double mLat = 111_195;
        double mLon = mLat * Math.cos(Math.toRadians(lat0));
        double dx = (lon1 - lon0) * mLon;
        double dy = (lat1 - lat0) * mLat;
        double len = Math.hypot(dx, dy);
        double nx = -dy / len;
        double ny = dx / len;

        float[] pLat = new float[PILLARS];
        float[] pLon = new float[PILLARS];
        double prevLat = lat0;
        double prevLon = lon0;
        double length = 0;
        for (int k = 1; k <= PILLARS; k++) {
            double t = (double) k / (PILLARS + 1);
            double off = AMPLITUDE_M * Math.sin(2 * Math.PI * 2 * t);
            double la = lat0 + t * (lat1 - lat0) + off * ny / mLat;
            double lo = lon0 + t * (lon1 - lon0) + off * nx / mLon;
            pLat[k - 1] = (float) la;
            pLon[k - 1] = (float) lo;
            length += GeoUtils.haversineMeters(prevLat, prevLon, la, lo);
            prevLat = la;
            prevLon = lo;
        }
        length += GeoUtils.haversineMeters(prevLat, prevLon, lat1, lon1);
        b.addWaySegment(u, v, length, attr, -1, pLat, pLon, PILLARS);
    }
}
