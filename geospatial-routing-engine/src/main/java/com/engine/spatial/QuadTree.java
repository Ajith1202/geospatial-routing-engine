package com.engine.spatial;

import java.util.ArrayList;
import java.util.List;

public class QuadTree<T extends SpatialElement> {
    private final BoundingBox boundary;
    private final int capacity;
    private final List<T> elements;

    // Subtrees
    private QuadTree<T> northWest;
    private QuadTree<T> northEast;
    private QuadTree<T> southWest;
    private QuadTree<T> southEast;
    private boolean divided = false;
    
    public QuadTree(BoundingBox boundary, int capacity) {
        this.boundary = boundary;
        this.capacity = capacity;
        this.elements = new ArrayList<>();
    }

    public boolean insert(T element) {
        // Boundary check to see if T is inside this.boundary
        if (!this.boundary.contains(element)) {
            return false;
        }

        if (!this.divided) {        
            // If node is not yet divided and element list is under capacity, push item and return true
            if (this.elements.size() < this.capacity) {
                this.elements.add(element);
                return true;
            }

            // We are at capacity and not yet divided -> time to split
            subdivide();
        }

        // Now it has all 4 divisions (either created above just now, or already divided earlier sometime)
        // Try inserting into all 4, whichever is encompassing the element, will insert and return true.
        if (this.northWest.insert(element)) return true;
        if (this.northEast.insert(element)) return true;
        if (this.southWest.insert(element)) return true;
        if (this.southEast.insert(element)) return true;

        return false;
    }

    private void subdivide() {

        double midLat = (this.boundary.minLat() + this.boundary.maxLat()) / 2.0;
        double midLon = (this.boundary.minLon() + this.boundary.maxLon()) / 2.0;

        this.northWest = new QuadTree<>(new BoundingBox(midLat, this.boundary.maxLat(), this.boundary.minLon(), midLon), capacity);
        this.northEast = new QuadTree<>(new BoundingBox(midLat, this.boundary.maxLat(), midLon, this.boundary.maxLon()), capacity);
        this.southWest = new QuadTree<>(new BoundingBox(this.boundary.minLat(), midLat, this.boundary.minLon(), midLon), capacity);
        this.southEast = new QuadTree<>(new BoundingBox(this.boundary.minLat(), midLat, midLon, this.boundary.maxLon()), capacity);
    
        this.divided = true;

        this.elements.forEach(this::insert);

        this.elements.clear();
    }

    public List<T> queryRange(BoundingBox range, List<T> found) {

        if (!this.boundary.intersects(range)) {
            return found;
        }

        if (!this.divided) {
            this.elements.forEach(element -> {
                if (range.contains(element)) {
                    found.add(element);
                }
            });
        } else {
            this.northEast.queryRange(range, found);
            this.northWest.queryRange(range, found);
            this.southEast.queryRange(range, found);
            this.southWest.queryRange(range, found);
        }

        return found;
    }
}
