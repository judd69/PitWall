package pitwall;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Parsing tests against the real saved Jolpica snapshots in examples/. */
class F1DataTest {

    @Test
    void driverStandingsChampionIsAntonelli442With10Wins() {
        F1Data.StandingsList s = F1Data.parseDriverStandings(
                TestUtil.snapshot("driver-standings-2026.json"));
        assertEquals(2026, s.season());
        assertEquals(23, s.round());
        assertEquals(25, s.drivers().size());
        F1Data.DriverStanding champion = s.drivers().get(0);
        assertEquals("antonelli", champion.driverId());
        assertEquals("ANT", champion.code());
        assertEquals("Andrea Kimi Antonelli", champion.displayName());
        assertEquals(1, champion.position());
        assertEquals(442.0, champion.points());
        assertEquals(10, champion.wins());
        assertEquals("Mercedes", champion.constructorName());
        assertEquals("Italian", champion.nationality());
    }

    @Test
    void driverStandingsTopFiveMatchVerifiedFigures() {
        F1Data.StandingsList s = F1Data.parseDriverStandings(
                TestUtil.snapshot("driver-standings-2026.json"));
        assertEquals("VER", s.drivers().get(1).code());
        assertEquals(341.0, s.drivers().get(1).points());
        assertEquals(5, s.drivers().get(1).wins());
        assertEquals("RUS", s.drivers().get(2).code());
        assertEquals(294.0, s.drivers().get(2).points());
        assertEquals("NOR", s.drivers().get(3).code());
        assertEquals(284.0, s.drivers().get(3).points());
        assertEquals("HAM", s.drivers().get(4).code());
        assertEquals(283.0, s.drivers().get(4).points());
    }

    @Test
    void constructorStandingsMercedes736With13WinsElevenTeams() {
        F1Data.ConstructorStandingsList s = F1Data.parseConstructorStandings(
                TestUtil.snapshot("constructor-standings-2026.json"));
        assertEquals(11, s.constructors().size());
        F1Data.ConstructorStanding first = s.constructors().get(0);
        assertEquals("Mercedes", first.name());
        assertEquals(736.0, first.points());
        assertEquals(13, first.wins());
        assertEquals("Ferrari", s.constructors().get(1).name());
        assertEquals(545.0, s.constructors().get(1).points());
        assertEquals(2, s.constructors().get(1).wins());
        assertEquals("Red Bull", s.constructors().get(2).name());
        assertEquals(485.0, s.constructors().get(2).points());
        assertEquals("McLaren", s.constructors().get(3).name());
        assertEquals(484.0, s.constructors().get(3).points());
    }

    @Test
    void calendarHas23RacesWithCorrectFirstAndLast() {
        List<F1Data.Race> races = F1Data.parseCalendar(TestUtil.snapshot("calendar-2026.json"));
        assertEquals(23, races.size());
        F1Data.Race first = races.get(0);
        assertEquals(1, first.round());
        assertEquals("Australian Grand Prix", first.raceName());
        assertEquals("2026-03-08", first.date());
        assertEquals("Melbourne", first.locality());
        assertEquals("Australia", first.country());
        F1Data.Race last = races.get(22);
        assertEquals(23, last.round());
        assertEquals("Abu Dhabi Grand Prix", last.raceName());
        assertEquals("2026-12-06", last.date());
        assertEquals("Abu Dhabi", last.locality());
    }

    @Test
    void calendarKeepsSourceRaceNameForRound16() {
        List<F1Data.Race> races = F1Data.parseCalendar(TestUtil.snapshot("calendar-2026.json"));
        F1Data.Race r16 = races.get(15);
        assertEquals(16, r16.round());
        // The API really does call it this; PitWall displays it faithfully.
        assertEquals("Bahrain Grand Prix in Malaysia", r16.raceName());
        assertEquals("Kuala Lumpur", r16.locality());
        assertEquals("2026-10-04", r16.date());
    }

    @Test
    void abuDhabiResultsVerstappenWinsWithFastestLap() {
        List<F1Data.RaceResult> results = F1Data.parseResults(
                TestUtil.snapshot("results-round23-abu-dhabi.json"));
        assertEquals(22, results.size());
        F1Data.RaceResult winner = results.get(0);
        assertEquals("max_verstappen", winner.driverId());
        assertEquals("VER", winner.code());
        assertEquals(1, winner.position());
        assertEquals(25.0, winner.points());
        assertEquals("1:27:36.635", winner.time());
        assertEquals("Finished", winner.status());
        assertEquals(Integer.valueOf(1), winner.fastestLapRank());
        assertEquals("1:27.335", winner.fastestLapTime());
        assertEquals("PIA", results.get(1).code());
        assertEquals("+1.672", results.get(1).time());
        assertEquals("ANT", results.get(2).code());
        assertEquals("+2.315", results.get(2).time());
        assertEquals(15.0, results.get(2).points());
    }

