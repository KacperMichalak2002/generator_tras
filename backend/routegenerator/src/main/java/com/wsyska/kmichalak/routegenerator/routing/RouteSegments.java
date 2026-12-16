package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.Graph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public record RouteSegments(List<Run> surface, List<Run> road) {

    public record Run(String category, int from, int to, double lengthM) {
    }

    public RouteSegments {
        surface = List.copyOf(surface);
        road = List.copyOf(road);
    }

    public static RouteSegments of(Graph graph, PathResult path) {
        return new RouteSegments(
                runs(graph, path, tags -> SurfaceType.of(tags).code()),
                runs(graph, path, tags -> RoadType.of(tags).code()));
    }

    public Map<String, Double> surfaceShares() {
        return shares(surface);
    }

    public Map<String, Double> roadShares() {
        return shares(road);
    }

    private static List<Run> runs(Graph graph, PathResult path, Function<Map<String, String>, String> category) {
        List<Run> runs = new ArrayList<>();
        int index = 0;
        for (int e : path.edges()) {
            int to = index + graph.edgePointCount(e) - 1;
            String code = category.apply(graph.edgeTags(e));
            double length = graph.edgeLength(e);
            Run last = runs.isEmpty() ? null : runs.get(runs.size() - 1);
            if (last != null && last.category().equals(code)) {
                runs.set(runs.size() - 1, new Run(code, last.from(), to, last.lengthM() + length));
            } else {
                runs.add(new Run(code, index, to, length));
            }
            index = to;
        }
        return Collections.unmodifiableList(runs);
    }

    private static Map<String, Double> shares(List<Run> runs) {
        double total = runs.stream().mapToDouble(Run::lengthM).sum();
        if (total == 0) {
            return Map.of();
        }
        return runs.stream()
                .collect(Collectors.groupingBy(Run::category, LinkedHashMap::new,
                        Collectors.summingDouble(Run::lengthM)))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue() / total,
                        (a, b) -> a, LinkedHashMap::new));
    }
}
