package com.wsyska.kmichalak.routegenerator.services.impl;

import com.wsyska.kmichalak.routegenerator.config.RoutingProperties;
import com.wsyska.kmichalak.routegenerator.dto.LoopRequest;
import com.wsyska.kmichalak.routegenerator.exceptions.ApiException;
import com.wsyska.kmichalak.routegenerator.graph.Graph;
import com.wsyska.kmichalak.routegenerator.routing.EdgeCost;
import com.wsyska.kmichalak.routegenerator.routing.GeoJson;
import com.wsyska.kmichalak.routegenerator.routing.LoopGenerator;
import com.wsyska.kmichalak.routegenerator.services.RouteService;
import com.wsyska.kmichalak.routegenerator.services.RoutingEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.IntStream;

@Service
public class RouteServiceImpl implements RouteService {

    private static final Logger log = LoggerFactory.getLogger(RouteServiceImpl.class);

    private static final String[] COLORS = {"#e41a1c", "#377eb8", "#4daf4a", "#984ea3", "#ff7f00"};

    private record Range(double minKm, double maxKm) {
    }

    private static final Map<String, Range> DISTANCE_LIMITS_KM = Map.of(
            "bike_road", new Range(5, 200),
            "gravel", new Range(5, 200),
            "mtb", new Range(5, 200),
            "moto_road", new Range(20, 500),
            "moto_offroad", new Range(20, 150));

    private final RoutingEngine engine;
    private final RoutingProperties properties;

    public RouteServiceImpl(RoutingEngine engine, RoutingProperties properties) {
        this.engine = engine;
        this.properties = properties;
    }

    @Override
    public String generateLoop(LoopRequest request) {
        RoutingEngine.Ready ready = engine.require();
        String profile = request.subprofile();

        EdgeCost cost = ready.costs().get(profile);
        if (cost == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "UNKNOWN_PROFILE",
                    "Nieznany podprofil: " + profile);
        }

        Range range = DISTANCE_LIMITS_KM.get(profile);
        double km = request.distanceKm();
        if (range != null && (km < range.minKm() || km > range.maxKm())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "DISTANCE_OUT_OF_RANGE",
                    String.format(Locale.ROOT, "Dystans dla tego profilu musi mieścić się w zakresie %.0f–%.0f km",
                            range.minKm(), range.maxKm()));
        }

        Graph graph = ready.graph();
        int start = ready.index().nearest(request.lat(), request.lon(), properties.snapRadiusM(),
                v -> hasUsableEdge(graph, cost, v));
        if (start < 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "NO_ROAD_NEAR_START",
                    String.format(Locale.ROOT,
                            "W promieniu %.0f m od punktu startu nie ma drogi dostępnej dla wybranego profilu",
                            properties.snapRadiusM()));
        }

        long seed = request.seed() != null ? request.seed() : ThreadLocalRandom.current().nextLong(1, 1_000_000);
        double distanceM = km * 1000;
        LoopGenerator generator = ready.generator();

        long t0 = System.nanoTime();
        List<Optional<LoopGenerator.LoopResult>> results = IntStream.range(0, properties.variants())
                .parallel()
                .mapToObj(i -> generator.generate(start, distanceM, cost, seed + i))
                .toList();
        long ms = (System.nanoTime() - t0) / 1_000_000;

        List<String> features = new ArrayList<>();
        for (int i = 0; i < results.size(); i++) {
            if (results.get(i).isEmpty()) {
                continue;
            }
            LoopGenerator.LoopResult r = results.get(i).get();
            Map<String, Object> props = new LinkedHashMap<>();
            props.put("variant", i + 1);
            props.put("seed", seed + i);
            props.put("lengthKm", Math.round(r.lengthM()) / 1000.0);
            props.put("deviationPct", Math.round(r.deviation() * 1000) / 10.0);
            props.put("stroke", COLORS[i % COLORS.length]);
            props.put("stroke-width", 4);
            features.add(GeoJson.feature(graph, r.path(), props));
        }

        log.info("Pętla {} km, profil {}, ziarno {}: {}/{} wariantów w {} ms",
                km, profile, seed, features.size(), results.size(), ms);

        if (features.isEmpty()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "NO_LOOP",
                    String.format(Locale.ROOT,
                            "Nie udało się wygenerować pętli %.0f km z tego punktu. Spróbuj innego startu albo krótszego dystansu",
                            km));
        }
        return GeoJson.featureCollection(features);
    }

    @Override
    public boolean isKnownSubprofile(String subprofile) {
        return DISTANCE_LIMITS_KM.containsKey(subprofile);
    }

    private static boolean hasUsableEdge(Graph graph, EdgeCost cost, int node) {
        for (int e = graph.firstEdge(node); e < graph.endEdge(node); e++) {
            if (!EdgeCost.isForbidden(cost.cost(graph, e))) {
                return true;
            }
        }
        return false;
    }
}
