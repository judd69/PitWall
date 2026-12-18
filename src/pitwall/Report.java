package pitwall;

import java.util.List;
import java.util.Map;

/**
 * Human-readable formatting for the CLI: standings tables, calendar,
 * race results, qualifying, driver season views and the points chart.
 * All figures come from the data passed in — Report never invents any.
 */
public final class Report {

    private Report() {
    }

    private static String fmtPoints(double points) {
        return points == Math.floor(points) ? String.valueOf((int) points) : String.valueOf(points);
    }

    // ------------------------------------------------------------ standings

    public static String driverStandingsText(F1Data.StandingsList standings,
                                             Map<String, String> changes, Integer changeRound) {
        StringBuilder out = new StringBuilder();
        out.append("Formula 1 — 2026 Driver Standings (after round ").append(standings.round()).append(")\n");
        String header = changeRound == null
                ? "%-4s %-4s %-24s %-16s %6s %4s%n"
                : "%-4s %-4s %-24s %-16s %6s %4s %5s%n";
        out.append(String.format(header, "POS", "CODE", "DRIVER", "TEAM", "PTS", "WINS",
                changeRound == null ? null : "Δ R" + changeRound));
        for (F1Data.DriverStanding s : standings.drivers()) {
            String change = changes == null ? null : changes.getOrDefault(s.driverId(), "–");
            if (changeRound == null) {
                out.append(String.format("%-4d %-4s %-24s %-16s %6s %4d%n",
                        s.position(), s.code(), s.displayName(), s.constructorName(),
                        fmtPoints(s.points()), s.wins()));
            } else {
                out.append(String.format("%-4d %-4s %-24s %-16s %6s %4d %5s%n",
                        s.position(), s.code(), s.displayName(), s.constructorName(),
                        fmtPoints(s.points()), s.wins(), change));
            }
        }
        return out.toString();
    }

    public static String constructorStandingsText(F1Data.ConstructorStandingsList standings) {
        StringBuilder out = new StringBuilder();
        out.append("Formula 1 — 2026 Constructor Standings (after round ").append(standings.round()).append(")\n");
        out.append(String.format("%-4s %-18s %-12s %6s %4s%n", "POS", "TEAM", "NATIONALITY", "PTS", "WINS"));
        for (F1Data.ConstructorStanding s : standings.constructors()) {
            out.append(String.format("%-4d %-18s %-12s %6s %4d%n",
                    s.position(), s.name(), s.nationality(), fmtPoints(s.points()), s.wins()));
        }
        return out.toString();
    }

    // -------------------------------------------------------------- calendar

    public static String calendarText(List<F1Data.Race> races) {
        StringBuilder out = new StringBuilder();
        out.append("Formula 1 — 2026 Calendar (").append(races.size()).append(" races)\n");
        out.append(String.format("%-4s %-12s %-32s %-16s %-14s%n", "RND", "DATE", "GRAND PRIX", "CIRCUIT", "PLACE"));
        for (F1Data.Race r : races) {
            out.append(String.format("%-4d %-12s %-32s %-16s %-14s%n",
                    r.round(), r.date(), r.raceName(), r.circuitName(),
                    r.locality() + ", " + r.country()));
        }
        return out.toString();
    }

    // --------------------------------------------------------------- results

    public static String resultsText(int round, String raceName, String date,
                                     List<F1Data.RaceResult> results) {
        StringBuilder out = new StringBuilder();
        out.append("Round ").append(round).append(" — ").append(raceName)
                .append(" (").append(date).append(")\n");
        out.append(String.format("%-4s %-4s %-24s %-12s %5s %4s %-12s %10s%n",
                "POS", "CODE", "DRIVER", "TEAM", "PTS", "GRID", "STATUS", "TIME"));
        for (F1Data.RaceResult r : results) {
            String time = r.time() == null ? "—" : r.time();
            out.append(String.format("%-4s %-4s %-24s %-12s %5s %4s %-12s %10s%n",
                    r.positionText(), r.code(), r.displayName(), r.constructorName(),
                    fmtPoints(r.points()), r.grid(), r.status(), time));
        }
        F1Data.RaceResult fastest = null;
        for (F1Data.RaceResult r : results) {
            if (r.fastestLapRank() != null && r.fastestLapRank() == 1) {
                fastest = r;
            }
        }
        if (fastest != null) {
            out.append("Fastest lap: ").append(fastest.code()).append(" ")
                    .append(fastest.fastestLapTime()).append('\n');
        }
        return out.toString();
    }

    public static String qualifyingText(int round, String raceName, String date,
                                        List<F1Data.QualiResult> quali) {
        StringBuilder out = new StringBuilder();
        out.append("Round ").append(round).append(" — ").append(raceName)
                .append(" qualifying (").append(date).append(")\n");
        out.append(String.format("%-4s %-4s %-24s %-12s %10s %10s %10s%n",
                "POS", "CODE", "DRIVER", "TEAM", "Q1", "Q2", "Q3"));
        for (F1Data.QualiResult q : quali) {
            out.append(String.format("%-4d %-4s %-24s %-12s %10s %10s %10s%n",
                    q.position(), q.code(), q.displayName(), q.constructorName(),
                    q.q1() == null ? "—" : q.q1(),
                    q.q2() == null ? "—" : q.q2(),
                    q.q3() == null ? "—" : q.q3()));
        }
        return out.toString();
    }

