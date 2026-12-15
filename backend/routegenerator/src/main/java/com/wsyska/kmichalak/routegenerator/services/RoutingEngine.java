package com.wsyska.kmichalak.routegenerator.services;

import com.wsyska.kmichalak.routegenerator.graph.CsrGraph;
import com.wsyska.kmichalak.routegenerator.graph.SpatialIndex;
import com.wsyska.kmichalak.routegenerator.routing.EdgeCost;
import com.wsyska.kmichalak.routegenerator.routing.LoopGenerator;

import java.util.Map;

public interface RoutingEngine {

    record Ready(CsrGraph graph, SpatialIndex index, LoopGenerator generator, Map<String, EdgeCost> costs) {
    }

    Ready require();

    Map<String, Object> status();
}
