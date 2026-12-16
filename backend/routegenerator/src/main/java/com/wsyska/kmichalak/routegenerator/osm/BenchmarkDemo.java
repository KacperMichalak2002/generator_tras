package com.wsyska.kmichalak.routegenerator.osm;

import com.wsyska.kmichalak.routegenerator.graph.CsrGraph;
import com.wsyska.kmichalak.routegenerator.graph.Graph;
import com.wsyska.kmichalak.routegenerator.graph.SpatialIndex;
import com.wsyska.kmichalak.routegenerator.profile.Profile;
import com.wsyska.kmichalak.routegenerator.profile.ProfileCost;
import com.wsyska.kmichalak.routegenerator.profile.ProfileReader;
import com.wsyska.kmichalak.routegenerator.routing.AStar;
import com.wsyska.kmichalak.routegenerator.routing.CurvatureIndex;
import com.wsyska.kmichalak.routegenerator.routing.EdgeCost;
import com.wsyska.kmichalak.routegenerator.routing.LoopDiagnostics;
import com.wsyska.kmichalak.routegenerator.routing.LoopGenerator;
import com.wsyska.kmichalak.routegenerator.routing.LoopPlanner;
import com.wsyska.kmichalak.routegenerator.routing.PreferenceCost;
import com.wsyska.kmichalak.routegenerator.routing.StartSelector;
import com.wsyska.kmichalak.routegenerator.routing.TurnCounter;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.SplittableRandom;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class BenchmarkDemo {

    private record Scenario(String requirement, String profileId, double km, long limitMs) {
    }

    private record Run(String scenario, int start, long millis, int variants, double[] deviations,
                       String failure) {
    }

    private static final List<Scenario> SCENARIOS = List.of(
            new Scenario("NFR-01 rower", "gravel", 100, 2000),
            new Scenario("NFR-01 rower szosa", "bike_road", 100, 2000),
            new Scenario("NFR-01 motocykl", "moto_road", 300, 5000));
    private static final int CONCURRENT = 20;
    private static final int WARMUP = 3;

    private static final double SNAP_RADIUS_M = 500;

    private final CsrGraph graph;
    private final SpatialIndex index;
    private final LoopPlanner planner;
    private final StartSelector selector;

    private BenchmarkDemo(CsrGraph graph) {
        this.graph = graph;
        this.index = SpatialIndex.build(graph, 250);
        LoopGenerator generator = new LoopGenerator(graph, index, LoopGenerator.Options.defaults());
        this.planner = new LoopPlanner(graph, generator, CurvatureIndex.build(graph), TurnCounter.defaults(),
                LoopPlanner.Options.defaults());
        this.selector = new StartSelector(graph, index);
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1 || args.length > 3) {
            System.err.println("Użycie: BenchmarkDemo <plik.osm.pbf> [liczba startów] [wyniki.csv]");
            System.exit(1);
        }
        int starts = args.length >= 2 ? Integer.parseInt(args[1]) : 30;
        Path csv = args.length == 3 ? Path.of(args[2]) : null;

        run(GraphImportDemo.load(Path.of(args[0])).graph(), starts, csv);
    }

    static void run(CsrGraph graph, int starts, Path csv) throws Exception {
        BenchmarkDemo benchmark = new BenchmarkDemo(graph);
        System.out.printf(Locale.ROOT, "Procesory: %d, pamięć JVM: %d MB, A*: długość drogi na metr w linii prostej %.3f%n",
                Runtime.getRuntime().availableProcessors(), Runtime.getRuntime().maxMemory() / 1_000_000,
                AStar.lengthPerStraightMeter(graph));

        List<Run> runs = new ArrayList<>();
        for (Scenario scenario : SCENARIOS) {
            runs.addAll(benchmark.sequential(scenario, starts));
        }
        runs.addAll(benchmark.concurrent(SCENARIOS.get(0), 3));

        printDeviation(runs);
        if (csv != null) {
            writeCsv(csv, runs);
            System.out.println("Zapisano " + csv);
        }
    }

    private List<Run> sequential(Scenario scenario, int starts) {
        Profile profile = ProfileReader.readResource("profiles/" + scenario.profileId() + ".yaml");
        EdgeCost cost = ProfileCost.of(profile, graph);
        int[] points = snapped(randomStarts(cost, starts + WARMUP, scenario.profileId().hashCode()), scenario, cost);
        for (int i = 0; i < WARMUP; i++) {
            plan(points[i], scenario, cost, profile, i);
        }
        List<Run> runs = new ArrayList<>();
        for (int i = WARMUP; i < points.length; i++) {
            long t = System.nanoTime();
            List<LoopPlanner.Variant> variants = plan(points[i], scenario, cost, profile, i);
            long millis = (System.nanoTime() - t) / 1_000_000;
            runs.add(run(scenario.requirement(), points[i], millis, variants, failure(points[i], scenario, cost,
                    variants)));
        }
        printTimes(scenario.requirement() + " " + scenario.km() + " km", runs, scenario.limitMs());
        return runs;
    }

    private List<Run> concurrent(Scenario scenario, int rounds) throws Exception {
        Profile profile = ProfileReader.readResource("profiles/" + scenario.profileId() + ".yaml");
        EdgeCost cost = ProfileCost.of(profile, graph);
        int[] points = snapped(randomStarts(cost, CONCURRENT * rounds, 6), scenario, cost);
        List<Run> runs = new ArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(CONCURRENT);
        try {
            for (int r = 0; r < rounds; r++) {
                CountDownLatch go = new CountDownLatch(1);
                long[] startedAt = new long[1];
                List<Future<Run>> futures = new ArrayList<>();
                for (int i = 0; i < CONCURRENT; i++) {
                    int point = points[r * CONCURRENT + i];
                    long seed = r * CONCURRENT + i;
                    futures.add(pool.submit(() -> {
                        go.await();
                        List<LoopPlanner.Variant> variants = plan(point, scenario, cost, profile, seed);
                        long millis = (System.nanoTime() - startedAt[0]) / 1_000_000;
                        return run("NFR-06 " + CONCURRENT + " naraz", point, millis, variants,
                                failure(point, scenario, cost, variants));
                    }));
                }
                startedAt[0] = System.nanoTime();
                go.countDown();
                for (Future<Run> future : futures) {
                    runs.add(future.get());
                }
            }
        } finally {
            pool.shutdownNow();
        }
        printTimes("NFR-06 " + CONCURRENT + " żądań naraz, " + scenario.profileId() + " " + scenario.km() + " km",
                runs, scenario.limitMs());
        return runs;
    }

    private List<LoopPlanner.Variant> plan(int start, Scenario scenario, EdgeCost cost, Profile profile, long seed) {
        return planner.plan(new LoopPlanner.Request(start, scenario.km() * 1000, cost,
                PreferenceCost.Preferences.neutral(), profile.speedKmh(), seed));
    }

    private int[] snapped(int[] points, Scenario scenario, EdgeCost cost) {
        int moved = 0;
        int[] result = new int[points.length];
        for (int i = 0; i < points.length; i++) {
            StartSelector.Start start = selector.select(graph.lat(points[i]), graph.lon(points[i]), SNAP_RADIUS_M,
                    scenario.km() * 1000, cost).orElseThrow();
            result[i] = start.node();
            if (start.movedPastNearest()) {
                moved++;
            }
        }
        System.out.printf("%s: start przesunięty z zamkniętego terenu w %d z %d losowań%n",
                scenario.requirement(), moved, points.length);
        return result;
    }

    private int[] randomStarts(EdgeCost cost, int count, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        int[] result = new int[count];
        int found = 0;
        while (found < count) {
            int node = random.nextInt(graph.nodeCount());
            if (usable(graph, cost, node)) {
                result[found++] = node;
            }
        }
        return result;
    }

    private static boolean usable(Graph graph, EdgeCost cost, int node) {
        for (int e = graph.firstEdge(node); e < graph.endEdge(node); e++) {
            if (!EdgeCost.isForbidden(cost.cost(graph, e))) {
                return true;
            }
        }
        return false;
    }

    private String failure(int start, Scenario scenario, EdgeCost cost, List<LoopPlanner.Variant> variants) {
        if (!variants.isEmpty()) {
            return "";
        }
        LoopDiagnostics.Diagnosis diagnosis = new LoopDiagnostics(graph).diagnose(start, scenario.km() * 1000, cost);
        return String.format(Locale.ROOT, "%s (%.1f km dróg)", diagnosis.reason(), diagnosis.reachableKm());
    }

    private static Run run(String scenario, int start, long millis, List<LoopPlanner.Variant> variants,
                           String failure) {
        double[] deviations = variants.stream().mapToDouble(v -> v.loop().deviation()).toArray();
        return new Run(scenario, start, millis, variants.size(), deviations, failure);
    }

    private static void printTimes(String title, List<Run> runs, long limitMs) {
        long[] times = runs.stream().mapToLong(Run::millis).sorted().toArray();
        long withinLimit = Arrays.stream(times).filter(t -> t <= limitMs).count();
        long failed = runs.stream().filter(r -> r.variants() == 0).count();
        long fewer = runs.stream().filter(r -> r.variants() > 0 && r.variants() < 3).count();
        System.out.printf(Locale.ROOT,
                "%s: %d zapytań, mediana %d ms, p95 %d ms, max %d ms, w limicie %d ms: %.0f%%, bez trasy: %d, mniej niż 3 warianty: %d%n",
                title, times.length, percentile(times, 0.5), percentile(times, 0.95), times[times.length - 1],
                limitMs, 100.0 * withinLimit / times.length, failed, fewer);
        runs.stream()
                .filter(r -> !r.failure().isEmpty())
                .forEach(r -> System.out.printf("  bez trasy z węzła %d: %s%n", r.start(), r.failure()));
    }

    private static void printDeviation(List<Run> runs) {
        double[] all = runs.stream().flatMapToDouble(r -> Arrays.stream(r.deviations())).map(Math::abs).toArray();
        if (all.length == 0) {
            System.out.println("NFR-03: brak wygenerowanych wariantów");
            return;
        }
        long within10 = Arrays.stream(all).filter(d -> d <= 0.10).count();
        long within5 = Arrays.stream(all).filter(d -> d <= 0.05).count();
        double[] sorted = Arrays.stream(all).sorted().toArray();
        System.out.printf(Locale.ROOT,
                "NFR-03: %d wariantów, w ±10%%: %.1f%%, w ±5%%: %.1f%%, mediana odchyłki %.1f%%, max %.1f%%%n",
                all.length, 100.0 * within10 / all.length, 100.0 * within5 / all.length,
                100 * sorted[sorted.length / 2], 100 * sorted[sorted.length - 1]);
    }

    private static long percentile(long[] sorted, double p) {
        return sorted[Math.min(sorted.length - 1, (int) Math.ceil(p * sorted.length) - 1)];
    }

    private static void writeCsv(Path file, List<Run> runs) throws IOException {
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            out.println("scenariusz;wezel_startu;czas_ms;warianty;odchylki_proc;przyczyna");
            for (Run r : runs) {
                out.printf(Locale.ROOT, "%s;%d;%d;%d;%s;%s%n", r.scenario(), r.start(), r.millis(), r.variants(),
                        String.join(" ", Arrays.stream(r.deviations())
                                .mapToObj(d -> String.format(Locale.ROOT, "%.1f", d * 100)).toList()),
                        r.failure());
            }
        }
    }
}
