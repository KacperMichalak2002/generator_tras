package com.wsyska.kmichalak.routegenerator.services.impl;

import com.wsyska.kmichalak.routegenerator.config.RoutingProperties;
import com.wsyska.kmichalak.routegenerator.dto.LoopRequest;
import com.wsyska.kmichalak.routegenerator.dto.ProfileDto;
import com.wsyska.kmichalak.routegenerator.exceptions.ApiException;
import com.wsyska.kmichalak.routegenerator.graph.Graph;
import com.wsyska.kmichalak.routegenerator.profile.Profile;
import com.wsyska.kmichalak.routegenerator.profile.ProfileRegistry;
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

    private static final int DEFAULT_CURVINESS = 50;

    private final RoutingEngine engine;
    private final RoutingProperties properties;
    private final ProfileRegistry profiles;

    public RouteServiceImpl(RoutingEngine engine, RoutingProperties properties, ProfileRegistry profiles) {
        this.engine = engine;
        this.properties = properties;
        this.profiles = profiles;
    }

    @Override
    public String generateLoop(LoopRequest request) {
        Profile profile = profiles.find(request.subprofile())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "UNKNOWN_PROFILE",
                        "Nieznany podprofil: " + request.subprofile()));
        double km = request.distanceKm();
        if (km < profile.minKm() || km > profile.maxKm()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "DISTANCE_OUT_OF_RANGE",
                    String.format(Locale.ROOT, "Dystans dla tego profilu musi mieścić się w zakresie %.0f-%.0f km",
                            profile.minKm(), profile.maxKm()));
        }

        RoutingEngine.Ready ready = engine.require();
        EdgeCost cost = ready.costs().get(profile.id());
        if (cost == null) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "PROFILE_NOT_READY",
                    "Profil " + profile.id() + " nie jest jeszcze gotowy, spróbuj za chwilę");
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
        double speedKmh = profile.speedKmh();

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
                km, profile.id(), curviness, seed, features.size(), ready.planner().options().candidates(), ms);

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
        return profiles.find(subprofile).isPresent();
    }

    @Override
    public List<ProfileDto> profiles() {
        return profiles.all().stream().map(ProfileDto::from).toList();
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
