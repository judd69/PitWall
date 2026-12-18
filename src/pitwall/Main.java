package pitwall;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * PitWall CLI — Formula 1 2026 season tracker via the Jolpica Ergast API.
 *
 * <pre>
 *   java -jar build/pitwall.jar                          2026 standings summary
 *   java -jar build/pitwall.jar standings [--drivers|--constructors]
 *   java -jar build/pitwall.jar calendar
 *   java -jar build/pitwall.jar results [--round N]      (default: last round, 23)
 *   java -jar build/pitwall.jar qualifying [--round N]
 *   java -jar build/pitwall.jar next
 *   java -jar build/pitwall.jar driver ANT               (code or driverId)
 *   java -jar build/pitwall.jar chart                     (top-5 points progression)
 *   java -jar build/pitwall.jar --json standings
 *   java -jar build/pitwall.jar --from-file examples standings
 *   java -jar build/pitwall.jar --serve [port]
 *   java -jar build/pitwall.jar --help | --version
 * </pre>
 *
 * Exit codes: 0 ok, 1 data / API error, 2 usage error. PitWall never
 * invents race data: if the API cannot be reached and no {@code --from-file}
 * snapshot directory was given, it prints a clear error and exits 1.
 */
public final class Main {

    public static final String VERSION = "1.0.0";
    public static final int SEASON = 2026;
    public static final int LAST_ROUND = 23;

    /** Top-5 driver codes shown by `chart`, in championship order. */
    static final List<String> TOP5_CODES = List.of("ANT", "VER", "RUS", "NOR", "HAM");

