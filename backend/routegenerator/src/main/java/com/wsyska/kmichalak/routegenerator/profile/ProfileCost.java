package com.wsyska.kmichalak.routegenerator.profile;

import com.wsyska.kmichalak.routegenerator.graph.Graph;
import com.wsyska.kmichalak.routegenerator.routing.EdgeCost;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.DoubleStream;

public final class ProfileCost {

    private ProfileCost() {
    }

    public static EdgeCost of(Profile profile, Graph graph) {
        int attributes = graph.attributeCount();
        double[] forward = new double[attributes];
        double[] backward = new double[attributes];
        for (int a = 0; a < attributes; a++) {
            Map<String, String> tags = graph.attributeTags(a);
            forward[a] = profile.factor(tags, false);
            backward[a] = profile.factor(tags, true);
        }
        double min = DoubleStream.concat(Arrays.stream(forward), Arrays.stream(backward))
                .filter(Double::isFinite)
                .min()
                .orElse(0);
        return EdgeCost.withMinCostPerMeter((g, e) -> {
            int a = g.edgeAttributes(e);
            double factor = g.isReverse(e) ? backward[a] : forward[a];
            return Double.isFinite(factor) ? g.edgeLength(e) * factor : Double.POSITIVE_INFINITY;
        }, min);
    }
}
