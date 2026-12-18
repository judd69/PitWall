package pitwall;

import java.io.IOException;
import java.net.Authenticator;
import java.net.InetSocketAddress;
import java.net.PasswordAuthentication;
import java.net.ProxySelector;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

/**
 * Live client for the Jolpica Ergast F1 API (https://api.jolpi.ca/ergast/f1)
 * — free, keyless, CORS-enabled. Every endpoint used here was verified
 * live (HTTP 200) on 2026-12-09.
 *
 * <p>PitWall never invents race data: on a network or HTTP failure the
 * caller gets an {@link F1Exception} and the CLI exits 1 with a clear
 * message. Replay saved snapshots with {@code --from-file} instead.
 *
 * <p>Proxy: on a normal machine this connects directly. In a sandboxed
 * environment that requires an egress proxy, set the standard
 * {@code https_proxy} environment variable and the client routes through
 * it with proxy authentication (same pattern as ChessPulse's LichessClient).
 */
public final class F1Client implements DataSource {

    public static final String BASE = "https://api.jolpi.ca/ergast/f1";
    public static final String USER_AGENT = "PitWall/1.0 (Java)";

    private final HttpClient http;

    public F1Client() {
        this.http = buildClient();
    }

    /** For tests: inject a custom client. */
    F1Client(HttpClient http) {
        this.http = http;
    }

    /** Thrown when F1 data cannot be obtained (network down, bad response, bad snapshot). */
    public static final class F1Exception extends Exception {
        private final int status;

        public F1Exception(int status, String message) {
            super(message);
            this.status = status;
        }

        public F1Exception(String message, Throwable cause) {
            super(message, cause);
            this.status = 0;
        }

        public F1Exception(int status, String message, Throwable cause) {
            super(message, cause);
            this.status = status;
        }

        public int status() {
            return status;
        }
    }

    static HttpClient buildClient() {
        HttpClient.Builder builder = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(15));
        String proxyEnv = System.getenv("https_proxy");
        if (proxyEnv == null || proxyEnv.isBlank()) {
            proxyEnv = System.getenv("HTTPS_PROXY");
        }
        if (proxyEnv == null || proxyEnv.isBlank()) {
            proxyEnv = System.getenv("http_proxy");
        }
        if (proxyEnv != null && !proxyEnv.isBlank()) {
            try {
                URI proxyUri = URI.create(proxyEnv);
                String host = proxyUri.getHost();
                int port = proxyUri.getPort();
                if (host != null && port > 0) {
                    builder.proxy(ProxySelector.of(new InetSocketAddress(host, port)));
                    String userInfo = proxyUri.getUserInfo();
                    if (userInfo != null && userInfo.contains(":")) {
                        String user = userInfo.substring(0, userInfo.indexOf(':'));
                        String pass = userInfo.substring(userInfo.indexOf(':') + 1);
                        Authenticator.setDefault(new Authenticator() {
                            @Override
                            protected PasswordAuthentication getPasswordAuthentication() {
                                if (getRequestorType() == RequestorType.PROXY) {
                                    return new PasswordAuthentication(user, pass.toCharArray());
                                }
                                return null;
                            }
                        });
                    }
                }
            } catch (IllegalArgumentException e) {
                System.err.println("PitWall: ignoring invalid proxy env: " + e.getMessage());
            }
        }
        return builder.build();
    }

    // ------------------------------------------------------------ endpoints

    @Override
    public F1Data.StandingsList driverStandings() throws F1Exception {
        return F1Data.parseDriverStandings(get(BASE + "/2026/driverstandings.json"));
    }

    @Override
    public F1Data.StandingsList driverStandings(int round) throws F1Exception {
        return F1Data.parseDriverStandings(get(BASE + "/2026/" + round + "/driverstandings.json"));
    }

    @Override
    public F1Data.ConstructorStandingsList constructorStandings() throws F1Exception {
        return F1Data.parseConstructorStandings(get(BASE + "/2026/constructorstandings.json"));
    }

    @Override
    public List<F1Data.Race> calendar() throws F1Exception {
        return F1Data.parseCalendar(get(BASE + "/2026.json?limit=30"));
    }

    @Override
    public List<F1Data.RaceResult> results(int round) throws F1Exception {
        return F1Data.parseResults(get(BASE + "/2026/" + round + "/results.json"));
    }

    @Override
    public List<F1Data.QualiResult> qualifying(int round) throws F1Exception {
        return F1Data.parseQualifying(get(BASE + "/2026/" + round + "/qualifying.json"));
    }

    @Override
    public List<F1Data.DriverSeasonResult> driverResults(String driverId) throws F1Exception {
        return F1Data.parseDriverResults(
                get(BASE + "/2026/drivers/" + enc(driverId) + "/results.json?limit=30"));
    }

    @Override
    public List<F1Data.DriverSeasonResult> driverSprintResults(String driverId) throws F1Exception {
        return F1Data.parseDriverSprintResults(
                get(BASE + "/2026/drivers/" + enc(driverId) + "/sprint.json?limit=30"));
    }

    @Override
    public F1Data.NextRace next() throws F1Exception {
        return F1Data.parseNext(get(BASE + "/current/next.json"));
    }

    // -------------------------------------------------------------- transport

    private String get(String url) throws F1Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build();
        HttpResponse<String> response;
        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new F1Exception(0,
                    "Could not reach api.jolpi.ca (" + e.getMessage() + "). "
                            + "Check your connection, or replay saved snapshots with --from-file. "
                            + "PitWall never shows invented race data.", e);
        }
        if (response.statusCode() == 404) {
            throw new F1Exception(404, "Not found at api.jolpi.ca: " + url);
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new F1Exception(response.statusCode(),
                    "api.jolpi.ca returned HTTP " + response.statusCode() + " for " + url
                            + ". Try again later, or replay saved snapshots with --from-file.");
        }
        return response.body();
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
