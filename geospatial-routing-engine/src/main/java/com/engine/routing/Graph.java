package com.engine.routing;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Graph {

    private final Map<Long, Vertex> vertices;
    private final Map<Long, List<Edge>> adjacencyList;

    public Graph(Map<Long, Vertex> vertices) {
        this.vertices = vertices;
        this.adjacencyList = new HashMap<>();

        // Pre-allocate the buckets to prevent map resizing thrashing
        for (Long vertexId : vertices.keySet()) {
            this.adjacencyList.put(vertexId, new ArrayList<>(4)); // Most roads have <= 4 exits
        }
    }

    public void addEdge(Edge edge) {
        List<Edge> exits = this.adjacencyList.get(edge.fromVertexId());

        if (exits != null) {
            exits.add(edge);
        }
    }

    public List<Edge> getOutgoingEdges(long vertexId) {
        return adjacencyList.getOrDefault(vertexId, List.of());
    }

    public Vertex getVertex(long vertexId) {
        return vertices.get(vertexId);
    }

    public int getVertexCount() {
        return vertices.size();
    }

    public int getEdgeCount() {
        return adjacencyList.size();
    }

    public Map<Long, Vertex> getVertices() {
        return vertices;
    }

    public Map<Long, List<Edge>> getAdjacencyList() {
        return adjacencyList;
    }

}
