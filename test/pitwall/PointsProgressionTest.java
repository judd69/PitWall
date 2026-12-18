package pitwall;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Points progression: race + sprint points accumulated per round. */
class PointsProgressionTest {

    private static final String[] TOP5 = {
            "antonelli", "max_verstappen", "russell", "norris", "hamilton"};

    private List<F1Data.DriverSeasonResult> races(String driverId) {
        return F1Data.parseDriverResults(
                TestUtil.snapshot("driver-" + driverId + "-results-2026.json"));
    }

    private List<F1Data.DriverSeasonResult> sprints(String driverId) {
        return F1Data.parseDriverSprintResults(
                TestUtil.snapshot("driver-" + driverId + "-sprint-2026.json"));
    }

    @Test
    void antonelliCumulativeMatchesVerifiedCheckpoints() {
        double[] cum = PointsProgression.cumulative(races("antonelli"), sprints("antonelli"), 23);
        assertEquals(23, cum.length);
        assertEquals(18.0, cum[0]);  // R1: P2, 18 pts
        // R2: win 25 + sprint P5 4 = 29 -> 47; R3: win 25 -> 72;
        // R4: win 25 + sprint P6 3 = 28 -> 100.
        assertEquals(47.0, cum[1]);
        assertEquals(72.0, cum[2]);
        assertEquals(100.0, cum[3]);
        assertEquals(442.0, cum[22]); // final: 411 race + 31 sprint
    }

    @Test
    void topFiveFinalTotalsMatchStandings() {
        Map<String, Double> expected = Map.of(
                "antonelli", 442.0,
                "max_verstappen", 341.0,
                "russell", 294.0,
                "norris", 284.0,
                "hamilton", 283.0);
        for (String driverId : TOP5) {
            double[] cum = PointsProgression.cumulative(races(driverId), sprints(driverId), 23);
            assertEquals(expected.get(driverId), cum[22],
                    "final total for " + driverId);
        }
    }

    @Test
    void progressionIsNonDecreasing() {
        for (String driverId : TOP5) {
            double[] cum = PointsProgression.cumulative(races(driverId), sprints(driverId), 23);
            for (int i = 1; i < cum.length; i++) {
                assertTrue(cum[i] >= cum[i - 1], driverId + " round " + (i + 1));
            }
        }
    }

    @Test
    void racePointsAloneFallShortOfStandingsTotal() {
        // Antonelli's 23 Grand Prix results sum to 411, not 442 — the
        // remaining 31 points come from sprints. This is why the chart
        // merges sprint results instead of using race results alone.
        double raceTotal = races("antonelli").stream()
                .mapToDouble(F1Data.DriverSeasonResult::points).sum();
        assertEquals(411.0, raceTotal);
    }

    @Test
    void forDriversBuildsSeriesForTopFive() {
        Map<String, List<F1Data.DriverSeasonResult>> raceByCode = new LinkedHashMap<>();
        Map<String, List<F1Data.DriverSeasonResult>> sprintByCode = new LinkedHashMap<>();
        for (String driverId : TOP5) {
            raceByCode.put(driverId, races(driverId));
            sprintByCode.put(driverId, sprints(driverId));
        }
        Map<String, double[]> series = PointsProgression.forDrivers(raceByCode, sprintByCode, 23);
        assertEquals(5, series.size());
        assertEquals(442.0, series.get("antonelli")[22]);
        assertEquals(341.0, series.get("max_verstappen")[22]);
    }

    @Test
    void sparklineHasOneCharPerRoundAndEndsFull() {
        double[] cum = PointsProgression.cumulative(races("antonelli"), sprints("antonelli"), 23);
        String spark = PointsProgression.sparkline(cum);
        assertEquals(23, spark.length());
        assertEquals('█', spark.charAt(22));
    }

    @Test
    void chartTextContainsAllDriversAndTotals() {
        Map<String, double[]> series = new LinkedHashMap<>();
        series.put("ANT 442", PointsProgression.cumulative(races("antonelli"), sprints("antonelli"), 23));
        series.put("VER 341", PointsProgression.cumulative(races("max_verstappen"), sprints("max_verstappen"), 23));
        String text = PointsProgression.chart(series, 23);
        assertTrue(text.contains("ANT 442"));
        assertTrue(text.contains("VER 341"));
        assertTrue(text.contains("442"));
        assertTrue(text.contains("rounds 1-23"));
    }

    @Test
    void atRoundsPicksCumulativeValues() {
        double[] cum = PointsProgression.cumulative(races("antonelli"), sprints("antonelli"), 23);
        List<Double> at = PointsProgression.atRounds(cum, 1, 12, 23);
        assertEquals(List.of(18.0, 242.0, 442.0), at);
    }
}
