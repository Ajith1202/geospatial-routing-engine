package com.engine.routing;

import com.engine.spatial.SpatialElement;

public record Vertex(long id, double latitude, double longitude) implements SpatialElement {

    @Override
    public double getLatitude() {
        return this.latitude;
    }

    @Override
    public double getLongitude() {
        return this.longitude;
    }
    
}
