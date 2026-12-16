package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.CsrGraph;
import com.wsyska.kmichalak.routegenerator.graph.SpatialIndex;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoopPlannerConcurrencyTest {

    private static final int REQUESTS = 20;

    @Test
    void twentySimultaneousRequestsGiveTheSameLoopsAsOneByOne() throws Exception {
        CsrGraph graph = CurvyGrid.build();
        LoopGenerator generator = new LoopGenerator(graph, SpatialIndex.build(graph, 200),
                LoopGenerator.Options.defaults());
        LoopPlanner planner = new LoopPlanner(graph, generator, CurvatureIndex.build(graph), TurnCounter.defaults(),
                LoopPlanner.Options.defaults());

        List<LoopPlanner.Request> requests = new ArrayList<>();
        for (int i = 0; i < REQUESTS; i++) {
            int start = (5 + i % 20) * CurvyGrid.N + 5 + (i * 7) % 20;
            requests.add(new LoopPlanner.Request(start, 5000 + 250 * i, EdgeCost.DISTANCE,
                    new PreferenceCost.Preferences((i % 5) / 4.0, i % 2 == 0), 20, i));
        }
        List<List<LoopPlanner.Variant>> sequential = requests.stream().map(planner::plan).toList();

        ExecutorService pool = Executors.newFixedThreadPool(REQUESTS);
        try {
            CountDownLatch go = new CountDownLatch(1);
            List<Future<List<LoopPlanner.Variant>>> futures = new ArrayList<>();
            for (LoopPlanner.Request request : requests) {
                futures.add(pool.submit(() -> {
                    go.await();
                    return planner.plan(request);
                }));
            }
            go.countDown();
            for (int i = 0; i < REQUESTS; i++) {
                List<LoopPlanner.Variant> parallel = futures.get(i).get(60, TimeUnit.SECONDS);
                assertSameVariants(sequential.get(i), parallel, i);
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private static void assertSameVariants(List<LoopPlanner.Variant> expected, List<LoopPlanner.Variant> actual,
                                           int request) {
        assertTrue(!expected.isEmpty(), "żądanie " + request + " bez wariantów");
        assertEquals(expected.size(), actual.size(), "żądanie " + request);
        for (int v = 0; v < expected.size(); v++) {
            assertEquals(expected.get(v).seed(), actual.get(v).seed(), "żądanie " + request);
            assertArrayEquals(expected.get(v).loop().path().edges(), actual.get(v).loop().path().edges(),
                    "żądanie " + request + ", wariant " + v);
            assertEquals(expected.get(v).metrics(), actual.get(v).metrics(), "żądanie " + request);
        }
    }
}
