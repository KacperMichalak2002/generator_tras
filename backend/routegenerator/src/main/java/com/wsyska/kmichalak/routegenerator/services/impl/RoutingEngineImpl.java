package com.wsyska.kmichalak.routegenerator.services.impl;

import com.wsyska.kmichalak.routegenerator.config.RoutingProperties;
import com.wsyska.kmichalak.routegenerator.exceptions.ApiException;
import com.wsyska.kmichalak.routegenerator.graph.CsrGraph;
import com.wsyska.kmichalak.routegenerator.graph.SpatialIndex;
import com.wsyska.kmichalak.routegenerator.osm.GraphLoader;
import com.wsyska.kmichalak.routegenerator.profile.ProfileCostFactory;
import com.wsyska.kmichalak.routegenerator.routing.CurvatureIndex;
import com.wsyska.kmichalak.routegenerator.routing.LoopGenerator;
import com.wsyska.kmichalak.routegenerator.routing.LoopPlanner;
import com.wsyska.kmichalak.routegenerator.routing.TurnCounter;
import com.wsyska.kmichalak.routegenerator.services.RoutingEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class RoutingEngineImpl implements RoutingEngine {

    private static final Logger log = LoggerFactory.getLogger(RoutingEngineImpl.class);

    private final RoutingProperties properties;
    private final ProfileCostFactory costFactory;

    private volatile Ready ready;
    private volatile String error;

    public RoutingEngineImpl(RoutingProperties properties, ProfileCostFactory costFactory) {
        this.properties = properties;
        this.costFactory = costFactory;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void loadInBackground() {
        Thread.ofPlatform().name("graph-loader").daemon(true).start(this::load);
    }

    private void load() {
        Path pbf = Path.of(properties.pbf());
        try {
            log.info("Wczytywanie grafu z {}", pbf.toAbsolutePath());
            GraphLoader.Loaded loaded = GraphLoader.load(pbf);
            CsrGraph graph = loaded.graph();
            SpatialIndex index = SpatialIndex.build(graph, 250);
            LoopGenerator generator = new LoopGenerator(graph, index, LoopGenerator.Options.defaults());
            long t0 = System.nanoTime();
            CurvatureIndex curvature = CurvatureIndex.build(graph);
            long curvatureMs = (System.nanoTime() - t0) / 1_000_000;
            LoopPlanner.Options plannerOptions = new LoopPlanner.Options(properties.variants(),
                    Math.max(properties.variants(), properties.candidates()), 0.10, 0.6);
            LoopPlanner planner = new LoopPlanner(graph, generator, curvature, TurnCounter.defaults(), plannerOptions);
            ready = new Ready(graph, index, planner, Map.copyOf(costFactory.create(graph)));
            log.info("Graf gotowy: {} węzłów, {} krawędzi, {} ms ({}), krętość odcinków {} ms",
                    graph.nodeCount(), graph.edgeCount(), loaded.millis(), loaded.note(), curvatureMs);
        } catch (Exception e) {
            error = e.getMessage();
            log.error("Nie udało się wczytać grafu z {}", pbf.toAbsolutePath(), e);
        }
    }

    @Override
    public Ready require() {
        Ready current = ready;
        if (current != null) {
            return current;
        }
        if (error != null) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "GRAPH_UNAVAILABLE",
                    "Nie udało się wczytać mapy: " + error);
        }
        throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "GRAPH_LOADING",
                "Mapa się jeszcze wczytuje, spróbuj za chwilę");
    }

    @Override
    public Map<String, Object> status() {
        Map<String, Object> status = new LinkedHashMap<>();
        Ready current = ready;
        status.put("ready", current != null);
        status.put("pbf", Path.of(properties.pbf()).toAbsolutePath().toString());
        if (current != null) {
            status.put("nodes", current.graph().nodeCount());
            status.put("edges", current.graph().edgeCount());
            status.put("profiles", current.costs().keySet());
        }
        if (error != null) {
            status.put("error", error);
        }
        return status;
    }
}
