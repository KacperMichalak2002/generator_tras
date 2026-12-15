package com.wsyska.kmichalak.routegenerator.osm;

import com.wsyska.kmichalak.routegenerator.graph.Graph;
import com.wsyska.kmichalak.routegenerator.profile.ProfileCostFactory;
import com.wsyska.kmichalak.routegenerator.routing.EdgeCost;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class DemoProfileCostFactory implements ProfileCostFactory {

    private static final List<String> PROFILES = List.of("bike_road", "gravel", "mtb", "moto_road", "moto_offroad");

    @Override
    public Map<String, EdgeCost> create(Graph graph) {
        EdgeCost bike = GraphImportDemo.demoBikeCost(graph);
        Map<String, EdgeCost> costs = new LinkedHashMap<>();
        for (String profile : PROFILES) {
            costs.put(profile, bike);
        }
        return costs;
    }
}
