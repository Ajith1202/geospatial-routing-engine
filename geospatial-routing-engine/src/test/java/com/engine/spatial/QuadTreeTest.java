package com.engine.spatial;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class QuadTreeTest {

    private QuadTree<Point> quadtree;
    // Define a 1x1 degree bounding box (roughly a large metropolitan area)
    private final BoundingBox cityBounds = new BoundingBox(17.0, 18.0, 78.0, 79.0);

    @BeforeEach
    void setUp() {
        // Create a tree with a tight capacity of 4 to force rapid subdivision
        quadtree = new QuadTree<>(cityBounds, 4);
    }

    @Test
    void testInsertAndRangeQuery() {
        // 1. Insert points scattered across the region
        Point p1 = new Point(17.2, 78.2); // Southwest quadrant
        Point p2 = new Point(17.3, 78.3); // Southwest quadrant
        Point p3 = new Point(17.8, 78.8); // Northeast quadrant
        Point p4 = new Point(17.9, 78.9); // Northeast quadrant
        Point p5 = new Point(17.55, 78.55); // Near center

        assertTrue(quadtree.insert(p1));
        assertTrue(quadtree.insert(p2));
        assertTrue(quadtree.insert(p3));
        assertTrue(quadtree.insert(p4));
        
        // This 5th insertion MUST trigger a subdivision because capacity is 4
        assertTrue(quadtree.insert(p5));

        // 2. Query a tight bounding box around the Southwest quadrant elements
        BoundingBox queryArea = new BoundingBox(17.0, 17.4, 78.0, 78.4);
        List<Point> results = quadtree.queryRange(queryArea, new ArrayList<>());

        // 3. Verify correctness
        assertEquals(2, results.size(), "Should only find the 2 points inside the query box");
        assertTrue(results.contains(p1));
        assertTrue(results.contains(p2));
        assertFalse(results.contains(p3), "Should not contain points far outside the query box");
    }

    @Test
    void testRejectOutOfBounds() {
        // A point completely outside our configured tree boundary
        Point farAway = new Point(40.0, -74.0); 
        assertFalse(quadtree.insert(farAway), "Quadtree should reject points outside its boundary");
    }

    @Test
    void benchmarkQuadtreeVsLinearScan() {
        int totalPoints = 50_000;
        List<Point> flatList = new ArrayList<>(totalPoints);
        
        // 1. Seed a realistic pool of 50,000 drivers across our city bounds
        for (int i = 0; i < totalPoints; i++) {
            double lat = cityBounds.minLat() + Math.random() * (cityBounds.maxLat() - cityBounds.minLat());
            double lon = cityBounds.minLon() + Math.random() * (cityBounds.maxLon() - cityBounds.minLon());
            Point driver = new Point(lat, lon);
            
            quadtree.insert(driver);
            flatList.add(driver);
        }

        // 2. Define a dense localized query area
        BoundingBox queryArea = new BoundingBox(17.4, 17.5, 78.4, 78.5);

        // --- WARMUP PHASE ---
        // Execute both search mechanisms 5,000 times to let HotSpot optimize the execution paths
        for (int i = 0; i < 5_000; i++) {
            // Warm up linear scan
            for (Point p : flatList) {
                if (queryArea.contains(p)) { /* no-op */ }
            }
            // Warm up Quadtree scan
            quadtree.queryRange(queryArea, new ArrayList<>());
        }

        // --- Benchmark 1: Brute Force Linear Scan O(N) ---
        long startLinear = System.nanoTime();
        List<Point> linearResults = new ArrayList<>();
        for (Point p : flatList) {
            if (queryArea.contains(p)) {
                linearResults.add(p);
            }
        }
        long endLinear = System.nanoTime();
        long linearDurationMicros = (endLinear - startLinear) / 1000;

        // --- Benchmark 2: Quadtree Spatial Search O(log N) ---
        long startTree = System.nanoTime();
        List<Point> treeResults = quadtree.queryRange(queryArea, new ArrayList<>());
        long endTree = System.nanoTime();
        long treeDurationMicros = (endTree - startTree) / 1000;

        // 3. System Assertions & Telemetry Output
        System.out.println("\n=== SPATIAL BENCHMARK PERFORMANCE RESULTS ===");
        System.out.println("Total Indexed Elements : " + totalPoints);
        System.out.println("Elements Found in Range: " + treeResults.size());
        System.out.println("Linear Scan Duration   : " + linearDurationMicros + " µs");
        System.out.println("Quadtree Scan Duration : " + treeDurationMicros + " µs");
        System.out.println("Performance Multiplier : " + (double) linearDurationMicros / treeDurationMicros + "x faster");
        System.out.println("=============================================\n");

        // Correctness Guard: The results must be identical
        assertEquals(linearResults.size(), treeResults.size(), "Quadtree missed elements during branch pruning!");
    }
}