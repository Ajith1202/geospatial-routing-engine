package com.engine.routing;

import java.util.List;

public interface Router {
    /**
     * Finds the shortest path between a starting vertex and a target destination vertex.
     * @return An ordered list of Edge records forming the continuous path, 
     *         or an empty list if no path exists.
     */
    List<Edge> findRoute(Graph graph, long startVertexId, long targetVertexId);
}