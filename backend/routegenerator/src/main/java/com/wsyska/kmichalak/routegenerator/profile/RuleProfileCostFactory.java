package com.wsyska.kmichalak.routegenerator.profile;

import com.wsyska.kmichalak.routegenerator.graph.Graph;
import com.wsyska.kmichalak.routegenerator.routing.EdgeCost;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class RuleProfileCostFactory implements ProfileCostFactory {

    private final ProfileRegistry registry;

    public RuleProfileCostFactory(ProfileRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Map<String, EdgeCost> create(Graph graph) {
        return registry.all().stream()
                .collect(Collectors.toMap(Profile::id, profile -> ProfileCost.of(profile, graph),
                        (a, b) -> a, LinkedHashMap::new));
    }
}