    // ---------------------------------------------------------------- driver

    public static String driverSeasonText(F1Data.DriverStanding standing,
                                          List<F1Data.DriverSeasonResult> races,
                                          List<F1Data.DriverSeasonResult> sprints) {
        StringBuilder out = new StringBuilder();
        out.append(standing.displayName()).append(" (").append(standing.code()).append(") — ")
                .append(standing.constructorName()).append(" — 2026 season\n");
        out.append("Championship: P").append(standing.position()).append(", ")
                .append(fmtPoints(standing.points())).append(" points, ")
                .append(standing.wins()).append(" wins\n");
        out.append(String.format("%-4s %-32s %-6s %5s %-10s %6s%n",
                "RND", "GRAND PRIX", "POS", "PTS", "STATUS", "CUM"));
        double cum = 0;
        Map<Integer, Double> sprintPts = new java.util.HashMap<>();
        for (F1Data.DriverSeasonResult s : sprints) {
            sprintPts.merge(s.round(), s.points(), Double::sum);
        }
        for (F1Data.DriverSeasonResult r : races) {
            cum += r.points() + sprintPts.getOrDefault(r.round(), 0.0);
            String note = sprintPts.containsKey(r.round())
                    ? " (incl. " + fmtPoints(sprintPts.get(r.round())) + " sprint)"
                    : "";
            out.append(String.format("%-4d %-32s %-6s %5s %-10s %6s%s%n",
                    r.round(), r.raceName(), r.positionText(), fmtPoints(r.points()),
                    r.status(), fmtPoints(cum), note));
        }
        return out.toString();
    }

    // ------------------------------------------------------------------ next

    public static String nextText(F1Data.NextRace next) {
        if (!next.hasRaces()) {
            return "2026 season complete — the 2027 calendar has not been published yet.\n"
                    + "No next race is scheduled. Check back once the FIA publishes the 2027 calendar.\n";
        }
        F1Data.Race r = next.races().get(0);
        return "Next race: " + r.raceName() + " (round " + r.round() + ", " + next.season() + ")\n"
                + r.circuitName() + ", " + r.locality() + ", " + r.country() + " — " + r.date()
                + (r.time() == null ? "" : " " + r.time()) + "\n";
    }

    // ------------------------------------------------------------------ chart

    public static String chartText(Map<String, double[]> series, int rounds) {
        StringBuilder out = new StringBuilder();
        out.append("Championship points progression — top 5 drivers, 2026 (rounds 1–")
                .append(rounds).append(", incl. sprint points)\n");
        out.append(PointsProgression.chart(series, rounds));
        return out.toString();
    }

    // ------------------------------------------------------------------- json

    public static String driverStandingsJson(F1Data.StandingsList standings,
                                             Map<String, String> changes) {
        StringBuilder out = new StringBuilder();
        out.append("{\"season\":").append(standings.season())
                .append(",\"round\":").append(standings.round())
                .append(",\"drivers\":[");
        boolean first = true;
        for (F1Data.DriverStanding s : standings.drivers()) {
            if (!first) {
                out.append(',');
            }
            first = false;
            out.append("{\"position\":").append(s.position())
                    .append(",\"code\":\"").append(Json.escape(s.code())).append('"')
                    .append(",\"driver\":\"").append(Json.escape(s.displayName())).append('"')
                    .append(",\"team\":\"").append(Json.escape(s.constructorName())).append('"')
                    .append(",\"points\":").append(fmtPoints(s.points()))
                    .append(",\"wins\":").append(s.wins());
            if (changes != null) {
                out.append(",\"change\":\"").append(Json.escape(changes.getOrDefault(s.driverId(), "–"))).append('"');
            }
            out.append('}');
        }
        out.append("]}");
        return out.toString();
    }

    public static String constructorStandingsJson(F1Data.ConstructorStandingsList standings) {
        StringBuilder out = new StringBuilder();
        out.append("{\"season\":").append(standings.season())
                .append(",\"round\":").append(standings.round())
                .append(",\"constructors\":[");
        boolean first = true;
        for (F1Data.ConstructorStanding s : standings.constructors()) {
            if (!first) {
                out.append(',');
            }
            first = false;
            out.append("{\"position\":").append(s.position())
                    .append(",\"name\":\"").append(Json.escape(s.name())).append('"')
                    .append(",\"nationality\":\"").append(Json.escape(s.nationality())).append('"')
                    .append(",\"points\":").append(fmtPoints(s.points()))
                    .append(",\"wins\":").append(s.wins()).append('}');
        }
        out.append("]}");
        return out.toString();
    }

