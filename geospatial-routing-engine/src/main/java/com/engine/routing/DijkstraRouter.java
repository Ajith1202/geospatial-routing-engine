package com.engine.routing;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

public class DijkstraRouter implements Router {

    @Override
    public List<Edge> findRoute(Graph graph, long startVertexId, long targetVertexId) {

        Map<Long, Double> shortestDistanceMap = new HashMap<>();
        Map<Long, Edge> parentEdgesMap = new HashMap<>();
        PriorityQueue<SearchNode> queue = new PriorityQueue<>();

        shortestDistanceMap.put(startVertexId, 0.0);
        queue.add(new SearchNode(startVertexId, 0.0, 0.0));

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
                    queue.add(new SearchNode(edge.toVertexId(), tentativeDistance, tentativeDistance));
                }
            }

        }

        return List.of();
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
    
}
