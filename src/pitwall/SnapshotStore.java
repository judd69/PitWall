package pitwall;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Replays saved Jolpica API snapshots from a directory, so the CLI and the
 * tests can run fully offline. Snapshot files are verbatim API responses,
 * named after the endpoint they came from, e.g.:
 *
 * <ul>
 *   <li>{@code driver-standings-2026.json} — current driver standings
 *   <li>{@code driver-standings-round12.json} — round 12 driver standings
 *   <li>{@code constructor-standings-2026.json}
 *   <li>{@code calendar-2026.json}
 *   <li>{@code results-round23-abu-dhabi.json}
 *   <li>{@code qualifying-round23-abu-dhabi.json}
 *   <li>{@code driver-antonelli-results-2026.json} / {@code driver-antonelli-sprint-2026.json}
 *   <li>{@code next-2027-empty.json}
 * </ul>
 */
public final class SnapshotStore implements DataSource {

    private final Path dir;

    public SnapshotStore(Path dir) {
        this.dir = dir;
    }

    private String read(String name) throws F1Client.F1Exception {
        Path path = dir.resolve(name);
        try {
            return Files.readString(path);
        } catch (IOException e) {
            throw new F1Client.F1Exception(0,
                    "Cannot read snapshot file " + path + ": " + e.getMessage(), e);
        }
    }

    private String find(String prefix, String suffix) throws F1Client.F1Exception {
        List<Path> found = listSnapshots(prefix, suffix);
        if (found.isEmpty()) {
            throw new F1Client.F1Exception(0,
                    "No " + prefix + "*" + suffix + " snapshot in " + dir);
        }
        return read(found.get(0).getFileName().toString());
    }

    private List<Path> listSnapshots(String prefix, String suffix) throws F1Client.F1Exception {
        try (var stream = Files.list(dir)) {
            return stream
                    .filter(p -> p.getFileName().toString().startsWith(prefix)
                            && p.getFileName().toString().endsWith(suffix))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new F1Client.F1Exception(0,
                    "Cannot list snapshot directory " + dir + ": " + e.getMessage(), e);
        }
    }

    /** All round numbers that have a driver-standings snapshot in this directory. */
    public List<Integer> standingsRounds() throws F1Client.F1Exception {
        Pattern p = Pattern.compile("driver-standings-round(\\d+)\\.json");
        return listSnapshots("driver-standings-round", ".json").stream()
                .map(path -> {
                    Matcher m = p.matcher(path.getFileName().toString());
                    return m.find() ? Integer.parseInt(m.group(1)) : -1;
                })
                .filter(r -> r > 0)
                .sorted()
                .toList();
    }

    @Override
    public F1Data.StandingsList driverStandings() throws F1Client.F1Exception {
        return F1Data.parseDriverStandings(find("driver-standings-2026", ".json"));
    }

    @Override
    public F1Data.StandingsList driverStandings(int round) throws F1Client.F1Exception {
        return F1Data.parseDriverStandings(find("driver-standings-round" + round, ".json"));
    }

    @Override
    public F1Data.ConstructorStandingsList constructorStandings() throws F1Client.F1Exception {
        return F1Data.parseConstructorStandings(find("constructor-standings-2026", ".json"));
    }

    @Override
    public List<F1Data.Race> calendar() throws F1Client.F1Exception {
        return F1Data.parseCalendar(find("calendar-2026", ".json"));
    }

    @Override
    public List<F1Data.RaceResult> results(int round) throws F1Client.F1Exception {
        return F1Data.parseResults(find("results-round" + round + "-", ".json"));
    }

    @Override
    public List<F1Data.QualiResult> qualifying(int round) throws F1Client.F1Exception {
        return F1Data.parseQualifying(find("qualifying-round" + round + "-", ".json"));
    }

    @Override
    public List<F1Data.DriverSeasonResult> driverResults(String driverId) throws F1Client.F1Exception {
        return F1Data.parseDriverResults(find("driver-" + driverId + "-results-2026", ".json"));
    }

    @Override
    public List<F1Data.DriverSeasonResult> driverSprintResults(String driverId) throws F1Client.F1Exception {
        return F1Data.parseDriverSprintResults(find("driver-" + driverId + "-sprint-2026", ".json"));
    }

    @Override
    public F1Data.NextRace next() throws F1Client.F1Exception {
        return F1Data.parseNext(find("next-", ".json"));
    }
}
