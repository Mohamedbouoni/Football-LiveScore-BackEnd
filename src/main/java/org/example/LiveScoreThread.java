package org.example;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.example.FootballDataClient;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class LiveScoreThread extends Thread {
    private final FootballDataClient apiClient;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<Integer, String> lastScores = new HashMap<>();
    private final File jsonFile = new File("matches.json"); // JSON file

    public LiveScoreThread(FootballDataClient apiClient) {
        this.apiClient = apiClient;
    }

    @Override
    public void run() {
        while (true) {
            try {
                String json = apiClient.fetchLiveMatches();
                JsonNode root = mapper.readTree(json);
                JsonNode response = root.get("response");

                if (response != null && response.isArray()) {
                    // array to store matches for JSON file
                    JsonNode matchesArray = mapper.createArrayNode();

                    for (JsonNode matchNode : response) {
                        int fixtureId = matchNode.get("fixture").get("id").asInt();
                        JsonNode teams = matchNode.get("teams");
                        JsonNode goals = matchNode.get("goals");

                        String home = teams.get("home").get("name").asText();
                        String away = teams.get("away").get("name").asText();
                        int homeScore = goals.get("home").asInt();
                        int awayScore = goals.get("away").asInt();
                        String newScore = homeScore + "-" + awayScore;
                        String oldScore = lastScores.get(fixtureId);

                        // Only broadcast if score changed
                        if (oldScore == null || !oldScore.equals(newScore)) {
                            ObjectNode matchJson = mapper.createObjectNode();
                            matchJson.put("homeTeam", home);
                            matchJson.put("awayTeam", away);
                            matchJson.put("score", homeScore + " - " + awayScore);
                            matchJson.put("status", "LIVE");
                            matchJson.put("league", matchNode.get("league").get("name").asText());
                            matchJson.put("country", matchNode.get("league").get("country").asText());
                            matchJson.put("minute", matchNode.get("fixture").get("status").get("elapsed").asInt());

                            // Add to array for JSON file
                            ((com.fasterxml.jackson.databind.node.ArrayNode) matchesArray).add(matchJson);

                            // Broadcast to WebSocket clients
                            SportsEndpoint.broadcast(mapper.writeValueAsString(matchJson));

                            // Save last score
                            lastScores.put(fixtureId, newScore);
                        }
                    }

                    // Write all matches to file
                    try {
                        mapper.writerWithDefaultPrettyPrinter().writeValue(jsonFile, matchesArray);
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }

                Thread.sleep(15000); // 15 seconds
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
