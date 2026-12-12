package edu.hitsz.aircraftwar.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ServerIntegrationTest {
    @Rule public final TemporaryFolder files = new TemporaryFolder();

    @Test
    public void bothPlayersReceiveScoresUntilTheSecondPlayerDies() throws Exception {
        try (var server = new BattleServer(0)) {
            acceptClients(server);
            try (var first = new Player(server.port(), "飞行员 A")) {
                first.receive("WAIT");
                try (var second = new Player(server.port(), "飞行员 B")) {
                    assertEquals("飞行员 B", first.receive("START").get("opponentName").getAsString());
                    assertEquals("飞行员 A", second.receive("START").get("opponentName").getAsString());

                    first.sendProgress("SCORE", 30);
                    assertEquals(30, first.receive("UPDATE").get("yourScore").getAsInt());
                    assertEquals(30, second.receive("UPDATE").get("opponentScore").getAsInt());

                    first.sendProgress("DEAD", 30);
                    first.receive("UPDATE");
                    assertTrue(second.receive("UPDATE").get("opponentDead").getAsBoolean());

                    second.sendProgress("SCORE", 50);
                    assertEquals(50, first.receive("UPDATE").get("opponentScore").getAsInt());
                    second.receive("UPDATE");

                    second.sendProgress("DEAD", 70);
                    var firstResult = first.receive("FINISH");
                    var secondResult = second.receive("FINISH");
                    assertEquals("LOSE", firstResult.get("outcome").getAsString());
                    assertEquals("WIN", secondResult.get("outcome").getAsString());
                    assertEquals(70, firstResult.get("opponentScore").getAsInt());
                    assertEquals(30, secondResult.get("opponentScore").getAsInt());
                }
            }
        }
    }

    @Test
    public void disconnectNotifiesOpponentAndNewPlayersCanMatch() throws Exception {
        try (var server = new BattleServer(0)) {
            acceptClients(server);
            try (var first = new Player(server.port(), "A")) {
                first.receive("WAIT");
                try (var second = new Player(server.port(), "B")) {
                    first.receive("START");
                    second.receive("START");
                }
                first.receive("CANCELLED");
            }

            try (var first = new Player(server.port(), "C")) {
                first.receive("WAIT");
                try (var second = new Player(server.port(), "D")) {
                    first.receive("START");
                    second.receive("START");
                    first.sendProgress("DEAD", 0);
                    second.receive("UPDATE");
                    first.receive("UPDATE");
                    second.sendProgress("DEAD", 0);
                    assertEquals("DRAW", first.receive("FINISH").get("outcome").getAsString());
                    assertEquals("DRAW", second.receive("FINISH").get("outcome").getAsString());
                }
            }
        }
    }

    @Test
    public void cloudRankingIsSortedDeduplicatedAndPersistent() throws Exception {
        var database = files.getRoot().toPath().resolve("rank.db");
        try (var ranks = new CloudRanks(0, database)) {
            var uri = URI.create("http://127.0.0.1:" + ranks.port() + "/api/ranks");
            String submission = submission("飞行员 A", 200);
            assertEquals(201, post(uri, submission));
            assertEquals(200, post(uri, submission));
            assertEquals(201, post(uri, submission("飞行员 B", 350)));
            assertEquals(400, post(uri, submission("无效", -3)));
            assertEquals(2, get(uri).size());
        }

        try (var ranks = new CloudRanks(0, database)) {
            var uri = URI.create("http://127.0.0.1:" + ranks.port() + "/api/ranks");
            var entries = get(uri);
            assertEquals(2, entries.size());
            assertEquals("飞行员 B", entries.get(0).getAsJsonObject().get("name").getAsString());
            assertEquals(200, entries.get(1).getAsJsonObject().get("score").getAsInt());
        }
    }

    private static void acceptClients(BattleServer server) {
        Thread thread = new Thread(() -> {
            try {
                server.serve();
            } catch (IOException ignored) {
                // Closing the listening socket ends the test server.
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    private static String submission(String name, int score) {
        var json = new JsonObject();
        json.addProperty("id", UUID.randomUUID().toString());
        json.addProperty("name", name);
        json.addProperty("score", score);
        json.addProperty("difficulty", 2);
        return json.toString();
    }

    private static int post(URI uri, String body) throws Exception {
        var request = HttpRequest.newBuilder(uri)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    private static JsonArray get(URI uri) throws Exception {
        var response = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(uri).GET().build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        return JsonParser.parseString(response.body()).getAsJsonArray();
    }

    private static final class Player implements AutoCloseable {
        private final Socket socket;
        private final BufferedReader reader;
        private final BufferedWriter writer;

        Player(int port, String name) throws IOException {
            socket = new Socket("127.0.0.1", port);
            socket.setSoTimeout(4_000);
            reader = new BufferedReader(new java.io.InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            writer = new BufferedWriter(new java.io.OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            var hello = Wire.message("JOIN");
            hello.addProperty("name", name);
            send(hello);
        }

        void sendProgress(String type, int score) throws IOException {
            var frame = Wire.message(type);
            frame.addProperty("score", score);
            send(frame);
        }

        private void send(JsonObject frame) throws IOException {
            writer.write(frame.toString());
            writer.newLine();
            writer.flush();
        }

        JsonObject receive(String type) throws IOException {
            var frame = Wire.parse(reader.readLine());
            assertEquals(type, frame.get("type").getAsString());
            return frame;
        }

        @Override public void close() throws IOException {
            socket.close();
        }
    }
}
