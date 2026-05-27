package com.engine;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.engine.routing.AStarRouter;
import com.engine.routing.DijkstraRouter;
import com.engine.routing.Edge;
import com.engine.routing.Graph;
import com.engine.routing.OsmMapParser;
import com.engine.routing.ParsingPhase;
import com.engine.routing.Router;
import com.engine.routing.Vertex;
import com.engine.spatial.BoundingBox;
import com.engine.spatial.QuadTree;

import crosby.binary.osmosis.OsmosisReader;

/**
 * +-------------------+
    |  Read OSM File    |
    |   (Pass 1)        | -> Run parser with DISCOVER_ROADS phase.
    +-------------------+
            |
            v
    +-------------------+
    |   Extract State   | -> Pull out the completed activeNodeSet and edge list.
    +-------------------+
            |
            v
    +-------------------+
    |  Read OSM File    |
    |   (Pass 2)        | -> Run a fresh stream task with HARVEST_VERTICES phase,
    +-------------------+    passing in the discovered set.
            |
            v
    +-------------------+
    |  Post-Processing  | -> Loop over the edges list. For every edge, grab the 
    | Weight Evaluation |    matching 'from' and 'to' Vertex coordinates from your 
    +-------------------+    harvested map and calculate the true distance.
 */
public class RoutingEngineApp {

    private static final double EARTH_RADIUS = 6371.0;

    public static void main(String[] args) {

        File file = Paths.get("map-data", "graph.bin").toFile();
        Graph graph;

        if (file.exists()) {
            graph = GraphSerializer.load(Paths.get("map-data", "graph.bin").toString());
        } else {

            Path pbfPath = Paths.get("map-data", "telangana.osm.pbf");
            File mapFile = pbfPath.toFile();
            
            OsmMapParser discoverRoadsParser = new OsmMapParser(ParsingPhase.DISCOVER_ROADS);
            OsmosisReader discoverRoadsReader = new OsmosisReader(mapFile);
            
            discoverRoadsReader.setSink(discoverRoadsParser);
            long startTime = System.currentTimeMillis();
            System.out.println("=================================================");
            System.out.println("   INITIALIZING GEOSPATIAL GEOMETRY ENGINE       ");
            System.out.println("=================================================");
            
            // --- PASS 1 ---
            System.out.print("[PASS 1] Discovering drivable road networks... ");
            long p1Start = System.currentTimeMillis();
            
            discoverRoadsReader.run();

            long p1End = System.currentTimeMillis();
            System.out.println("DONE");
            System.out.printf("  └─ Discovered Edges    : %,d\n", discoverRoadsParser.getEdges().size());
            System.out.printf("  └─ Unique Intersections: %,d\n", discoverRoadsParser.getActiveNodeSet().size());
            System.out.printf("  └─ Pass 1 Duration     : %,d ms\n\n", (p1End - p1Start));


            Set<Long> activeNodeSet = discoverRoadsParser.getActiveNodeSet();

            OsmMapParser harvestVerticesParser = new OsmMapParser(ParsingPhase.HARVEST_VERTICES, activeNodeSet);
            OsmosisReader havestVerticesReader = new OsmosisReader(mapFile);

            havestVerticesReader.setSink(harvestVerticesParser);

            System.out.print("[PASS 2] Harvesting intersection coordinates... ");
            long p2Start = System.currentTimeMillis();
            
            havestVerticesReader.run();

            long p2End = System.currentTimeMillis();
            System.out.println("DONE");
            System.out.printf("  └─ Harvested Vertices  : %,d\n", harvestVerticesParser.getVertices().size());
            System.out.printf("  └─ Pass 2 Duration     : %,d ms\n\n", (p2End - p2Start));

            Map<Long, Vertex> vertices = harvestVerticesParser.getVertices();
            List<Edge> edges = discoverRoadsParser.getEdges();

            // --- POST-PROCESSING ---
            System.out.print("[PHASE 3] Executing Haversine edge weight transformations... ");
            long p3Start = System.currentTimeMillis();

            List<Edge> newEdges = calculateEdgeWeights(edges, vertices);

            long p3End = System.currentTimeMillis();
            System.out.println("DONE");
            System.out.printf("  └─ Validated Weighted Edges: %,d\n", newEdges.size());
            System.out.printf("  └─ Transformation Duration : %,d ms\n\n", (p3End - p3Start));

            // --- SYSTEM TOTALS ---
            long totalTime = System.currentTimeMillis() - startTime;
            Runtime runtime = Runtime.getRuntime();
            long memoryUsedBytes = runtime.totalMemory() - runtime.freeMemory();
            
            System.out.println("=================================================");
            System.out.println("   GRAPH INGESTION PIPELINE COMPLETE             ");
            System.out.println("=================================================");
            System.out.printf("Total Execution Time : %,d ms\n", totalTime);
            System.out.printf("Heap Memory Footprint: %,.2f MB\n", memoryUsedBytes / (1024.0 * 1024.0));
            System.out.println("=================================================");

            graph = new Graph(vertices);
            for (Edge edge : newEdges) {
                graph.addEdge(edge);
            }

            GraphSerializer.save(graph, Paths.get("map-data", "graph.bin").toString());
        }

        double minLat = Double.MAX_VALUE, maxLat = Double.MIN_VALUE, minLon = Double.MAX_VALUE, maxLon = Double.MIN_VALUE;
        for (Vertex v : graph.getVertices().values()) {
            minLat = Math.min(minLat, v.getLatitude());
            minLon = Math.min(minLon, v.getLongitude());

            maxLat = Math.max(maxLat, v.getLatitude());
            maxLon = Math.max(maxLon, v.getLongitude());
        }

        QuadTree<Vertex> tree = new QuadTree<>(new BoundingBox(minLat, maxLat, minLon, maxLon), 128);

        for (Vertex v : graph.getVertices().values()) {
            tree.insert(v);
        }
        
        // 1. Snap User Coordinates to your Graph Nodes using your new helper
        System.out.println("\nExecuting Snap-to-Road coordinate lookups...");
        long startNodeId = findNearestVertexId(tree, 17.4344, 78.5015);
        long targetNodeId = findNearestVertexId(tree, 17.3616, 78.4747);

        System.out.printf("  └─ Origin Snapped to Node ID: %d\n", startNodeId);
        System.out.printf("  └─ Target Snapped to Node ID: %d\n", targetNodeId);

        // 2. Execute the pathfinder
        System.out.print("\n[ROUTING] Computing shortest path via Dijkstra... ");
        Router router = new DijkstraRouter();

        long routeStart = System.currentTimeMillis();
        List<Edge> finalPath = router.findRoute(graph, startNodeId, targetNodeId);
        long routeEnd = System.currentTimeMillis();

        System.out.println("DONE");

        // 3. Accumulate total path metrics
        double totalDistanceMeters = 0.0;
        for (Edge e : finalPath) {
            totalDistanceMeters += e.weightInKilometers();
        }

        System.out.println("=================================================");
        System.out.println("   ROUTE PLANNER METRICS                         ");
        System.out.println("=================================================");
        System.out.printf("Path Segment Count: %,d edges\n", finalPath.size());
        System.out.printf("Total Journey Cost: %,.2f km\n", totalDistanceMeters);
        System.out.printf("Pathfinding Delay : %,d ms\n", (routeEnd - routeStart));
        System.out.println("=================================================");

        // 2. Execute the pathfinder
        System.out.print("\n[ROUTING] Computing shortest path via A-Star... ");
        router = new AStarRouter();

        routeStart = System.currentTimeMillis();
        List<Edge> finalPath2 = router.findRoute(graph, startNodeId, targetNodeId);
        routeEnd = System.currentTimeMillis();

        System.out.println("DONE");

        // 3. Accumulate total path metrics
        totalDistanceMeters = 0.0;
        for (Edge e : finalPath2) {
            totalDistanceMeters += e.weightInKilometers();
        }

        System.out.println("=================================================");
        System.out.println("   ROUTE PLANNER METRICS                         ");
        System.out.println("=================================================");
        System.out.printf("Path Segment Count: %,d edges\n", finalPath2.size());
        System.out.printf("Total Journey Cost: %,.2f km\n", totalDistanceMeters);
        System.out.printf("Pathfinding Delay : %,d ms\n", (routeEnd - routeStart));
        System.out.println("=================================================");
    }

