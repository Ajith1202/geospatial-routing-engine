package com.engine.routing;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

public class AStarRouter implements Router{

    private static final double EARTH_RADIUS = 6371.0;

    @Override
    public List<Edge> findRoute(Graph graph, long startVertexId, long targetVertexId) {

        Map<Long, Double> shortestDistanceMap = new HashMap<>();
        Map<Long, Edge> parentEdgesMap = new HashMap<>();
        PriorityQueue<SearchNode> queue = new PriorityQueue<>();

        shortestDistanceMap.put(startVertexId, 0.0);
        
        Vertex startVertex = graph.getVertex(startVertexId);
        Vertex targetVertex = graph.getVertex(targetVertexId);
        queue.add(new SearchNode(startVertexId, 0.0, getHeuristicDistance(startVertex.getLatitude(), startVertex.getLongitude(), targetVertex.getLatitude(), targetVertex.getLongitude())));

        while (!queue.isEmpty()) {

            SearchNode node = queue.poll();

            if (node.vertexId() == targetVertexId) {
                // Prepare list and return
                return prepareRouteList(startVertexId, targetVertexId, parentEdgesMap);
            }

            if (node.gCost() > shortestDistanceMap.getOrDefault(node.vertexId(), Double.MAX_VALUE)) {
                continue;
            }

            for (Edge edge : graph.getOutgoingEdges(node.vertexId())) {
                double tentativeDistance = node.gCost() + edge.weightInKilometers();
                double existingBestDistance = shortestDistanceMap.getOrDefault(edge.toVertexId(), Double.MAX_VALUE);

                if (tentativeDistance < existingBestDistance) {
                    shortestDistanceMap.put(edge.toVertexId(), tentativeDistance);
                    parentEdgesMap.put(edge.toVertexId(), edge);

                    Vertex toVertex = graph.getVertex(edge.toVertexId());
                    queue.add(new SearchNode(edge.toVertexId(), tentativeDistance, tentativeDistance + getHeuristicDistance(toVertex.getLatitude(), toVertex.getLongitude(), targetVertex.getLatitude(), targetVertex.getLongitude())));
                }
            }

        }

        return List.of();
    }

    private double getHeuristicDistance(double lat1, double lon1, double lat2, double lon2) {
    
        // 1. Calculate the strict, mathematically shortest great-circle distance
        double rawPhysicalMeters = getHaversineDistance(
            lat1, lon1, 
            lat2, lon2
        );

        return rawPhysicalMeters;
    }

    @SuppressWarnings("unused")
    private double getEquiRectangularDistanceApproximation(double lat1, double lon1, double lat2, double lon2) {
        double lat1Rad = Math.toRadians(lat1);
        double lat2Rad = Math.toRadians(lat2);
        double deltaLonRad = Math.toRadians(lon2 - lon1);
        double deltaLatRad = Math.toRadians(lat2 - lat1);

        double x = deltaLonRad * Math.cos((lat1Rad + lat2Rad) / 2.0);
        double y = deltaLatRad;
        
        return Math.sqrt(x * x + y * y) * EARTH_RADIUS;
    }

    private List<Edge> prepareRouteList(long startVertexId, long targetVertexId, Map<Long, Edge> parentEdgesMap) {

        List<Edge> route = new ArrayList<>();
        Edge curr = parentEdgesMap.get(targetVertexId);

        while (curr != null) {

            route.add(curr);
            curr = parentEdgesMap.get(curr.fromVertexId());

        }

        return route.reversed();
    }

    private double getHaversineDistance(double lat1, double lon1, double lat2, double lon2) {
        double lat1Rad = Math.toRadians(lat1);
        double lon1Rad = Math.toRadians(lon1);
        double lat2Rad = Math.toRadians(lat2);
        double lon2Rad = Math.toRadians(lon2);

        double deltaLat = lat2Rad - lat1Rad;
        double deltaLon = lon2Rad - lon1Rad;

        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
                + Math.cos(lat1Rad) * Math.cos(lat2Rad)
                * Math.sin(deltaLon / 2) * Math.sin(deltaLon / 2);
                
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS * c;
    }
}
