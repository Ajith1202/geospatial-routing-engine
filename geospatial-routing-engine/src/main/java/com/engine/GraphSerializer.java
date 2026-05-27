package com.engine;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import com.engine.routing.Graph;
import com.engine.routing.Vertex;
import com.engine.routing.Edge;

public class GraphSerializer {

    // ASCII Value for GR01 (Geospatial Routing Version 1)
    private static final long MAGIC_NUMBER = 0x47523031;

    public static void save(Graph graph, String filePath) {

        try (DataOutputStream dos = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(filePath)))) {

            // 1. MAGIC_NUMBER
            dos.writeLong(MAGIC_NUMBER);

            // 2. Vertex Count
            int vertexCount = graph.getVertexCount();
            dos.writeInt(vertexCount);

            // 3. Vertex data -> Id(long), Latitude(double), Longitude(double)
            for (Entry<Long, Vertex> entry : graph.getVertices().entrySet()) {
                dos.writeLong(entry.getKey());
                dos.writeDouble(entry.getValue().getLatitude());
                dos.writeDouble(entry.getValue().getLongitude());
            }

            // 4. Edge Count
            int edgeCount = graph.getEdgeCount();
            dos.writeInt(edgeCount);

            // 4. Edge data -> For each entry in the adjacency list, 
            // vertexId(long), NumberOfOutgoingEdges(int), for each edge -> 
            // long fromVertexId(will skip writing this since vertexId, which is the key of each entry is the same as this fromVertexId), long toVertexId, double weightInKilometers, double speedLimitKmph
            for (Entry<Long, List<Edge>> entry : graph.getAdjacencyList().entrySet()) {
                dos.writeLong(entry.getKey());
                dos.writeInt(entry.getValue().size());

                for (Edge edge : entry.getValue()) {
                    // dos.writeLong(edge.fromVertexId());
                    dos.writeLong(edge.toVertexId());
                    dos.writeDouble(edge.weightInKilometers());
                    dos.writeDouble(edge.speedLimitKmph());
                }
            }

        } catch (IOException ex) {
            System.err.println("An error occurred while writing to the file: " + ex.getMessage());
        }

    }

    public static Graph load(String filePath) {

        try (DataInputStream dis = new DataInputStream(new BufferedInputStream(new FileInputStream(filePath)))) {
            
            long magicNumber = dis.readLong();

            if (magicNumber != MAGIC_NUMBER) {
                System.err.println("Invalid serialized file: Invalid MAGIC NUMBER");
                return null;
            }

            int vertexCount = dis.readInt();
            Map<Long, Vertex> vertices = new HashMap<>(vertexCount);

            for (int i = 0; i < vertexCount; i++) {
                long vertexId = dis.readLong();
                double latitude = dis.readDouble();
                double longitude = dis.readDouble();
                vertices.put(vertexId, new Vertex(vertexId, latitude, longitude));
            }
            
            Graph graph = new Graph(vertices);

            int edgeCount = dis.readInt();
            for (int i = 0; i < edgeCount; i++) {
                long fromVertexId = dis.readLong();
                int size = dis.readInt();

                for (int j = 0; j < size; j++) {
                    long toVertexId = dis.readLong();
                    double weightInKilometers = dis.readDouble();
                    double speedLimitKmph = dis.readDouble();

                    graph.addEdge(new Edge(fromVertexId, toVertexId, weightInKilometers, speedLimitKmph));
                }
            }

            return graph;

        } catch (IOException ex) {
            System.err.println("An error occurred while reading the file: " + ex.getMessage());    
        }

        return null;
    }

}
