package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.Graph;

@FunctionalInterface
public interface EdgeCost {

    double cost(Graph graph, int edge);

    default double minCostPerMeter() {
        return 0;
    }

    EdgeCost DISTANCE = withMinCostPerMeter(Graph::edgeLength, 1);

    static boolean isForbidden(double cost) {
        return cost == Double.POSITIVE_INFINITY;
    }

    static EdgeCost withMinCostPerMeter(EdgeCost cost, double minCostPerMeter) {
        if (!(minCostPerMeter >= 0) || Double.isInfinite(minCostPerMeter)) {
            throw new IllegalArgumentException("Minimalny koszt metra musi być skończony i nieujemny: "
                    + minCostPerMeter);
        }
        return new EdgeCost() {
            @Override
            public double cost(Graph graph, int edge) {
                return cost.cost(graph, edge);
            }

            @Override
            public double minCostPerMeter() {
                return minCostPerMeter;
            }
        };
    }
}
