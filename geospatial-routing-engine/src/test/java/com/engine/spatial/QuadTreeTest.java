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
}