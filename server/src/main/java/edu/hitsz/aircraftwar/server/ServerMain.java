package edu.hitsz.aircraftwar.server;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ServerMain {
    private ServerMain() {}

    public static void main(String[] args) throws Exception {
        if (args.length > 3) throw new IllegalArgumentException("Usage: aircraftwar-server [battlePort] [httpPort] [database]");
        int battlePort = args.length > 0 ? Integer.parseInt(args[0]) : 8888;
        int httpPort = args.length > 1 ? Integer.parseInt(args[1]) : 8080;
        Path database = Path.of(args.length > 2 ? args[2] : "data/rank.db");

        try (var battle = new BattleServer(battlePort); var ranks = new CloudRanks(httpPort, database)) {
            var stopping = new AtomicBoolean();
            Thread shutdown = new Thread(() -> {
                stopping.set(true);
                try {
                    battle.close();
                } catch (IOException ignored) {
                    // The server will close the remaining resources as serve() returns.
                }
            });
            Runtime.getRuntime().addShutdownHook(shutdown);
            try {
                System.out.printf("Battle TCP %d | Cloud ranks HTTP %d%n", battle.port(), ranks.port());
                battle.serve();
            } catch (java.net.SocketException closed) {
                if (!stopping.get()) throw closed;
            } finally {
                if (!stopping.get()) Runtime.getRuntime().removeShutdownHook(shutdown);
            }
        }
    }
}
