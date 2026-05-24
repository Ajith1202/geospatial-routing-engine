package com.engine.routing;

public record SearchNode(long vertexId, double currentDistance) implements Comparable<SearchNode> {
    @Override
    public int compareTo(SearchNode other) {
        return Double.compare(this.currentDistance, other.currentDistance);
    }
}
