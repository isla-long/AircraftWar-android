package edu.hitsz.aircraftwar.server;

import com.google.gson.JsonObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

final class BattleServer implements AutoCloseable {
    private static final int MAX_FRAME_CHARS = 2048;
    private static final String END_OF_QUEUE = "";

    private final ServerSocket server;
    private final ExecutorService workers = Executors.newCachedThreadPool();
    private final Set<Peer> clients = ConcurrentHashMap.newKeySet();
    private Peer waiting;

    BattleServer(int port) throws IOException {
        server = new ServerSocket(port);
    }

    int port() {
        return server.getLocalPort();
    }

    void serve() throws IOException {
        while (!server.isClosed()) {
            Socket socket = server.accept();
            Peer peer = new Peer(socket);
            clients.add(peer);
            workers.execute(peer::receive);
        }
    }

    private synchronized void join(Peer peer) {
        if (waiting == null || waiting.closed.get()) {
            waiting = peer;
            peer.send(Wire.message("WAIT"));
            return;
        }

        var match = new Match(waiting, peer);
        waiting.match = match;
        peer.match = match;
        waiting = null;
        match.start();
    }

    private void leave(Peer peer) {
        clients.remove(peer);
        synchronized (this) {
            if (waiting == peer) waiting = null;
        }
        Match match = peer.match;
        if (match != null) match.disconnect(peer);
    }

    private static String readFrame(BufferedReader reader) throws IOException {
        var frame = new StringBuilder();
        int next;
        while ((next = reader.read()) != -1 && next != '\n') {
            if (frame.length() == MAX_FRAME_CHARS) throw new IOException("Frame too long");
            frame.append((char) next);
        }
        return next == -1 ? null : frame.toString();
    }

    @Override
    public void close() throws IOException {
        server.close();
        clients.forEach(Peer::close);
        workers.shutdownNow();
    }

    private final class Peer {
        private final Socket socket;
        private final AtomicBoolean closed = new AtomicBoolean();
        private final ArrayBlockingQueue<String> outgoing = new ArrayBlockingQueue<>(128);
        private volatile Match match;
        private String name;
        private int score;
        private boolean dead;

        Peer(Socket socket) {
            this.socket = socket;
        }

        void receive() {
            try (var reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                socket.setKeepAlive(true);
                socket.setTcpNoDelay(true);
                socket.setSoTimeout(8_000);
                String hello = readFrame(reader);
                if (hello == null) return;
                JsonObject join = Wire.parse(hello);
                if (!"JOIN".equals(Wire.text(join, "type"))) return;
                name = Wire.name(join);
                socket.setSoTimeout(0);
                workers.execute(this::write);
                BattleServer.this.join(this);

                String line;
                while ((line = readFrame(reader)) != null) {
                    JsonObject data = Wire.parse(line);
                    String type = Wire.text(data, "type");
                    if (!"SCORE".equals(type) && !"DEAD".equals(type)) continue;
                    int newScore = Wire.integer(data, "score", 0, Integer.MAX_VALUE);
                    Match current = match;
                    if (current != null) current.update(this, newScore, "DEAD".equals(type));
                }
            } catch (IOException | RuntimeException ignored) {
                // A dropped or malformed connection is handled by the same disconnect path.
            } finally {
                close();
                leave(this);
            }
        }

        void send(JsonObject data) {
            if (!closed.get() && !outgoing.offer(data.toString())) close();
        }

        private void write() {
            try (var writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))) {
                while (!closed.get()) {
                    String frame = outgoing.take();
                    if (frame.equals(END_OF_QUEUE)) return;
                    writer.write(frame);
                    writer.newLine();
                    writer.flush();
                }
            } catch (IOException ignored) {
                // Closing the socket also wakes the reader.
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            } finally {
                close();
            }
        }

        void close() {
            if (!closed.compareAndSet(false, true)) return;
            outgoing.clear();
            outgoing.offer(END_OF_QUEUE);
            try {
                socket.close();
            } catch (IOException ignored) {
                // Already closing the connection.
            }
        }
    }

    private static final class Match {
        private final Peer first;
        private final Peer second;
        private boolean started;
        private boolean finished;

        Match(Peer first, Peer second) {
            this.first = first;
            this.second = second;
        }

        synchronized void start() {
            started = true;
            broadcast("START");
        }

        synchronized void update(Peer peer, int score, boolean dead) {
            if (!started || finished || peer.dead || (!dead && score <= peer.score)) return;
            peer.score = Math.max(peer.score, score);
            peer.dead = dead;
            finished = first.dead && second.dead;
            broadcast(finished ? "FINISH" : "UPDATE");
        }

        synchronized void disconnect(Peer peer) {
            if (finished) return;
            finished = true;
            (peer == first ? second : first).send(Wire.message("CANCELLED"));
        }

        private void broadcast(String type) {
            sendView(first, second, type);
            sendView(second, first, type);
        }

        private void sendView(Peer player, Peer opponent, String type) {
            JsonObject view = Wire.message(type);
            view.addProperty("difficulty", Wire.BATTLE_DIFFICULTY);
            view.addProperty("yourScore", player.score);
            view.addProperty("opponentName", opponent.name);
            view.addProperty("opponentScore", opponent.score);
            view.addProperty("opponentDead", opponent.dead);
            if ("FINISH".equals(type)) {
                String result = player.score == opponent.score ? "DRAW"
                        : player.score > opponent.score ? "WIN" : "LOSE";
                view.addProperty("outcome", result);
            }
            player.send(view);
        }
    }
}
