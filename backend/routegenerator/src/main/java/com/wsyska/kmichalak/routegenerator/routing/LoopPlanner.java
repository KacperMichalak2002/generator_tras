package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.Graph;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

public final class LoopPlanner {

    public record Options(int variants, int candidates, double lengthTolerance, double maxOverlap) {

        public Options {
            if (variants < 1 || candidates < variants) {
                throw new IllegalArgumentException("Wymagane 1 <= variants <= candidates");
            }
        }

        public static Options defaults() {
            return new Options(3, 6, 0.10, 0.6);
        }
    }

    public record Request(int start, double distanceM, EdgeCost profileCost,
                          PreferenceCost.Preferences preferences, double speedKmh, long seed) {
    }

    public record Variant(long seed, LoopGenerator.LoopResult loop, RouteMetrics metrics) {
    }

    record Candidate(Variant variant, int[] segments) {

        double deviation() {
            return variant.loop().deviation();
        }

        double turnsPerKm() {
            return variant.metrics().turnsPerKm();
        }

        long seed() {
            return variant.seed();
        }
    }

    private record Ranked(Candidate candidate, double score) {
    }

    static final double DEVIATION_WEIGHT = 3.0;

    private final Graph graph;
    private final LoopGenerator generator;
    private final CurvatureIndex curvature;
    private final TurnCounter turnCounter;
    private final Options options;

    public LoopPlanner(Graph graph, LoopGenerator generator, CurvatureIndex curvature,
                       TurnCounter turnCounter, Options options) {
        this.graph = graph;
        this.generator = generator;
        this.curvature = curvature;
        this.turnCounter = turnCounter;
        this.options = options;
    }

    public Options options() {
        return options;
    }

    public List<Variant> plan(Request request) {
        EdgeCost cost = PreferenceCost.wrap(graph, request.profileCost(), curvature, request.preferences());
        List<Candidate> candidates = LongStream.range(0, options.candidates())
                .parallel()
                .mapToObj(i -> generator.generate(request.start(), request.distanceM(), cost, request.seed() + i)
                        .map(loop -> candidate(request.seed() + i, loop, request.speedKmh())))
                .flatMap(Optional::stream)
                .toList();
        return select(candidates, request.preferences().curviness(), options);
    }

    private Candidate candidate(long seed, LoopGenerator.LoopResult loop, double speedKmh) {
        RouteMetrics metrics = RouteMetrics.measure(graph, loop.path(), speedKmh, turnCounter);
        int[] segments = Arrays.stream(loop.path().edges())
                .map(graph::edgeSegment)
                .sorted()
                .distinct()
                .toArray();
        return new Candidate(new Variant(seed, loop, metrics), segments);
    }

    static List<Variant> select(List<Candidate> candidates, double curviness, Options options) {
        List<Candidate> accurate = candidates.stream()
                .filter(c -> Math.abs(c.deviation()) <= options.lengthTolerance())
                .toList();
        List<Candidate> pool = accurate.size() >= options.variants() ? accurate : candidates;

        List<Candidate> byTurns = pool.stream()
                .sorted(Comparator.comparingDouble(Candidate::turnsPerKm).thenComparingLong(Candidate::seed))
                .toList();
        int last = byTurns.size() - 1;

        List<Candidate> ranked = IntStream.rangeClosed(0, last)
                .mapToObj(i -> {
                    Candidate c = byTurns.get(i);
                    double position = last == 0 ? 0.5 : (double) i / last;
                    return new Ranked(c, Math.abs(position - curviness) + DEVIATION_WEIGHT * Math.abs(c.deviation()));
                })
                .sorted(Comparator.comparingDouble(Ranked::score).thenComparingLong(r -> r.candidate().seed()))
                .map(Ranked::candidate)
                .toList();

        List<Candidate> chosen = new ArrayList<>();
        for (Candidate c : ranked) {
            if (chosen.size() == options.variants()) {
                break;
            }
            if (chosen.stream().allMatch(o -> overlap(o.segments(), c.segments()) <= options.maxOverlap())) {
                chosen.add(c);
            }
        }
        chosen.addAll(ranked.stream()
                .filter(c -> !chosen.contains(c))
                .limit(options.variants() - chosen.size())
                .toList());

        return chosen.stream().map(Candidate::variant).toList();
    }

    static double overlap(int[] a, int[] b) {
        if (a.length == 0 || b.length == 0) {
            return 0;
        }
        int i = 0;
        int j = 0;
        int common = 0;
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) {
                common++;
                i++;
                j++;
            } else if (a[i] < b[j]) {
                i++;
            } else {
                j++;
            }
        }
        return (double) common / Math.min(a.length, b.length);
    }
}
