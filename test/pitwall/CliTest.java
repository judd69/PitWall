package pitwall;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** End-to-end CLI tests replaying the saved snapshots in examples/. */
class CliTest {

    private record Result(int code, String out, String err) {
    }

    private Result run(String... args) {
        ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
        ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(outBytes, true, StandardCharsets.UTF_8);
        PrintStream err = new PrintStream(errBytes, true, StandardCharsets.UTF_8);
        int code = Main.run(args, out, err);
        return new Result(code,
                outBytes.toString(StandardCharsets.UTF_8),
                errBytes.toString(StandardCharsets.UTF_8));
    }

    private static final String[] FROM_FILE = {"--from-file", "examples"};

    private String[] withFromFile(String... rest) {
        String[] args = new String[FROM_FILE.length + rest.length];
        System.arraycopy(FROM_FILE, 0, args, 0, FROM_FILE.length);
        System.arraycopy(rest, 0, args, FROM_FILE.length, rest.length);
        return args;
    }

    @Test
    void defaultCommandPrintsStandingsSummary() {
        Result r = run(withFromFile());
        assertEquals(0, r.code());
        assertTrue(r.out().contains("Andrea Kimi Antonelli"));
        assertTrue(r.out().contains("442"));
        assertTrue(r.out().contains("Mercedes"));
        assertTrue(r.out().contains("736"));
        assertTrue(r.out().contains("2026 season complete"));
    }

    @Test
    void standingsShowsChangeColumnAgainstRound12Snapshot() {
        Result r = run(withFromFile("standings"));
        assertEquals(0, r.code());
        assertTrue(r.out().contains("ANT"));
        assertTrue(r.out().contains("442"));
        // Latest earlier-round snapshot is round 12, so changes are vs R12.
        assertTrue(r.out().contains("Δ R12"));
    }

    @Test
    void standingsConstructors() {
        Result r = run(withFromFile("standings", "--constructors"));
        assertEquals(0, r.code());
        assertTrue(r.out().contains("Mercedes"));
        assertTrue(r.out().contains("736"));
        assertTrue(r.out().contains("Ferrari"));
        assertTrue(r.out().contains("545"));
        assertTrue(r.out().contains("Red Bull"));
        assertTrue(r.out().contains("485"));
    }

    @Test
    void standingsJsonIsParseable() {
        Result r = run(withFromFile("--json", "standings"));
        assertEquals(0, r.code());
        Object parsed = Json.parse(r.out());
        assertEquals(25, Json.arr(Json.field(Json.obj(parsed), "drivers")).size());
    }

    @Test
    void calendarLists23Races() {
        Result r = run(withFromFile("calendar"));
        assertEquals(0, r.code());
        assertTrue(r.out().contains("23 races"));
        assertTrue(r.out().contains("Australian Grand Prix"));
        assertTrue(r.out().contains("2026-03-08"));
        assertTrue(r.out().contains("Abu Dhabi Grand Prix"));
        assertTrue(r.out().contains("2026-12-06"));
    }

    @Test
    void resultsDefaultsToLastRound() {
        Result r = run(withFromFile("results"));
        assertEquals(0, r.code());
        assertTrue(r.out().contains("Round 23"));
        assertTrue(r.out().contains("Abu Dhabi Grand Prix"));
        assertTrue(r.out().contains("Max Verstappen"));
        assertTrue(r.out().contains("1:27:36.635"));
        assertTrue(r.out().contains("Fastest lap: VER 1:27.335"));
    }

    @Test
    void qualifyingDefaultsToLastRound() {
        Result r = run(withFromFile("qualifying"));
        assertEquals(0, r.code());
        assertTrue(r.out().contains("Isack Hadjar"));
        assertTrue(r.out().contains("1:23.956"));
    }

    @Test
    void nextSaysSeasonComplete() {
        Result r = run(withFromFile("next"));
        assertEquals(0, r.code());
        assertTrue(r.out().contains("2026 season complete"));
        assertTrue(r.out().contains("2027 calendar has not been published"));
    }

    @Test
    void driverByCodeShowsSeasonTable() {
        Result r = run(withFromFile("driver", "ANT"));
        assertEquals(0, r.code());
        assertTrue(r.out().contains("Andrea Kimi Antonelli (ANT)"));
        assertTrue(r.out().contains("P1, 442 points, 10 wins"));
        assertTrue(r.out().contains("Chinese Grand Prix"));
        assertTrue(r.out().contains("442"));
    }

    @Test
    void driverAcceptsLowercaseCodeAndDriverId() {
        Result lower = run(withFromFile("driver", "ant"));
        assertEquals(0, lower.code());
        assertTrue(lower.out().contains("Andrea Kimi Antonelli"));
        Result byId = run(withFromFile("driver", "max_verstappen"));
        assertEquals(0, byId.code());
        assertTrue(byId.out().contains("Max Verstappen"));
        assertTrue(byId.out().contains("341"));
    }

    @Test
    void driverUnknownExits2() {
        Result r = run(withFromFile("driver", "XXX"));
        assertEquals(2, r.code());
        assertTrue(r.err().contains("unknown driver"));
    }

    @Test
    void chartShowsTopFiveProgression() {
        Result r = run(withFromFile("chart"));
        assertEquals(0, r.code());
        assertTrue(r.out().contains("ANT 442"));
        assertTrue(r.out().contains("VER 341"));
        assertTrue(r.out().contains("RUS 294"));
        assertTrue(r.out().contains("NOR 284"));
        assertTrue(r.out().contains("HAM 283"));
        assertTrue(r.out().contains("rounds 1-23"));
    }

    @Test
    void chartJsonIsParseable() {
        Result r = run(withFromFile("--json", "chart"));
        assertEquals(0, r.code());
        Object parsed = Json.parse(r.out());
        assertEquals(5, Json.arr(Json.field(Json.obj(parsed), "drivers")).size());
    }

    @Test
    void helpAndVersionExit0() {
        assertEquals(0, run("--help").code());
        assertTrue(run("--help").out().contains("PitWall"));
        Result v = run("--version");
        assertEquals(0, v.code());
        assertTrue(v.out().contains("pitwall"));
    }

    @Test
    void unknownCommandExits2() {
        Result r = run(withFromFile("frobnicate"));
        assertEquals(2, r.code());
        assertTrue(r.err().contains("unknown command"));
    }

    @Test
    void roundOutOfRangeExits2() {
        Result r = run(withFromFile("results", "--round", "24"));
        assertEquals(2, r.code());
        assertTrue(r.err().contains("--round must be between 1 and 23"));
    }

    @Test
    void missingSnapshotDirectoryExits1() {
        Result r = run("--from-file", "no-such-dir", "standings");
        assertEquals(1, r.code());
        assertTrue(r.err().contains("error:"));
    }
}