    @Test
    void abuDhabiResultsIncludeRetirements() {
        List<F1Data.RaceResult> results = F1Data.parseResults(
                TestUtil.snapshot("results-round23-abu-dhabi.json"));
        F1Data.RaceResult retired = results.stream()
                .filter(r -> r.code().equals("BOR")).findFirst().orElseThrow();
        assertEquals("Retired", retired.status());
        assertEquals(0.0, retired.points());
    }

    @Test
    void abuDhabiQualifyingHadjarOnPoleVerstappenFourth() {
        List<F1Data.QualiResult> quali = F1Data.parseQualifying(
                TestUtil.snapshot("qualifying-round23-abu-dhabi.json"));
        assertEquals(22, quali.size());
        F1Data.QualiResult pole = quali.get(0);
        assertEquals("HAD", pole.code());
        assertEquals("1:23.956", pole.q3());
        assertEquals("1:23.956", pole.best());
        assertEquals("ANT", quali.get(1).code());
        assertEquals("1:24.073", quali.get(1).q3());
        F1Data.QualiResult ver = quali.stream()
                .filter(q -> q.code().equals("VER")).findFirst().orElseThrow();
        assertEquals(4, ver.position());
        assertEquals("1:24.164", ver.q3());
    }

    @Test
    void roundOneStandingsRussellLeadsAntonelliSecond() {
        F1Data.StandingsList s = F1Data.parseDriverStandings(
                TestUtil.snapshot("driver-standings-round1.json"));
        assertEquals(1, s.round());
        assertEquals(22, s.drivers().size());
        assertEquals("RUS", s.drivers().get(0).code());
        assertEquals(25.0, s.drivers().get(0).points());
        assertEquals("ANT", s.drivers().get(1).code());
        assertEquals(18.0, s.drivers().get(1).points());
        assertEquals("LEC", s.drivers().get(2).code());
        assertEquals(15.0, s.drivers().get(2).points());
    }

    @Test
    void roundOneStandingsHandlesMissingPositionKey() {
        // Stroll has no "position" key in the round-1 snapshot (positionText "-").
        F1Data.StandingsList s = F1Data.parseDriverStandings(
                TestUtil.snapshot("driver-standings-round1.json"));
        F1Data.DriverStanding stroll = s.drivers().stream()
                .filter(d -> d.driverId().equals("stroll")).findFirst().orElseThrow();
        assertEquals(0.0, stroll.points());
        assertTrue(stroll.position() >= 1 && stroll.position() <= 22);
    }

    @Test
    void roundTwelveStandingsAntonelli242() {
        F1Data.StandingsList s = F1Data.parseDriverStandings(
                TestUtil.snapshot("driver-standings-round12.json"));
        assertEquals(12, s.round());
        assertEquals("ANT", s.drivers().get(0).code());
        assertEquals(242.0, s.drivers().get(0).points());
        assertEquals("RUS", s.drivers().get(1).code());
        assertEquals(183.0, s.drivers().get(1).points());
        assertEquals("HAM", s.drivers().get(2).code());
        assertEquals(183.0, s.drivers().get(2).points());
    }

    @Test
    void antonelliSeasonResultsHave23Races() {
        List<F1Data.DriverSeasonResult> results = F1Data.parseDriverResults(
                TestUtil.snapshot("driver-antonelli-results-2026.json"));
        assertEquals(23, results.size());
        F1Data.DriverSeasonResult r1 = results.get(0);
        assertEquals(1, r1.round());
        assertEquals("Australian Grand Prix", r1.raceName());
        assertEquals(2, r1.position());
        assertEquals(18.0, r1.points());
        assertFalse(r1.sprint());
        assertEquals("Abu Dhabi Grand Prix", results.get(22).raceName());
        assertEquals(3, results.get(22).position());
        assertEquals(15.0, results.get(22).points());
    }

    @Test
    void antonelliSprintResultsTotal31Points() {
        List<F1Data.DriverSeasonResult> sprints = F1Data.parseDriverSprintResults(
                TestUtil.snapshot("driver-antonelli-sprint-2026.json"));
        assertEquals(6, sprints.size());
        assertTrue(sprints.stream().allMatch(F1Data.DriverSeasonResult::sprint));
        double total = sprints.stream().mapToDouble(F1Data.DriverSeasonResult::points).sum();
        assertEquals(31.0, total);
        assertEquals(2, sprints.get(0).round());
        assertEquals(8.0, sprints.get(3).points()); // British GP sprint win
    }

    @Test
    void nextRaceIsEmptyFor2027() {
        F1Data.NextRace next = F1Data.parseNext(TestUtil.snapshot("next-2027-empty.json"));
        assertEquals(2027, next.season());
        assertEquals(1, next.round());
        assertFalse(next.hasRaces());
        assertTrue(next.races().isEmpty());
    }
}
