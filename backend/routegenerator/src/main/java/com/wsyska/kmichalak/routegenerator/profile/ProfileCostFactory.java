package com.wsyska.kmichalak.routegenerator.profile;

import com.wsyska.kmichalak.routegenerator.graph.Graph;
import com.wsyska.kmichalak.routegenerator.routing.EdgeCost;

import java.util.Map;

public interface ProfileCostFactory {

    Map<String, EdgeCost> create(Graph graph);
}
