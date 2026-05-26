package com.engine.routing;

public record SearchNode(long vertexId, double gCost, double fCost) implements Comparable<SearchNode> {
    @Override
    public int compareTo(SearchNode other) {
        return Double.compare(this.fCost, other.fCost);
    }
}
