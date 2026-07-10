package com.workout;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;

public class Server {
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        
        server.createContext("/api", new WorkoutHandler());
        server.createContext("/", new StaticFileHandler());
        
        server.setExecutor(null);
        server.start();
        
        System.out.println("🏋️ Workout Tracker Server started!");
        System.out.println("🌐 http://localhost:8080");
        System.out.println("📁 Data stored in data/workouts.json");
        System.out.println("Press Ctrl+C to stop");
    }
}
