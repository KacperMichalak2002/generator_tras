package com.wsyska.kmichalak.routegenerator.services.impl;

import com.wsyska.kmichalak.routegenerator.config.RoutingProperties;
import com.wsyska.kmichalak.routegenerator.dto.LoopRequest;
import com.wsyska.kmichalak.routegenerator.exceptions.ApiException;
import com.wsyska.kmichalak.routegenerator.graph.Graph;
import com.wsyska.kmichalak.routegenerator.routing.EdgeCost;
import com.wsyska.kmichalak.routegenerator.routing.GeoJson;
import com.wsyska.kmichalak.routegenerator.routing.LoopPlanner;
import com.wsyska.kmichalak.routegenerator.routing.PreferenceCost;
import com.wsyska.kmichalak.routegenerator.routing.RouteMetrics;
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
import java.util.concurrent.ThreadLocalRandom;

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

    private static final Map<String, Double> SPEED_KMH = Map.of(
            "bike_road", 25.0,
            "gravel", 20.0,
            "mtb", 14.0,
            "moto_road", 60.0,
            "moto_offroad", 30.0);

    private static final int DEFAULT_CURVINESS = 50;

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
                    String.format(Locale.ROOT, "Dystans dla tego profilu musi mieścić się w zakresie %.0f-%.0f km",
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
        int curviness = request.curviness() != null ? request.curviness() : DEFAULT_CURVINESS;
        PreferenceCost.Preferences preferences = new PreferenceCost.Preferences(
                curviness / 100.0, Boolean.TRUE.equals(request.avoidMainRoads()));
        double speedKmh = SPEED_KMH.getOrDefault(profile, 20.0);

        long t0 = System.nanoTime();
        List<LoopPlanner.Variant> variants = ready.planner().plan(
                new LoopPlanner.Request(start, km * 1000, cost, preferences, speedKmh, seed));
        long ms = (System.nanoTime() - t0) / 1_000_000;

        List<String> features = new ArrayList<>();
        for (int i = 0; i < variants.size(); i++) {
            LoopPlanner.Variant v = variants.get(i);
            RouteMetrics m = v.metrics();
            Map<String, Object> props = new LinkedHashMap<>();
            props.put("variant", i + 1);
            props.put("seed", seed);
            props.put("variantSeed", v.seed());
            props.put("lengthKm", round(m.lengthM() / 1000, 3));
            props.put("deviationPct", round(v.loop().deviation() * 100, 1));
            props.put("durationMin", Math.round(m.durationMin()));
            props.put("turns", m.turns());
            props.put("turnsPerKm", round(m.turnsPerKm(), 2));
            props.put("pavedPct", round(m.pavedShare() * 100, 1));
            props.put("unpavedPct", round(m.unpavedShare() * 100, 1));
            props.put("unknownSurfacePct", round(m.unknownSurfaceShare() * 100, 1));
            props.put("stroke", COLORS[i % COLORS.length]);
            props.put("stroke-width", 4);
            features.add(GeoJson.feature(graph, v.loop().path(), props));
        }

        log.info("Pętla {} km, profil {}, krętość {}, ziarno {}: {} wariantów z {} kandydatów w {} ms",
                km, profile, curviness, seed, features.size(), ready.planner().options().candidates(), ms);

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

    private static double round(double value, int decimals) {
        double scale = Math.pow(10, decimals);
        return Math.round(value * scale) / scale;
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