    public static String calendarJson(List<F1Data.Race> races) {
        StringBuilder out = new StringBuilder();
        out.append("{\"season\":2026,\"races\":[");
        boolean first = true;
        for (F1Data.Race r : races) {
            if (!first) {
                out.append(',');
            }
            first = false;
            out.append("{\"round\":").append(r.round())
                    .append(",\"raceName\":\"").append(Json.escape(r.raceName())).append('"')
                    .append(",\"date\":\"").append(r.date()).append('"')
                    .append(",\"circuit\":\"").append(Json.escape(r.circuitName())).append('"')
                    .append(",\"locality\":\"").append(Json.escape(r.locality())).append('"')
                    .append(",\"country\":\"").append(Json.escape(r.country())).append("\"}");
        }
        out.append("]}");
        return out.toString();
    }

    public static String resultsJson(int round, List<F1Data.RaceResult> results) {
        StringBuilder out = new StringBuilder();
        out.append("{\"round\":").append(round).append(",\"results\":[");
        boolean first = true;
        for (F1Data.RaceResult r : results) {
            if (!first) {
                out.append(',');
            }
            first = false;
            out.append("{\"position\":").append(r.position())
                    .append(",\"code\":\"").append(Json.escape(r.code())).append('"')
                    .append(",\"driver\":\"").append(Json.escape(r.displayName())).append('"')
                    .append(",\"team\":\"").append(Json.escape(r.constructorName())).append('"')
                    .append(",\"points\":").append(fmtPoints(r.points()))
                    .append(",\"status\":\"").append(Json.escape(r.status())).append('"')
                    .append(",\"time\":").append(r.time() == null ? "null" : "\"" + Json.escape(r.time()) + "\"")
                    .append(",\"fastestLap\":").append(r.fastestLapTime() == null ? "null"
                            : "\"" + Json.escape(r.fastestLapTime()) + "\"")
                    .append('}');
        }
        out.append("]}");
        return out.toString();
    }

    public static String nextJson(F1Data.NextRace next) {
        if (!next.hasRaces()) {
            return "{\"season\":" + next.season() + ",\"round\":" + next.round()
                    + ",\"races\":[],\"note\":\"2026 season complete — 2027 calendar not yet published\"}";
        }
        F1Data.Race r = next.races().get(0);
        return "{\"season\":" + next.season() + ",\"round\":" + next.round()
                + ",\"races\":[{\"round\":" + r.round()
                + ",\"raceName\":\"" + Json.escape(r.raceName()) + "\""
                + ",\"date\":\"" + r.date() + "\""
                + ",\"circuit\":\"" + Json.escape(r.circuitName()) + "\"}]}";
    }

    public static String driverSeasonJson(F1Data.DriverStanding standing,
                                          List<F1Data.DriverSeasonResult> races,
                                          List<F1Data.DriverSeasonResult> sprints) {
        StringBuilder out = new StringBuilder();
        out.append("{\"driverId\":\"").append(Json.escape(standing.driverId())).append('"')
                .append(",\"code\":\"").append(Json.escape(standing.code())).append('"')
                .append(",\"driver\":\"").append(Json.escape(standing.displayName())).append('"')
                .append(",\"team\":\"").append(Json.escape(standing.constructorName())).append('"')
                .append(",\"position\":").append(standing.position())
                .append(",\"points\":").append(fmtPoints(standing.points()))
                .append(",\"wins\":").append(standing.wins())
                .append(",\"races\":[");
        boolean first = true;
        Map<Integer, Double> sprintPts = new java.util.HashMap<>();
        for (F1Data.DriverSeasonResult s : sprints) {
            sprintPts.merge(s.round(), s.points(), Double::sum);
        }
        for (F1Data.DriverSeasonResult r : races) {
            if (!first) {
                out.append(',');
            }
            first = false;
            out.append("{\"round\":").append(r.round())
                    .append(",\"raceName\":\"").append(Json.escape(r.raceName())).append('"')
                    .append(",\"position\":\"").append(Json.escape(r.positionText())).append('"')
                    .append(",\"points\":").append(fmtPoints(r.points()))
                    .append(",\"sprintPoints\":").append(fmtPoints(sprintPts.getOrDefault(r.round(), 0.0)))
                    .append(",\"status\":\"").append(Json.escape(r.status())).append("\"}");
        }
        out.append("]}");
        return out.toString();
    }

    public static String chartJson(Map<String, double[]> series, int rounds) {
        StringBuilder out = new StringBuilder();
        out.append("{\"rounds\":").append(rounds).append(",\"drivers\":[");
        boolean first = true;
        for (Map.Entry<String, double[]> e : series.entrySet()) {
            if (!first) {
                out.append(',');
            }
            first = false;
            out.append("{\"label\":\"").append(Json.escape(e.getKey())).append("\",\"cumulative\":[");
            for (int i = 0; i < e.getValue().length; i++) {
                if (i > 0) {
                    out.append(',');
                }
                out.append(fmtPoints(e.getValue()[i]));
            }
            out.append("]}");
        }
        out.append("]}");
        return out.toString();
    }
}
