package org.example;

import org.glassfish.tyrus.server.Server;

public class SportsServer {
    public static void main(String[] args) throws Exception {
        String apiKey = "b1c4efe99d622829488dd95ce07c8d66"; // get it from football-data.org
        FootballDataClient client = new FootballDataClient(apiKey);

        Server server = new Server("localhost", 8083, "/ws", null, SportsEndpoint.class);

        try {
            server.start();
            System.out.println("✅ WebSocket running at ws://localhost:8082/ws/sports");

            new LiveScoreThread(client).start();
            UpcomingMatchesServer.start(client);
            Thread.currentThread().join();
        } finally {
            server.stop();
        }
    }
}
