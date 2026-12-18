package pitwall;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Formatting tests for the CLI's human-readable output. */
class ReportTest {

    @Test
    void driverStandingsTextShowsChampionAndPoints() {
        F1Data.StandingsList s = F1Data.parseDriverStandings(
                TestUtil.snapshot("driver-standings-2026.json"));
        String text = Report.driverStandingsText(s, null, null);
        assertTrue(text.contains("Andrea Kimi Antonelli"));
        assertTrue(text.contains("ANT"));
        assertTrue(text.contains("442"));
        assertTrue(text.contains("Mercedes"));
        assertTrue(text.contains("VER"));
        assertTrue(text.contains("341"));
    }

    @Test
    void driverStandingsTextShowsChangeColumnWhenGiven() {
        F1Data.StandingsList current = F1Data.parseDriverStandings(
                TestUtil.snapshot("driver-standings-round12.json"));
        F1Data.StandingsList prev = F1Data.parseDriverStandings(
                TestUtil.snapshot("driver-standings-round1.json"));
        Map<String, String> changes = F1Data.positionChanges(current.drivers(), prev.drivers());
        String text = Report.driverStandingsText(current, changes, 1);
        assertTrue(text.contains("▲1")); // Antonelli gained a place
        assertTrue(text.contains("▼1")); // Russell lost one
        assertTrue(text.contains("Δ R1"));
    }

    @Test
    void constructorStandingsTextShowsMercedes736() {
        F1Data.ConstructorStandingsList s = F1Data.parseConstructorStandings(
                TestUtil.snapshot("constructor-standings-2026.json"));
        String text = Report.constructorStandingsText(s);
        assertTrue(text.contains("Mercedes"));
        assertTrue(text.contains("736"));
        assertTrue(text.contains("Ferrari"));
        assertTrue(text.contains("545"));
    }

    @Test
    void calendarTextListsAll23Races() {
        List<F1Data.Race> races = F1Data.parseCalendar(TestUtil.snapshot("calendar-2026.json"));
        String text = Report.calendarText(races);
        assertTrue(text.contains("Australian Grand Prix"));
        assertTrue(text.contains("2026-03-08"));
        assertTrue(text.contains("Abu Dhabi Grand Prix"));
        assertTrue(text.contains("2026-12-06"));
        assertTrue(text.contains("Bahrain Grand Prix in Malaysia"));
    }

    @Test
    void resultsTextShowsWinnerTimeAndFastestLap() {
        List<F1Data.RaceResult> results = F1Data.parseResults(
                TestUtil.snapshot("results-round23-abu-dhabi.json"));
        String text = Report.resultsText(23, "Abu Dhabi Grand Prix", "2026-12-06", results);
        assertTrue(text.contains("Max Verstappen"));
        assertTrue(text.contains("1:27:36.635"));
        assertTrue(text.contains("Fastest lap: VER 1:27.335"));
        assertTrue(text.contains("+1.672"));
    }

    @Test
    void qualifyingTextShowsPoleTime() {
        List<F1Data.QualiResult> quali = F1Data.parseQualifying(
                TestUtil.snapshot("qualifying-round23-abu-dhabi.json"));
        String text = Report.qualifyingText(23, "Abu Dhabi Grand Prix", "2026-12-06", quali);
        assertTrue(text.contains("Isack Hadjar"));
        assertTrue(text.contains("1:23.956"));
        assertTrue(text.contains("1:24.164")); // Verstappen P4
    }

    @Test
    void nextTextSaysSeasonCompleteWithoutInventingADate() {
        F1Data.NextRace next = F1Data.parseNext(TestUtil.snapshot("next-2027-empty.json"));
        String text = Report.nextText(next);
        assertTrue(text.contains("2026 season complete"));
        assertTrue(text.contains("2027 calendar has not been published"));
        // No date may appear in the empty-next message.
        assertTrue(!text.matches("(?s).*2027-\\d\\d-\\d\\d.*"));
    }

    @Test
    void driverSeasonTextShowsChampionshipLineAndSprintNotes() {
        F1Data.StandingsList s = F1Data.parseDriverStandings(
                TestUtil.snapshot("driver-standings-2026.json"));
        F1Data.DriverStanding ant = s.drivers().get(0);
        List<F1Data.DriverSeasonResult> races = F1Data.parseDriverResults(
                TestUtil.snapshot("driver-antonelli-results-2026.json"));
        List<F1Data.DriverSeasonResult> sprints = F1Data.parseDriverSprintResults(
                TestUtil.snapshot("driver-antonelli-sprint-2026.json"));
        String text = Report.driverSeasonText(ant, races, sprints);
        assertTrue(text.contains("Andrea Kimi Antonelli (ANT)"));
        assertTrue(text.contains("P1, 442 points, 10 wins"));
        assertTrue(text.contains("Chinese Grand Prix"));
        assertTrue(text.contains("incl. 4 sprint"));
        assertTrue(text.contains("442")); // final cumulative
    }

    @Test
    void standingsJsonIsValidJsonWithChampion() {
        F1Data.StandingsList s = F1Data.parseDriverStandings(
                TestUtil.snapshot("driver-standings-2026.json"));
        String json = Report.driverStandingsJson(s, null);
        Object parsed = Json.parse(json);
        Map<String, Object> obj = Json.obj(parsed);
        assertEquals(2026.0, Json.num(Json.field(obj, "season")), 0.0001);
        List<Object> drivers = Json.arr(Json.field(obj, "drivers"));
        assertEquals(25, drivers.size());
        Map<String, Object> first = Json.obj(drivers.get(0));
        assertEquals("ANT", Json.str(Json.field(first, "code")));
        assertEquals(442.0, Json.num(Json.field(first, "points")), 0.0001);
    }
}
