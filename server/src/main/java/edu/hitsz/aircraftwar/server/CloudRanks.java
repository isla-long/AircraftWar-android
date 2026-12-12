package edu.hitsz.aircraftwar.server;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class CloudRanks implements AutoCloseable {
    private static final int MAX_BODY_BYTES = 4096;
    private static final String ROUTE = "/api/ranks";
    private static final Gson JSON = new Gson();

    private final String databaseUrl;
    private final HttpServer http;
    private final ExecutorService workers = Executors.newFixedThreadPool(4);

    CloudRanks(int port, Path database) throws IOException, SQLException {
        Path absoluteDatabase = database.toAbsolutePath();
        Files.createDirectories(absoluteDatabase.getParent());
        databaseUrl = "jdbc:sqlite:" + absoluteDatabase;
        initialize();
        http = HttpServer.create(new InetSocketAddress(port), 0);
        http.createContext(ROUTE, this::handle);
        http.setExecutor(workers);
        http.start();
    }

    int port() {
        return http.getAddress().getPort();
    }

    private Connection connect() throws SQLException {
        var connection = DriverManager.getConnection(databaseUrl);
        try (var statement = connection.createStatement()) {
            statement.execute("PRAGMA busy_timeout = 5000");
            return connection;
        } catch (SQLException error) {
            connection.close();
            throw error;
        }
    }

    private void initialize() throws SQLException {
        try (var connection = connect(); var statement = connection.createStatement()) {
            statement.execute("PRAGMA journal_mode = WAL");
            statement.execute("""
                CREATE TABLE IF NOT EXISTS ranks (
                    id INTEGER PRIMARY KEY,
                    submission_id TEXT NOT NULL UNIQUE,
                    name TEXT NOT NULL,
                    score INTEGER NOT NULL,
                    difficulty INTEGER NOT NULL,
                    time TEXT NOT NULL
                )
                """);
            statement.execute("CREATE INDEX IF NOT EXISTS ranks_top ON ranks(score DESC, id ASC)");
        }
    }

    private void handle(HttpExchange request) throws IOException {
        try (request) {
            if (!ROUTE.equals(request.getRequestURI().getPath())) {
                reply(request, 404, error("Not found"));
                return;
            }
            try {
                switch (request.getRequestMethod()) {
                    case "GET" -> reply(request, 200, topRanks());
                    case "POST" -> upload(request);
                    default -> {
                        request.getResponseHeaders().set("Allow", "GET, POST");
                        reply(request, 405, error("Method not allowed"));
                    }
                }
            } catch (RuntimeException invalidInput) {
                reply(request, 400, error("Invalid score submission"));
            } catch (SQLException databaseError) {
                System.err.println("Cloud rank database: " + databaseError.getMessage());
                reply(request, 500, error("Database unavailable"));
            }
        }
    }

    private void upload(HttpExchange request) throws IOException, SQLException {
        byte[] body = request.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            reply(request, 413, error("Submission too large"));
            return;
        }
        JsonObject data = Wire.parse(new String(body, StandardCharsets.UTF_8));
        String submissionId = UUID.fromString(Wire.text(data, "id")).toString();
        String name = Wire.name(data);
        int score = Wire.integer(data, "score", 0, Integer.MAX_VALUE);
        int difficulty = Wire.integer(data, "difficulty", 1, 6);

        try (var connection = connect(); var insert = connection.prepareStatement("""
            INSERT INTO ranks(submission_id, name, score, difficulty, time) VALUES (?, ?, ?, ?, ?)
            ON CONFLICT(submission_id) DO NOTHING
            """)) {
            insert.setString(1, submissionId);
            insert.setString(2, name);
            insert.setInt(3, score);
            insert.setInt(4, difficulty);
            insert.setString(5, Instant.now().toString());
            int inserted = insert.executeUpdate();
            reply(request, inserted == 1 ? 201 : 200, Wire.message("SAVED"));
        }
    }

    private List<Rank> topRanks() throws SQLException {
        var result = new ArrayList<Rank>();
        try (var connection = connect(); var query = connection.prepareStatement("""
            SELECT id, name, score, difficulty, time FROM ranks ORDER BY score DESC, id ASC LIMIT 20
            """); var rows = query.executeQuery()) {
            while (rows.next()) {
                result.add(new Rank(rows.getLong("id"), rows.getString("name"),
                        rows.getInt("score"), rows.getInt("difficulty"), rows.getString("time")));
            }
        }
        return result;
    }

    private static JsonObject error(String reason) {
        var data = new JsonObject();
        data.addProperty("error", reason);
        return data;
    }

    private static void reply(HttpExchange request, int status, Object data) throws IOException {
        byte[] body = JSON.toJson(data).getBytes(StandardCharsets.UTF_8);
        request.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        request.sendResponseHeaders(status, body.length);
        request.getResponseBody().write(body);
    }

    private record Rank(long id, String name, int score, int difficulty, String time) {}

    @Override
    public void close() {
        http.stop(0);
        workers.shutdownNow();
    }
}
