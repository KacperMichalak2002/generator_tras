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
import com.wsyska.kmichalak.routegenerator.routing.LoopDiagnostics;
import com.wsyska.kmichalak.routegenerator.routing.LoopPlanner;
import com.wsyska.kmichalak.routegenerator.routing.PreferenceCost;
import com.wsyska.kmichalak.routegenerator.routing.RouteMetrics;
import com.wsyska.kmichalak.routegenerator.routing.RouteSegments;
import com.wsyska.kmichalak.routegenerator.routing.StartSelector;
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
import java.util.stream.Collectors;

@Service
public class RouteServiceImpl implements RouteService {

    private static final Logger log = LoggerFactory.getLogger(RouteServiceImpl.class);

    private static final String[] COLORS = {"#e41a1c", "#377eb8", "#4daf4a", "#984ea3", "#ff7f00"};

    private static final int DEFAULT_CURVINESS = 50;
    private static final double LENGTH_TOLERANCE = 0.10;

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
        StartSelector.Start chosen = new StartSelector(graph, ready.index())
                .select(request.lat(), request.lon(), properties.snapRadiusM(), km * 1000, cost)
                .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "NO_ROAD_NEAR_START",
                        String.format(Locale.ROOT,
                                "W promieniu %.0f m od punktu startu nie ma drogi dostępnej dla wybranego profilu",
                                properties.snapRadiusM())));
        int start = chosen.node();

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
            RouteSegments segments = RouteSegments.of(graph, v.loop().path());
            props.put("surfaceShares", percentages(segments.surfaceShares()));
            props.put("roadShares", percentages(segments.roadShares()));
            props.put("surfaceRuns", runs(segments.surface()));
            props.put("roadRuns", runs(segments.road()));
            props.put("stroke", COLORS[i % COLORS.length]);
            props.put("stroke-width", 4);
            features.add(GeoJson.feature(graph, v.loop().path(), props));
        }

        log.info("Pętla {} km, profil {}, krętość {}, ziarno {}: {} wariantów z {} kandydatów w {} ms",
                km, profile.id(), curviness, seed, features.size(), ready.planner().options().candidates(), ms);

        if (variants.isEmpty()) {
            throw noLoop(new LoopDiagnostics(graph).diagnose(start, km * 1000, cost), profile);
        }
        return GeoJson.featureCollection(features, warnings(chosen, variants, km));
    }

    private ApiException noLoop(LoopDiagnostics.Diagnosis diagnosis, Profile profile) {
        log.info("Brak pętli: {}", diagnosis);
        return switch (diagnosis.reason()) {
            case START_ISOLATED -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "START_ISOLATED",
                    String.format(Locale.ROOT,
                            "Z punktu startu da się dojechać tylko po ok. %.1f km dróg dostępnych dla wybranego "
                                    + "podprofilu, np. z terenu zamkniętego albo prywatnego. Przesuń start bliżej "
                                    + "ogólnodostępnej drogi.",
                            diagnosis.reachableKm()));
            case NETWORK_TOO_SMALL -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "NETWORK_TOO_SMALL",
                    String.format(Locale.ROOT,
                            "W okolicy startu jest tylko ok. %.0f km dróg dostępnych dla wybranego podprofilu, "
                                    + "za mało na pętlę %.0f km. %s",
                            diagnosis.reachableKm(), diagnosis.distanceKm(), shorterOrElsewhere(diagnosis, profile)));
            case AREA_TOO_SMALL -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "AREA_TOO_SMALL",
                    String.format(Locale.ROOT,
                            "Drogi dostępne z tego startu sięgają najwyżej ok. %.0f km od niego (np. przy granicy, "
                                    + "nad morzem albo na wyspie), a pętla %.0f km potrzebuje więcej miejsca. %s",
                            diagnosis.reachKm(), diagnosis.distanceKm(), shorterOrElsewhere(diagnosis, profile)));
            case UNKNOWN -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "NO_LOOP",
                    String.format(Locale.ROOT,
                            "Nie udało się ułożyć pętli %.0f km z tego punktu, choć dróg w okolicy nie brakuje. "
                                    + "Spróbuj innego startu, dystansu albo podprofilu.",
                            diagnosis.distanceKm()));
        };
    }

    private static String shorterOrElsewhere(LoopDiagnostics.Diagnosis diagnosis, Profile profile) {
        if (diagnosis.suggestedMaxKm() < profile.minKm()) {
            return "Wybierz inny start.";
        }
        return String.format(Locale.ROOT, "Wybierz krótszy dystans, do ok. %.0f km, albo inny start.",
                diagnosis.suggestedMaxKm());
    }

    private List<String> warnings(StartSelector.Start start, List<LoopPlanner.Variant> variants, double km) {
        List<String> warnings = new ArrayList<>();
        if (start.movedPastNearest()) {
            warnings.add(String.format(Locale.ROOT,
                    "Start przesunięto o ok. %.0f m do drogi połączonej z resztą sieci, bo najbliższa droga "
                            + "prowadzi tylko do zamkniętego terenu.",
                    start.offsetM()));
        }
        int expected = properties.variants();
        if (variants.size() < expected) {
            warnings.add(String.format(Locale.ROOT,
                    "Znaleziono tylko %d z %d wariantów, bo w okolicy jest mało różnych dróg.",
                    variants.size(), expected));
        }
        boolean noneFits = variants.stream()
                .allMatch(v -> Math.abs(v.loop().deviation()) > LENGTH_TOLERANCE);
        if (noneFits) {
            String lengths = variants.stream()
                    .map(v -> String.format(Locale.ROOT, "%.0f", v.metrics().lengthM() / 1000))
                    .collect(Collectors.joining(", "));
            warnings.add(String.format(Locale.ROOT,
                    "Nie udało się dopasować długości: warianty mają %s km zamiast %.0f km. "
                            + "W okolicy brakuje odpowiednich dróg, spróbuj innego dystansu albo startu.",
                    lengths, km));
        }
        return warnings;
    }

    @Override
    public boolean isKnownSubprofile(String subprofile) {
        return profiles.find(subprofile).isPresent();
    }

    @Override
    public List<ProfileDto> profiles() {
        return profiles.all().stream().map(ProfileDto::from).toList();
    }

    private static Map<String, Double> percentages(Map<String, Double> shares) {
        return shares.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> round(entry.getValue() * 100, 1),
                        (a, b) -> a, LinkedHashMap::new));
    }

    private static List<List<Object>> runs(List<RouteSegments.Run> runs) {
        return runs.stream()
                .map(run -> List.<Object>of(run.category(), run.from(), run.to()))
                .toList();
    }

    private static double round(double value, int decimals) {
        double scale = Math.pow(10, decimals);
        return Math.round(value * scale) / scale;
    }
}