    private static final String HELP = """
            PitWall — Formula 1 2026 season tracker (Jolpica Ergast API).
            Usage: java -jar build/pitwall.jar [options] [command]
              (no command)              2026 driver + constructor standings summary
              standings [--drivers|--constructors]
                                        championship standings (default: drivers)
              calendar                  2026 calendar — all 23 races
              results [--round N]       race results (default: last round, 23)
              qualifying [--round N]    qualifying results (default: last round, 23)
              next                      next race — 2027 calendar not yet published
              driver <code>             season results for a driver (e.g. ANT, VER)
              chart                     top-5 championship points progression, rounds 1-23
              --json                    machine-readable JSON output
              --from-file DIR           replay saved snapshots in DIR instead of the network
              --serve [port]            serve the dashboard on localhost (default 8080)
              --help                    this help
              --version                 print the version
            Data: api.jolpi.ca (Ergast F1 archive). The 2026 season is complete;
            the 2027 calendar has not been published yet, so `next` says so
            instead of inventing a date. Exit codes: 0 ok, 1 data/API error,
            2 usage error.""";

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));
        System.exit(run(args, System.out, System.err));
    }

    /** Runs the CLI; returns the process exit code (testable without System.exit). */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        boolean json = false;
        boolean serve = false;
        int servePort = 8080;
        Path fromFile = null;
        List<String> positional = new ArrayList<>();

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--help", "-h" -> {
                    out.println(HELP);
                    return 0;
                }
                case "--version", "-v" -> {
                    out.println("pitwall " + VERSION);
                    return 0;
                }
                case "--json" -> json = true;
                case "--serve" -> {
                    serve = true;
                    if (i + 1 < args.length && args[i + 1].matches("\\d+")) {
                        servePort = Integer.parseInt(args[++i]);
                    }
                }
                case "--from-file" -> {
                    if (i + 1 >= args.length) {
                        err.println("error: --from-file needs a directory path");
                        return 2;
                    }
                    fromFile = Path.of(args[++i]);
                }
                case "--round", "--drivers", "--constructors" -> positional.add(args[i]);
                default -> {
                    if (args[i].startsWith("--")) {
                        err.println("error: unknown option '" + args[i] + "' — see --help");
                        return 2;
                    }
                    positional.add(args[i]);
                }
            }
        }

        try {
            if (serve) {
                return serve(servePort, out, err);
            }
            DataSource source = fromFile != null ? new SnapshotStore(fromFile) : new F1Client();
            if (positional.isEmpty()) {
                return summary(source, json, out, err);
            }
            switch (positional.get(0)) {
                case "standings" -> {
                    return standings(source, parseStandingsScope(positional), json, out, err);
                }
                case "calendar" -> {
                    return calendar(source, json, out, err);
                }
                case "results" -> {
                    return results(source, parseRound(positional, LAST_ROUND), json, out, err);
                }
                case "qualifying" -> {
                    return qualifying(source, parseRound(positional, LAST_ROUND), out, err);
                }
                case "next" -> {
                    return next(source, json, out, err);
                }
                case "driver" -> {
                    return driver(source, parseDriverArg(positional), json, out, err);
                }
                case "chart" -> {
                    return chart(source, json, out, err);
                }
                default -> {
                    err.println("error: unknown command '" + positional.get(0) + "' — see --help");
                    return 2;
                }
            }
        } catch (F1Client.F1Exception e) {
            err.println("error: " + e.getMessage());
            return 1;
        }
    }

    // ------------------------------------------------------------ arg parsing

    private static String parseStandingsScope(List<String> tokens) {
        for (String t : tokens) {
            if (t.equals("--constructors")) {
                return "constructors";
            }
            if (t.equals("--drivers")) {
                return "drivers";
            }
        }
        return "drivers";
    }

    private static int parseRound(List<String> tokens, int def) {
        for (int i = 0; i < tokens.size(); i++) {
            if (tokens.get(i).equals("--round") && i + 1 < tokens.size()) {
                try {
                    return Integer.parseInt(tokens.get(i + 1));
                } catch (NumberFormatException e) {
                    return -1;
                }
            }
        }
        return def;
    }

    private static String parseDriverArg(List<String> tokens) {
        return tokens.size() > 1 ? tokens.get(1) : null;
    }

    // --------------------------------------------------------------- commands

    private static int summary(DataSource source, boolean json,
                               PrintStream out, PrintStream err) throws F1Client.F1Exception {
        F1Data.StandingsList drivers = source.driverStandings();
        F1Data.ConstructorStandingsList constructors = source.constructorStandings();
        if (json) {
            out.println(Report.driverStandingsJson(drivers, null));
            return 0;
        }
        out.print(Report.driverStandingsText(drivers, null, null));
        out.println();
        out.print(Report.constructorStandingsText(constructors));
        out.println();
        out.println("2026 season complete. Run `pitwall next` for the 2027 calendar status,");
        out.println("`pitwall results` for the final race, or `pitwall chart` for the title fight.");
        return 0;
    }

    /** Previous-round standings for the change column, if obtainable. */
    private static ChangeData previousStandings(DataSource source, int round) {
        try {
            if (source instanceof SnapshotStore store) {
                List<Integer> rounds = store.standingsRounds();
                Integer prev = null;
                for (int r : rounds) {
                    if (r < round) {
                        prev = r;
                    }
                }
                if (prev == null) {
                    return null;
                }
                return new ChangeData(prev, store.driverStandings(prev).drivers());
            }
            if (round > 1) {
                return new ChangeData(round - 1, source.driverStandings(round - 1).drivers());
            }
        } catch (F1Client.F1Exception e) {
            // No earlier standings available — show the table without changes.
            return null;
        }
        return null;
    }

    private record ChangeData(int round, List<F1Data.DriverStanding> drivers) {
    }

    private static int standings(DataSource source, String scope, boolean json,
                                 PrintStream out, PrintStream err) throws F1Client.F1Exception {
        if (scope.equals("constructors")) {
            F1Data.ConstructorStandingsList c = source.constructorStandings();
            if (json) {
                out.println(Report.constructorStandingsJson(c));
            } else {
                out.print(Report.constructorStandingsText(c));
            }
            return 0;
        }
        F1Data.StandingsList drivers = source.driverStandings();
        ChangeData prev = previousStandings(source, drivers.round());
        Map<String, String> changes = prev == null ? null
                : F1Data.positionChanges(drivers.drivers(), prev.drivers());
        if (json) {
            out.println(Report.driverStandingsJson(drivers, changes));
        } else {
            out.print(Report.driverStandingsText(drivers, changes,
                    prev == null ? null : prev.round()));
        }
        return 0;
    }

    private static int calendar(DataSource source, boolean json,
                                PrintStream out, PrintStream err) throws F1Client.F1Exception {
        List<F1Data.Race> races = source.calendar();
        if (json) {
            out.println(Report.calendarJson(races));
        } else {
            out.print(Report.calendarText(races));
        }
        return 0;
    }

    private static int results(DataSource source, int round, boolean json,
                               PrintStream out, PrintStream err) throws F1Client.F1Exception {
        if (round < 1 || round > LAST_ROUND) {
            err.println("error: --round must be between 1 and " + LAST_ROUND);
            return 2;
        }
        List<F1Data.Race> races = source.calendar();
        F1Data.Race race = races.stream().filter(r -> r.round() == round).findFirst().orElse(null);
        String name = race == null ? "Round " + round : race.raceName();
        String date = race == null ? "" : race.date();
        List<F1Data.RaceResult> res = source.results(round);
        if (json) {
            out.println(Report.resultsJson(round, res));
        } else {
            out.print(Report.resultsText(round, name, date, res));
        }
        return 0;
    }

    private static int qualifying(DataSource source, int round,
                                  PrintStream out, PrintStream err) throws F1Client.F1Exception {
        if (round < 1 || round > LAST_ROUND) {
            err.println("error: --round must be between 1 and " + LAST_ROUND);
            return 2;
        }
        List<F1Data.Race> races = source.calendar();
        F1Data.Race race = races.stream().filter(r -> r.round() == round).findFirst().orElse(null);
        String name = race == null ? "Round " + round : race.raceName();
        String date = race == null ? "" : race.date();
        out.print(Report.qualifyingText(round, name, date, source.qualifying(round)));
        return 0;
    }

    private static int next(DataSource source, boolean json,
                            PrintStream out, PrintStream err) throws F1Client.F1Exception {
        F1Data.NextRace n = source.next();
        if (json) {
            out.println(Report.nextJson(n));
        } else {
            out.print(Report.nextText(n));
        }
        return 0;
    }

    private static int driver(DataSource source, String arg, boolean json,
                              PrintStream out, PrintStream err) throws F1Client.F1Exception {
        if (arg == null) {
            err.println("error: `driver` needs a code or driverId, e.g. `pitwall driver ANT`");
            return 2;
        }
        F1Data.StandingsList standings = source.driverStandings();
        F1Data.DriverStanding standing = null;
        for (F1Data.DriverStanding s : standings.drivers()) {
            if (s.code() != null && s.code().equalsIgnoreCase(arg)
                    || s.driverId().equalsIgnoreCase(arg)) {
                standing = s;
                break;
            }
        }
        if (standing == null) {
            err.println("error: unknown driver '" + arg + "' — no such code or driverId in the 2026 standings");
            return 2;
        }
        List<F1Data.DriverSeasonResult> races = source.driverResults(standing.driverId());
        List<F1Data.DriverSeasonResult> sprints = List.of();
        try {
            sprints = source.driverSprintResults(standing.driverId());
        } catch (F1Client.F1Exception e) {
            // A driver with no sprint results (or no sprint snapshot) simply has none.
            sprints = List.of();
        }
        if (json) {
            out.println(Report.driverSeasonJson(standing, races, sprints));
        } else {
            out.print(Report.driverSeasonText(standing, races, sprints));
        }
        return 0;
    }

    private static int chart(DataSource source, boolean json,
                             PrintStream out, PrintStream err) throws F1Client.F1Exception {
        F1Data.StandingsList standings = source.driverStandings();
        Map<String, List<F1Data.DriverSeasonResult>> raceByCode = new LinkedHashMap<>();
        Map<String, List<F1Data.DriverSeasonResult>> sprintByCode = new LinkedHashMap<>();
        for (F1Data.DriverStanding s : standings.drivers()) {
            if (!TOP5_CODES.contains(s.code())) {
                continue;
            }
            raceByCode.put(s.code() + " " + (int) s.points(), source.driverResults(s.driverId()));
            try {
                sprintByCode.put(s.code() + " " + (int) s.points(),
                        source.driverSprintResults(s.driverId()));
            } catch (F1Client.F1Exception e) {
                sprintByCode.put(s.code() + " " + (int) s.points(), List.of());
            }
        }
        Map<String, double[]> series = PointsProgression.forDrivers(raceByCode, sprintByCode, LAST_ROUND);
        if (json) {
            out.println(Report.chartJson(series, LAST_ROUND));
        } else {
            out.print(Report.chartText(series, LAST_ROUND));
        }
        return 0;
    }

    private static int serve(int port, PrintStream out, PrintStream err) {
        try {
            HttpServer server = Serve.start(port);
            out.println("PitWall dashboard at http://localhost:" + port + "/ (Ctrl+C to stop)");
            Object lock = new Object();
            synchronized (lock) {
                lock.wait();
            }
            server.stop(0);
            return 0;
        } catch (IOException e) {
            err.println("error: could not start the server on port " + port + ": " + e.getMessage());
            return 1;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return 0;
        }
    }
}
