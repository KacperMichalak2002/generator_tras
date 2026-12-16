package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.CsrGraph;
import com.wsyska.kmichalak.routegenerator.graph.GraphBuilder;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RouteSegmentsTest {

    @Test
    void surfaceTypesFromTagsAndRoadClass() {
        assertEquals(SurfaceType.ASPHALT, SurfaceType.of(Map.of("highway", "residential", "surface", "asphalt")));
        assertEquals(SurfaceType.PAVED, SurfaceType.of(Map.of("highway", "footway", "surface", "paving_stones")));
        assertEquals(SurfaceType.GRAVEL, SurfaceType.of(Map.of("highway", "track", "surface", "compacted")));
        assertEquals(SurfaceType.DIRT, SurfaceType.of(Map.of("highway", "path", "surface", "ground")));
        assertEquals(SurfaceType.ASPHALT, SurfaceType.of(Map.of("highway", "secondary")));
        assertEquals(SurfaceType.PAVED, SurfaceType.of(Map.of("highway", "track", "tracktype", "grade1")));
        assertEquals(SurfaceType.GRAVEL, SurfaceType.of(Map.of("highway", "track", "tracktype", "grade2")));
        assertEquals(SurfaceType.DIRT, SurfaceType.of(Map.of("highway", "track")));
        assertEquals(SurfaceType.UNKNOWN, SurfaceType.of(Map.of("highway", "residential")));
        assertEquals(SurfaceType.UNKNOWN, SurfaceType.of(Map.of("highway", "residential", "surface", "odd")));
    }

    @Test
    void detailedSurfaceAgreesWithPavedAndUnpavedSplit() {
        assertEquals(Surface.PAVED, Surface.of(Map.of("highway", "primary")));
        assertEquals(Surface.UNPAVED, Surface.of(Map.of("highway", "track", "tracktype", "grade2")));
        assertEquals(Surface.UNPAVED, Surface.of(Map.of("highway", "track", "surface", "fine_gravel")));
        assertEquals(Surface.UNKNOWN, Surface.of(Map.of("highway", "path")));
    }

    @Test
    void roadTypesFromTags() {
        assertEquals(RoadType.CYCLEWAY, RoadType.of(Map.of("highway", "cycleway")));
        assertEquals(RoadType.CYCLEWAY, RoadType.of(Map.of("highway", "footway", "bicycle", "designated")));
        assertEquals(RoadType.PATH, RoadType.of(Map.of("highway", "footway", "bicycle", "yes")));
        assertEquals(RoadType.BIKE_LANE, RoadType.of(Map.of("highway", "secondary", "cycleway", "lane")));
        assertEquals(RoadType.MAIN, RoadType.of(Map.of("highway", "primary")));
        assertEquals(RoadType.LOCAL, RoadType.of(Map.of("highway", "tertiary")));
        assertEquals(RoadType.LOCAL, RoadType.of(Map.of("highway", "residential", "cycleway", "no")));
        assertEquals(RoadType.TRACK, RoadType.of(Map.of("highway", "track")));
        assertEquals(RoadType.PATH, RoadType.of(Map.of("highway", "path")));
    }

    @Test
    void runsJoinNeighboursAndPointIntoTheRouteLine() {
        GraphBuilder b = new GraphBuilder();
        int a = b.addNode(50.80, 20.55);
        int c = b.addNode(50.80, 20.56);
        int d = b.addNode(50.80, 20.57);
        int e = b.addNode(50.81, 20.57);
        int asphalt = b.attributes(Map.of("highway", "residential", "surface", "asphalt"));
        int lane = b.attributes(Map.of("highway", "residential", "surface", "asphalt", "cycleway", "lane"));
        int track = b.attributes(Map.of("highway", "track", "surface", "gravel"));
        b.addWaySegment(a, c, 700, asphalt, 1, new float[] {50.801f, 50.801f}, new float[] {20.553f, 20.557f}, 2);
        b.addWaySegment(c, d, 700, lane, 2, new float[0], new float[0], 0);
        b.addWaySegment(d, e, 1400, track, 3, new float[] {50.805f}, new float[] {20.571f}, 1);
        CsrGraph g = b.build();
        PathResult path = new AStar(g).route(a, e, EdgeCost.DISTANCE).orElseThrow();

        RouteSegments segments = RouteSegments.of(g, path);

        assertEquals(List.of(new RouteSegments.Run("asphalt", 0, 4, 1400), new RouteSegments.Run("gravel", 4, 6, 1400)),
                segments.surface());
        assertEquals(List.of("local", "bike_lane", "track"),
                segments.road().stream().map(RouteSegments.Run::category).toList());
        assertEquals(List.of(0, 3, 4), segments.road().stream().map(RouteSegments.Run::from).toList());
        String json = GeoJson.feature(g, path, Map.of());
        assertEquals(7, json.split("\\],\\[").length, "linia trasy ma 7 punktów");
    }

    @Test
    void sharesAddUpAndStartWithTheLargest() {
        List<RouteSegments.Run> runs = List.of(
                new RouteSegments.Run("asphalt", 0, 2, 300),
                new RouteSegments.Run("gravel", 2, 5, 600),
                new RouteSegments.Run("asphalt", 5, 6, 100));

        Map<String, Double> shares = new RouteSegments(runs, runs).surfaceShares();

        assertEquals(List.of("gravel", "asphalt"), List.copyOf(shares.keySet()));
        assertEquals(0.6, shares.get("gravel"), 1e-9);
        assertEquals(1.0, shares.values().stream().mapToDouble(Double::doubleValue).sum(), 1e-9);
        assertTrue(new RouteSegments(List.of(), List.of()).surfaceShares().isEmpty());
    }

    @Test
    void geoJsonWritesListsAndMaps() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("runs", List.of(List.of("asphalt", 0, 4)));
        props.put("shares", Map.of("gravel", 60.0));
        props.put("saved", true);

        String json = GeoJson.feature(new GraphBuilder().build(), new PathResult(new int[] {0}, new int[0], 0, 0),
                props);

        assertTrue(json.contains("\"runs\":[[\"asphalt\",0,4]],\"shares\":{\"gravel\":60.0},\"saved\":true"), json);
    }
}
