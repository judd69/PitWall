package pitwall;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Championship points progression: cumulative points per round for a set
 * of drivers, built from their per-driver season results. Grand Prix
 * points and sprint points are both included — a driver's season results
 * alone sum short of the standings total (e.g. Antonelli: 411 race points
 * + 31 sprint points = 442), so the sprint file is merged in per round.
 */
public final class PointsProgression {

    private PointsProgression() {
    }

    /** Cumulative points after each round (index 0 = round 1), for one driver. */
    public static double[] cumulative(List<F1Data.DriverSeasonResult> raceResults,
                                      List<F1Data.DriverSeasonResult> sprintResults,
                                      int rounds) {
        double[] perRound = new double[rounds + 1]; // 1-based
        for (F1Data.DriverSeasonResult r : raceResults) {
            if (r.round() >= 1 && r.round() <= rounds) {
                perRound[r.round()] += r.points();
            }
        }
        for (F1Data.DriverSeasonResult r : sprintResults) {
            if (r.round() >= 1 && r.round() <= rounds) {
                perRound[r.round()] += r.points();
            }
        }
        double[] out = new double[rounds];
        double running = 0;
        for (int i = 1; i <= rounds; i++) {
            running += perRound[i];
            out[i - 1] = running;
        }
        return out;
    }

    /** Cumulative points per round for each driver, keyed by driver code. */
    public static Map<String, double[]> forDrivers(
            Map<String, List<F1Data.DriverSeasonResult>> raceByCode,
            Map<String, List<F1Data.DriverSeasonResult>> sprintByCode,
            int rounds) {
        Map<String, double[]> out = new LinkedHashMap<>();
        for (Map.Entry<String, List<F1Data.DriverSeasonResult>> e : raceByCode.entrySet()) {
            List<F1Data.DriverSeasonResult> sprints = sprintByCode.getOrDefault(e.getKey(), List.of());
            out.put(e.getKey(), cumulative(e.getValue(), sprints, rounds));
        }
        return out;
    }

    private static final char[] BLOCKS = {' ', '▁', '▂', '▃', '▄', '▅', '▆', '▇', '█'};

    /** One-line sparkline of a cumulative series, scaled to its own maximum. */
    public static String sparkline(double[] values) {
        double max = 0;
        for (double v : values) {
            max = Math.max(max, v);
        }
        return sparkline(values, max);
    }

    /** One-line sparkline of a series, scaled to the given maximum. */
    public static String sparkline(double[] values, double max) {
        if (values.length == 0) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (double v : values) {
            int level = max == 0 ? 0 : (int) Math.round(v / max * (BLOCKS.length - 1));
            out.append(BLOCKS[level]);
        }
        return out.toString();
    }

    /**
     * A small ASCII chart: one sparkline row per driver plus a round ruler.
     * All series share one scale — the largest final total — so the gap
     * between drivers is visible, not normalised away. {@code series} maps
     * a label (e.g. "ANT 442") to its cumulative points.
     */
    public static String chart(Map<String, double[]> series, int rounds) {
        int labelWidth = 0;
        double globalMax = 0;
        for (Map.Entry<String, double[]> e : series.entrySet()) {
            labelWidth = Math.max(labelWidth, e.getKey().length());
            if (e.getValue().length > 0) {
                globalMax = Math.max(globalMax, e.getValue()[e.getValue().length - 1]);
            }
        }
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, double[]> e : series.entrySet()) {
            double[] values = e.getValue();
            double total = values.length == 0 ? 0 : values[values.length - 1];
            out.append(String.format("%-" + labelWidth + "s  %s  %.0f%n",
                    e.getKey(), sparkline(values, globalMax), total));
        }
        StringBuilder ruler = new StringBuilder(" ".repeat(labelWidth + 2));
        for (int r = 1; r <= rounds; r++) {
            ruler.append(r % 5 == 0 ? '|' : '·');
        }
        out.append(ruler).append('\n');
        out.append(" ".repeat(labelWidth + 2))
                .append("rounds 1-").append(rounds).append(" (tick every 5 rounds)\n");
        return out.toString();
    }

    /** Cumulative points after each of the given rounds, for one driver. */
    public static List<Double> atRounds(double[] cumulative, int... rounds) {
        List<Double> out = new ArrayList<>();
        for (int r : rounds) {
            out.add(cumulative[r - 1]);
        }
        return out;
    }
}
