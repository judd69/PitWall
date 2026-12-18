package pitwall;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data model for the Jolpica Ergast F1 API (https://api.jolpi.ca/ergast/f1),
 * plus parsers from the raw JSON the API returns. Ergast sends most numbers
 * as strings ("442", "23"), so parsing is lenient about string vs number.
 *
 * <p>All figures come from the API as-is. One quirk is passed through
 * faithfully: round 16 of 2026 is named "Bahrain Grand Prix in Malaysia"
 * in the source data — PitWall displays the API's raceName, it does not
 * "correct" it.
 */
public final class F1Data {

    private F1Data() {
    }

    // ------------------------------------------------------------- records

    public record DriverStanding(int position, double points, int wins,
                                 String driverId, String code, String givenName, String familyName,
                                 String nationality, String permanentNumber,
                                 String constructorId, String constructorName) {
        public String displayName() {
            return givenName + " " + familyName;
        }
    }

    public record ConstructorStanding(int position, double points, int wins,
                                      String constructorId, String name, String nationality) {
    }

    public record Race(int round, String raceName, String date, String time,
                       String circuitName, String locality, String country) {
    }

    public record RaceResult(int position, String positionText, double points,
                             String driverId, String code, String givenName, String familyName,
                             String constructorName, String grid, int laps, String status,
                             String time, String fastestLapTime, Integer fastestLapRank) {
        public String displayName() {
            return givenName + " " + familyName;
        }
    }

    public record QualiResult(int position, String driverId, String code, String givenName, String familyName,
                              String constructorName, String q1, String q2, String q3) {
        public String displayName() {
            return givenName + " " + familyName;
        }
        /** Best session time: Q3 if present, else Q2, else Q1. */
        public String best() {
            if (q3 != null) {
                return q3;
            }
            if (q2 != null) {
                return q2;
            }
            return q1;
        }
    }

    /** One Grand Prix or sprint result for a single driver, in a season. */
    public record DriverSeasonResult(int round, String raceName, String date,
                                     int position, String positionText, double points,
                                     String status, boolean sprint) {
    }

    public record NextRace(int season, int round, List<Race> races) {
        public boolean hasRaces() {
            return !races.isEmpty();
        }
    }

    public record StandingsList(int season, int round, List<DriverStanding> drivers) {
    }

    public record ConstructorStandingsList(int season, int round, List<ConstructorStanding> constructors) {
    }

    // ------------------------------------------------------------ helpers

    private static Map<String, Object> mrData(String json) {
        return Json.obj(Json.field(Json.obj(Json.parse(json)), "MRData"));
    }

    private static int intField(Map<String, Object> o, String key) {
        Object v = Json.field(o, key);
        if (v instanceof Double d) {
            return d.intValue();
        }
        return Integer.parseInt(Json.strOrNum(v));
    }

    private static double pointsField(Map<String, Object> o, String key) {
        return Double.parseDouble(Json.strOrNum(Json.field(o, key)));
    }

    private static String strField(Map<String, Object> o, String key) {
        return Json.strOrNum(Json.field(o, key));
    }

    private static String optStr(Map<String, Object> o, String key) {
        Object v = Json.optField(o, key);
        return v == null ? null : Json.strOrNum(v);
    }

    /** Position with fallbacks for entries missing a numeric "position" (see above). */
    private static int optPosition(Map<String, Object> o, int listIndex) {
        Object v = Json.optField(o, "position");
        if (v != null) {
            return Integer.parseInt(Json.strOrNum(v));
        }
        String text = optStr(o, "positionText");
        if (text != null) {
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException ignored) {
                // positionText "-" or similar: fall through to list order.
            }
        }
        return listIndex + 1;
    }

    // ------------------------------------------------------------ parsers

    /** Parses a driver-standings response (current or per-round). */
    public static StandingsList parseDriverStandings(String json) {
        Map<String, Object> table = Json.obj(Json.field(mrData(json), "StandingsTable"));
        int season = intField(table, "season");
        int round = intField(table, "round");
        List<Object> lists = Json.arr(Json.field(table, "StandingsLists"));
        if (lists.isEmpty()) {
            return new StandingsList(season, round, List.of());
        }
        Map<String, Object> list = Json.obj(lists.get(0));
        List<DriverStanding> out = new ArrayList<>();
        List<Object> entries = Json.arr(Json.field(list, "DriverStandings"));
        for (int i = 0; i < entries.size(); i++) {
            Map<String, Object> e = Json.obj(entries.get(i));
            Map<String, Object> d = Json.obj(Json.field(e, "Driver"));
            List<Object> cons = Json.arr(Json.field(e, "Constructors"));
            Map<String, Object> c = cons.isEmpty() ? Map.of() : Json.obj(cons.get(0));
            // Quirk in the source data: round 1 lists Stroll with no "position"
            // key and positionText "-". Fall back to the numeric positionText,
            // then to the entry's order in the list.
            int position = optPosition(e, i);
            out.add(new DriverStanding(
                    position, pointsField(e, "points"), intField(e, "wins"),
                    strField(d, "driverId"), optStr(d, "code"),
                    strField(d, "givenName"), strField(d, "familyName"),
                    strField(d, "nationality"), optStr(d, "permanentNumber"),
                    optStr(c, "constructorId"), optStr(c, "name")));
        }
        return new StandingsList(season, round, out);
    }

    /** Parses a constructor-standings response. */
    public static ConstructorStandingsList parseConstructorStandings(String json) {
        Map<String, Object> table = Json.obj(Json.field(mrData(json), "StandingsTable"));
        int season = intField(table, "season");
        int round = intField(table, "round");
        List<Object> lists = Json.arr(Json.field(table, "StandingsLists"));
        if (lists.isEmpty()) {
            return new ConstructorStandingsList(season, round, List.of());
        }
        Map<String, Object> list = Json.obj(lists.get(0));
        List<ConstructorStanding> out = new ArrayList<>();
        for (Object entry : Json.arr(Json.field(list, "ConstructorStandings"))) {
            Map<String, Object> e = Json.obj(entry);
            Map<String, Object> c = Json.obj(Json.field(e, "Constructor"));
            out.add(new ConstructorStanding(
                    intField(e, "position"), pointsField(e, "points"), intField(e, "wins"),
                    strField(c, "constructorId"), strField(c, "name"), strField(c, "nationality")));
        }
        return new ConstructorStandingsList(season, round, out);
    }

    /** Parses a season calendar (RaceTable with a Races array). */
    public static List<Race> parseCalendar(String json) {
        Map<String, Object> table = Json.obj(Json.field(mrData(json), "RaceTable"));
        List<Race> out = new ArrayList<>();
        for (Object entry : Json.arr(Json.field(table, "Races"))) {
            out.add(parseRace(Json.obj(entry)));
        }
        return out;
    }

    private static Race parseRace(Map<String, Object> r) {
        Map<String, Object> circuit = Json.obj(Json.field(r, "Circuit"));
        Map<String, Object> loc = Json.obj(Json.field(circuit, "Location"));
        return new Race(
                intField(r, "round"), strField(r, "raceName"), strField(r, "date"),
                optStr(r, "time"), strField(circuit, "circuitName"),
                strField(loc, "locality"), strField(loc, "country"));
    }

    /** Parses a round-results response; returns the single race's results. */
    public static List<RaceResult> parseResults(String json) {
        Map<String, Object> table = Json.obj(Json.field(mrData(json), "RaceTable"));
        List<Object> races = Json.arr(Json.field(table, "Races"));
        if (races.isEmpty()) {
            return List.of();
        }
        Map<String, Object> race = Json.obj(races.get(0));
        List<RaceResult> out = new ArrayList<>();
        for (Object entry : Json.arr(Json.field(race, "Results"))) {
            Map<String, Object> e = Json.obj(entry);
            Map<String, Object> d = Json.obj(Json.field(e, "Driver"));
            Map<String, Object> c = Json.obj(Json.field(e, "Constructor"));
            String time = null;
            Object timeObj = Json.optField(e, "Time");
            if (timeObj instanceof Map<?, ?>) {
                time = optStr(Json.obj(timeObj), "time");
            }
            String flTime = null;
            Integer flRank = null;
            Object flObj = Json.optField(e, "FastestLap");
            if (flObj instanceof Map<?, ?>) {
                Map<String, Object> fl = Json.obj(flObj);
                flRank = intField(fl, "rank");
                Object flTimeObj = Json.optField(fl, "Time");
                if (flTimeObj instanceof Map<?, ?>) {
                    flTime = optStr(Json.obj(flTimeObj), "time");
                }
            }
            out.add(new RaceResult(
                    intField(e, "position"), strField(e, "positionText"), pointsField(e, "points"),
                    strField(d, "driverId"), optStr(d, "code"),
                    strField(d, "givenName"), strField(d, "familyName"),
                    strField(c, "name"), optStr(e, "grid"),
                    optStr(e, "laps") == null ? 0 : Integer.parseInt(optStr(e, "laps")),
                    strField(e, "status"), time, flTime, flRank));
        }
        return out;
    }

    /** Parses a round-qualifying response; returns the single race's qualifying. */
    public static List<QualiResult> parseQualifying(String json) {
        Map<String, Object> table = Json.obj(Json.field(mrData(json), "RaceTable"));
        List<Object> races = Json.arr(Json.field(table, "Races"));
        if (races.isEmpty()) {
            return List.of();
        }
        Map<String, Object> race = Json.obj(races.get(0));
        List<QualiResult> out = new ArrayList<>();
        for (Object entry : Json.arr(Json.field(race, "QualifyingResults"))) {
            Map<String, Object> e = Json.obj(entry);
            Map<String, Object> d = Json.obj(Json.field(e, "Driver"));
            Map<String, Object> c = Json.obj(Json.field(e, "Constructor"));
            out.add(new QualiResult(
                    intField(e, "position"), strField(d, "driverId"), optStr(d, "code"),
                    strField(d, "givenName"), strField(d, "familyName"),
                    strField(c, "name"), optStr(e, "Q1"), optStr(e, "Q2"), optStr(e, "Q3")));
        }
        return out;
    }

    /** Parses a per-driver season results response (Grand Prix results). */
    public static List<DriverSeasonResult> parseDriverResults(String json) {
        return parseDriverSeason(json, false);
    }

    /** Parses a per-driver season sprint-results response. */
    public static List<DriverSeasonResult> parseDriverSprintResults(String json) {
        return parseDriverSeason(json, true);
    }

    private static List<DriverSeasonResult> parseDriverSeason(String json, boolean sprint) {
        Map<String, Object> table = Json.obj(Json.field(mrData(json), "RaceTable"));
        List<DriverSeasonResult> out = new ArrayList<>();
        String key = sprint ? "SprintResults" : "Results";
        for (Object entry : Json.arr(Json.field(table, "Races"))) {
            Map<String, Object> r = Json.obj(entry);
            Object resultsObj = Json.optField(r, key);
            if (!(resultsObj instanceof List<?>)) {
                continue;
            }
            List<Object> results = Json.arr(resultsObj);
            if (results.isEmpty()) {
                continue;
            }
            Map<String, Object> e = Json.obj(results.get(0));
            out.add(new DriverSeasonResult(
                    intField(r, "round"), strField(r, "raceName"), strField(r, "date"),
                    intField(e, "position"), strField(e, "positionText"),
                    pointsField(e, "points"), strField(e, "status"), sprint));
        }
        return out;
    }

    /** Parses a next-race response; Races may be empty (calendar not yet published). */
    public static NextRace parseNext(String json) {
        Map<String, Object> table = Json.obj(Json.field(mrData(json), "RaceTable"));
        int season = intField(table, "season");
        int round = intField(table, "round");
        List<Race> out = new ArrayList<>();
        for (Object entry : Json.arr(Json.field(table, "Races"))) {
            out.add(parseRace(Json.obj(entry)));
        }
        return new NextRace(season, round, out);
    }

    // ------------------------------------------------------- position change

    /**
     * Compares a standings list against an earlier round's list, by driverId.
     * Returns, per driverId, "▲n" (gained n places), "▼n" (lost n), "–" (same)
     * or "NEW" (not in the earlier list). Drivers absent from the current
     * list are not returned.
     */
    public static Map<String, String> positionChanges(List<DriverStanding> current,
                                                      List<DriverStanding> previous) {
        Map<String, Integer> prevPos = new HashMap<>();
        for (DriverStanding s : previous) {
            prevPos.put(s.driverId(), s.position());
        }
        Map<String, String> out = new HashMap<>();
        for (DriverStanding s : current) {
            Integer before = prevPos.get(s.driverId());
            if (before == null) {
                out.put(s.driverId(), "NEW");
            } else if (before == s.position()) {
                out.put(s.driverId(), "–");
            } else if (before > s.position()) {
                out.put(s.driverId(), "▲" + (before - s.position()));
            } else {
                out.put(s.driverId(), "▼" + (s.position() - before));
            }
        }
        return out;
    }
}