    public static long findNearestVertexId(QuadTree<Vertex> tree, double targetLatitude, double targetLongitude) {

        double minLat = targetLatitude - 0.01, maxLat = targetLatitude + 0.01;
        double minLon = targetLongitude - 0.01, maxLon = targetLongitude + 0.01;

        List<Vertex> vertices = tree.queryRange(new BoundingBox(minLat, maxLat, minLon, maxLon), new ArrayList<>());

        while (vertices.isEmpty()) {

            minLat = minLat - 0.01;
            maxLat = maxLat + 0.01;
            minLon = minLon - 0.01;
            maxLon = maxLon + 0.01;

            vertices = tree.queryRange(new BoundingBox(minLat, maxLat, minLon, maxLon), vertices);
        }

        double closestDistance = Double.MAX_VALUE;
        long closestVertexId = -1;

        for (Vertex v : vertices) {
            double currentDistance = calculateDistance(targetLatitude, targetLongitude, v.getLatitude(), v.getLongitude());
            if (currentDistance < closestDistance) {
                closestDistance = currentDistance;
                closestVertexId = v.id();
            }
        }

        return closestVertexId;
    }

    private static List<Edge> calculateEdgeWeights(List<Edge> edges, Map<Long, Vertex> vertices) {

        List<Edge> newEdges = new ArrayList<>();

        for (Edge edge : edges) {
            Vertex fromVertex = vertices.get(edge.fromVertexId());
            Vertex toVertex = vertices.get(edge.toVertexId());

            if (fromVertex == null || toVertex == null) {
                continue;
            }

            double edgeWeight = calculateDistance(fromVertex.getLatitude(), fromVertex.getLongitude(), toVertex.getLatitude(), toVertex.getLongitude());
            Edge newEdge = new Edge(edge.fromVertexId(), edge.toVertexId(), edgeWeight, 0.0);
            newEdges.add(newEdge);
        }

        return newEdges;
    }

    private static double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        // Convert degrees to radians
        double lat1Rad = Math.toRadians(lat1);
        double lon1Rad = Math.toRadians(lon1);
        double lat2Rad = Math.toRadians(lat2);
        double lon2Rad = Math.toRadians(lon2);

        // Differences in coordinates
        double deltaLat = lat2Rad - lat1Rad;
        double deltaLon = lon2Rad - lon1Rad;

        // Haversine formula components
        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
                 + Math.cos(lat1Rad) * Math.cos(lat2Rad)
                 * Math.sin(deltaLon / 2) * Math.sin(deltaLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        // Resulting distance
        return EARTH_RADIUS * c;
    }
}
