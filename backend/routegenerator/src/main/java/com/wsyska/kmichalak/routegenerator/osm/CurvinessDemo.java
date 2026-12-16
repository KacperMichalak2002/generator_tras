package com.wsyska.kmichalak.routegenerator.osm;

import com.wsyska.kmichalak.routegenerator.graph.CsrGraph;
import com.wsyska.kmichalak.routegenerator.graph.SpatialIndex;
import com.wsyska.kmichalak.routegenerator.routing.CurvatureIndex;
import com.wsyska.kmichalak.routegenerator.routing.EdgeCost;
import com.wsyska.kmichalak.routegenerator.routing.GeoJson;
import com.wsyska.kmichalak.routegenerator.routing.LoopGenerator;
import com.wsyska.kmichalak.routegenerator.routing.LoopPlanner;
import com.wsyska.kmichalak.routegenerator.routing.PreferenceCost;
import com.wsyska.kmichalak.routegenerator.routing.RouteMetrics;
import com.wsyska.kmichalak.routegenerator.routing.TurnCounter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CurvinessDemo {

    private static final String LOW_COLOR = "#377eb8";
    private static final String HIGH_COLOR = "#e41a1c";

    private CurvinessDemo() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 4 || args.length > 6) {
            System.err.println("Użycie: CurvinessDemo <plik.osm.pbf> lat lon km [liczba ziaren] [pętle.geojson]");
            System.exit(1);
        }
        double lat = Double.parseDouble(args[1]);
        double lon = Double.parseDouble(args[2]);
        double km = Double.parseDouble(args[3]);
        int runs = args.length >= 5 ? Integer.parseInt(args[4]) : 5;
        Path output = args.length == 6 ? Path.of(args[5]) : null;

        CsrGraph graph = GraphImportDemo.load(Path.of(args[0])).graph();
        SpatialIndex index = SpatialIndex.build(graph, 250);
        long t0 = System.nanoTime();
        CurvatureIndex curvature = CurvatureIndex.build(graph);
        System.out.printf("Krętość odcinków: %d ms%n", (System.nanoTime() - t0) / 1_000_000);

        EdgeCost cost = GraphImportDemo.demoBikeCost(graph);
        LoopGenerator generator = new LoopGenerator(graph, index, LoopGenerator.Options.defaults());
        LoopPlanner planner = new LoopPlanner(graph, generator, curvature, TurnCounter.defaults(),
                LoopPlanner.Options.defaults());
        int start = index.nearest(lat, lon, 500, v -> graph.firstEdge(v) < graph.endEdge(v));
        if (start < 0) {
            System.out.println("Brak drogi w promieniu 500 m od punktu startu");
            return;
        }

        List<String> features = new ArrayList<>();
        double sumLow = 0;
        double sumHigh = 0;
        int meetsRatio = 0;
        for (long seed = 1; seed <= runs; seed++) {
            List<LoopPlanner.Variant> low = run(planner, start, km, cost, 0.0, seed);
            List<LoopPlanner.Variant> high = run(planner, start, km, cost, 1.0, seed);
            double lowTurns = averageTurnsPerKm(low);
            double highTurns = averageTurnsPerKm(high);
            sumLow += lowTurns;
            sumHigh += highTurns;
            if (highTurns >= 1.5 * lowTurns) {
                meetsRatio++;
            }
            System.out.printf(Locale.ROOT, "Ziarno %d: mało %.2f, dużo %.2f zakrętów/km, stosunek %.2f%n",
                    seed, lowTurns, highTurns, lowTurns == 0 ? Double.NaN : highTurns / lowTurns);
            if (seed == 1) {
                features.addAll(toFeatures(graph, low, "mało", LOW_COLOR));
                features.addAll(toFeatures(graph, high, "dużo", HIGH_COLOR));
            }
        }
        System.out.printf(Locale.ROOT, "Średnio: mało %.2f, dużo %.2f, stosunek %.2f; NFR-04 (≥1,5×) w %d z %d%n",
                sumLow / runs, sumHigh / runs, sumLow == 0 ? Double.NaN : sumHigh / sumLow, meetsRatio, runs);

        if (output != null && !features.isEmpty()) {
            Files.writeString(output, GeoJson.featureCollection(features));
            System.out.println("Zapisano " + output + " (niebieskie: mało zakrętów, czerwone: dużo; podgląd: geojson.io)");
        }
    }

    private static List<LoopPlanner.Variant> run(LoopPlanner planner, int start, double km, EdgeCost cost,
                                                 double curviness, long seed) {
        long t = System.nanoTime();
        List<LoopPlanner.Variant> variants = planner.plan(new LoopPlanner.Request(start, km * 1000, cost,
                new PreferenceCost.Preferences(curviness, false), 20, seed));
        long ms = (System.nanoTime() - t) / 1_000_000;
        System.out.printf(Locale.ROOT, "  krętość %.0f%%: %d wariantów, %d ms, %s%n", curviness * 100,
                variants.size(), ms, variants.stream()
                        .map(v -> String.format(Locale.ROOT, "%.1f km (%+.1f%%, %.2f zakr./km)",
                                v.metrics().lengthM() / 1000, v.loop().deviation() * 100, v.metrics().turnsPerKm()))
                        .toList());
        return variants;
    }

    private static double averageTurnsPerKm(List<LoopPlanner.Variant> variants) {
        return variants.stream()
                .map(LoopPlanner.Variant::metrics)
                .mapToDouble(RouteMetrics::turnsPerKm)
                .average()
                .orElse(0);
    }

    private static List<String> toFeatures(CsrGraph graph, List<LoopPlanner.Variant> variants, String curviness,
                                           String color) {
        List<String> features = new ArrayList<>();
        for (int i = 0; i < variants.size(); i++) {
            LoopPlanner.Variant v = variants.get(i);
            Map<String, Object> props = new LinkedHashMap<>();
            props.put("curviness", curviness);
            props.put("variant", i + 1);
            props.put("lengthKm", Math.round(v.metrics().lengthM()) / 1000.0);
            props.put("turns", v.metrics().turns());
            props.put("turnsPerKm", Math.round(v.metrics().turnsPerKm() * 100) / 100.0);
            props.put("stroke", color);
            props.put("stroke-width", 3);
            features.add(GeoJson.feature(graph, v.loop().path(), props));
        }
        return features;
    }
}
