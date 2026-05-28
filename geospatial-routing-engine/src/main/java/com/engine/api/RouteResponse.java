package com.engine.api;

import java.util.List;

import com.engine.routing.Edge;

public record RouteResponse(List<Edge> path, double totalDistanceKms, int segmentCount) {}