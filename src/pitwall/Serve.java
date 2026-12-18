package pitwall;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Serves the PitWall dashboard ({@code docs/index.html}) on localhost.
 * The page itself fetches live F1 data straight from api.jolpi.ca,
 * exactly as the GitHub Pages deployment does — this server only serves
 * the static files. If no docs/ page is found next to the working
 * directory, a minimal inline page is served instead.
 */
public final class Serve {

    private Serve() {
    }

    private static final String FALLBACK_PAGE = """
            <!doctype html><meta charset="utf-8"><title>PitWall</title>
            <body style="font-family:system-ui;background:#0A0A0B;color:#F5F5F4;padding:2rem">
            <h1>PitWall</h1>
            <p>docs/index.html was not found next to this server. Run from the
            repository root, or open the live dashboard at
            <a href="https://judd69.github.io/pitwall/" style="color:#E10600">
            judd69.github.io/pitwall/</a>.</p></body>
            """;

    public static HttpServer start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) {
                path = "/index.html";
            }
            Path file = Path.of("docs", path.substring(1)).normalize();
            byte[] body;
            int status = 200;
            String contentType = "text/html; charset=utf-8";
            if (!file.startsWith(Path.of("docs")) || !Files.isRegularFile(file)) {
                body = ("<!doctype html><meta charset=\"utf-8\"><title>404 — PitWall</title>"
                        + "<body style=\"font-family:system-ui;background:#0A0A0B;color:#F5F5F4;padding:2rem\">"
                        + "<h1>404</h1><p>No such page on this PitWall server.</p></body>")
                        .getBytes(StandardCharsets.UTF_8);
                status = 404;
            } else {
                body = Files.readAllBytes(file);
                if (path.endsWith(".css")) {
                    contentType = "text/css; charset=utf-8";
                } else if (path.endsWith(".js")) {
                    contentType = "text/javascript; charset=utf-8";
                }
            }
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(status, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.setExecutor(null);
        server.start();
        return server;
    }

    /** Serves the fallback page only (used when docs/ is absent). */
    public static byte[] fallbackPage() {
        return FALLBACK_PAGE.getBytes(StandardCharsets.UTF_8);
    }
}
