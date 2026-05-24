package com.engine.routing;

public record Edge(long fromVertexId, long toVertexId, double weightInMeters, double speedLimitKmph) {}