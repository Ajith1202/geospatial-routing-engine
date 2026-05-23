package com.engine.spatial;

public record Point(double latitude, double longitude) implements SpatialElement {

    @Override
    public double getLatitude() {
        return this.latitude;
    }
    
    @Override
    public double getLongitude() {
        return this.longitude;
    }
}
