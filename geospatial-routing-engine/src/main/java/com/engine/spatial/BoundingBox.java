package com.engine.spatial;

public record BoundingBox(double minLat, double maxLat, double minLon, double maxLon) {
    public boolean contains(SpatialElement element) {
        return element.getLatitude() >= minLat && element.getLatitude() <= maxLat
            && element.getLongitude() >= minLon && element.getLongitude() <= maxLon;
    }

    public boolean intersects(BoundingBox other) {
        return !(other.minLat > this.maxLat || other.minLon > this.maxLon
            || other.maxLat < this.minLat || other.maxLon < this.minLon
        );
    }
}
