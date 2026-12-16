package com.wsyska.kmichalak.routegenerator.graph;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;

import static com.wsyska.kmichalak.routegenerator.graph.GraphAssertions.assertSameGraph;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GraphFileTest {

    private static final GraphFile.Meta META = new GraphFile.Meta(123_456_789L, 1_700_000_000_000L, 42L);

    @Test
    void roundTripPreservesWholeGraph() throws IOException {
        GraphBuilder b = new GraphBuilder();
        int a = b.addNode(50.87, 20.63);
        int c = b.addNode(50.88, 20.64);
        int d = b.addNode(50.86, 20.65);
        b.addNode(51.0, 21.0);
        int track = b.attributes(Map.of("highway", "track", "surface", "gravel", "name", "Łąkowa \"Ś\""));
        int oneway = b.attributes(Map.of("highway", "primary", "oneway", "yes"));
        b.addWaySegment(a, c, 1500.5, track, 987_654_321_012L,
                new float[] {50.872f, 50.876f}, new float[] {20.632f, 20.636f}, 2);
        b.addWaySegment(c, d, 2100, oneway, 5L, new float[0], new float[0], 0);
        b.addEdge(d, a, 900);
        CsrGraph graph = b.build();

        Path file = tempDir().resolve("test.graph");
        GraphFile.write(graph, META, file);

        assertEquals(META, GraphFile.readMeta(file));
        assertSameGraph(graph, GraphFile.read(file));
    }

    @Test
    void emptyGraphRoundTrip() throws IOException {
        CsrGraph graph = new GraphBuilder().build();
        Path file = tempDir().resolve("empty.graph");

        GraphFile.write(graph, META, file);

        assertSameGraph(graph, GraphFile.read(file));
    }

    @Test
    void arraysLargerThanWriteBuffer() throws IOException {
        GraphBuilder b = new GraphBuilder();
        int n = 1_200_000;
        for (int i = 0; i < n; i++) {
            b.addNode(50 + i * 1e-6, 20);
        }
        for (int i = 0; i + 1 < n; i++) {
            b.addWaySegment(i, i + 1, i % 1000, 0, i, new float[0], new float[0], 0);
        }
        CsrGraph graph = b.build();
        Path file = tempDir().resolve("big.graph");

        GraphFile.write(graph, META, file);
        CsrGraph read = GraphFile.read(file);

        assertEquals(graph.edgeCount(), read.edgeCount());
        for (int e = 0; e < graph.edgeCount(); e += 997) {
            assertEquals(graph.edgeTarget(e), read.edgeTarget(e));
            assertEquals(graph.edgeLength(e), read.edgeLength(e), 0);
            assertEquals(graph.edgeWayId(e), read.edgeWayId(e));
        }
        assertEquals(graph.lat(n - 1), read.lat(n - 1), 0);
    }

    @Test
    void rejectsOtherFiles() throws IOException {
        Path dir = tempDir();
        Path garbage = dir.resolve("garbage.graph");
        Files.write(garbage, "to nie jest graf, tylko zwykły tekst o długości ponad 36 bajtów".getBytes());

        assertThrows(GraphFile.FormatException.class, () -> GraphFile.read(garbage));
        assertThrows(GraphFile.FormatException.class, () -> GraphFile.readMeta(garbage));
    }

    @Test
    void rejectsTruncatedFile() throws IOException {
        GraphBuilder b = new GraphBuilder();
        for (int i = 0; i < 1000; i++) {
            b.addNode(50 + i * 1e-4, 20);
        }
        for (int i = 0; i + 1 < 1000; i++) {
            b.addBidirectionalEdge(i, i + 1, 10);
        }
        Path dir = tempDir();
        Path file = dir.resolve("full.graph");
        GraphFile.write(b.build(), META, file);
        byte[] bytes = Files.readAllBytes(file);
        Path truncated = dir.resolve("truncated.graph");
        Files.write(truncated, Arrays.copyOf(bytes, bytes.length / 2));

        assertThrows(IOException.class, () -> GraphFile.read(truncated));
    }

    @Test
    void overwritesExistingFile() throws IOException {
        Path file = tempDir().resolve("g.graph");
        GraphBuilder small = new GraphBuilder();
        small.addNode(1, 1);
        GraphFile.write(small.build(), META, file);
        GraphBuilder bigger = new GraphBuilder();
        bigger.addNode(1, 1);
        bigger.addNode(2, 2);
        bigger.addBidirectionalEdge(0, 1, 5);

        GraphFile.write(bigger.build(), new GraphFile.Meta(1, 2, 3), file);

        assertEquals(2, GraphFile.read(file).nodeCount());
        assertEquals(new GraphFile.Meta(1, 2, 3), GraphFile.readMeta(file));
        try (var files = Files.list(file.getParent())) {
            assertEquals(1, files.count(), "nie powinny zostać pliki tymczasowe");
        }
    }

    private static Path tempDir() throws IOException {
        Path dir = Files.createTempDirectory("graphfile-test");
        dir.toFile().deleteOnExit();
        return dir;
    }
}
