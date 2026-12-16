package com.wsyska.kmichalak.routegenerator.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;

public final class GraphAssertions {

    private GraphAssertions() {
    }

    public static void assertSameGraph(CsrGraph expected, CsrGraph actual) {
        assertEquals(expected.nodeCount(), actual.nodeCount(), "liczba węzłów");
        assertEquals(expected.edgeCount(), actual.edgeCount(), "liczba krawędzi");
        assertEquals(expected.segmentCount(), actual.segmentCount(), "liczba segmentów");
        assertEquals(expected.attributeCount(), actual.attributeCount(), "liczba zestawów tagów");
        for (int a = 0; a < expected.attributeCount(); a++) {
            assertEquals(expected.attributeTags(a), actual.attributeTags(a), "zestaw tagów " + a);
        }
        for (int v = 0; v < expected.nodeCount(); v++) {
            assertEquals(expected.lat(v), actual.lat(v), 0, "lat " + v);
            assertEquals(expected.lon(v), actual.lon(v), 0, "lon " + v);
            assertEquals(expected.firstEdge(v), actual.firstEdge(v), "firstEdge " + v);
            assertEquals(expected.endEdge(v), actual.endEdge(v), "endEdge " + v);
        }
        for (int e = 0; e < expected.edgeCount(); e++) {
            assertEquals(expected.edgeSource(e), actual.edgeSource(e), "source " + e);
            assertEquals(expected.edgeTarget(e), actual.edgeTarget(e), "target " + e);
            assertEquals(expected.edgeLength(e), actual.edgeLength(e), 0, "length " + e);
            assertEquals(expected.edgeAttributes(e), actual.edgeAttributes(e), "attributes " + e);
            assertEquals(expected.edgeSegment(e), actual.edgeSegment(e), "segment " + e);
            assertEquals(expected.isReverse(e), actual.isReverse(e), "reverse " + e);
            assertEquals(expected.edgeWayId(e), actual.edgeWayId(e), "wayId " + e);
            assertEquals(expected.edgePointCount(e), actual.edgePointCount(e), "points " + e);
            for (int i = 0; i < expected.edgePointCount(e); i++) {
                assertEquals(expected.edgePointLat(e, i), actual.edgePointLat(e, i), 0);
                assertEquals(expected.edgePointLon(e, i), actual.edgePointLon(e, i), 0);
            }
        }
    }
}
