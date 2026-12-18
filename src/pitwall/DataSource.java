package pitwall;

import java.util.List;

/** A source of F1 data: the live Jolpica API, or saved snapshots on disk. */
public interface DataSource {

    F1Data.StandingsList driverStandings() throws F1Client.F1Exception;

    F1Data.StandingsList driverStandings(int round) throws F1Client.F1Exception;

    F1Data.ConstructorStandingsList constructorStandings() throws F1Client.F1Exception;

    List<F1Data.Race> calendar() throws F1Client.F1Exception;

    List<F1Data.RaceResult> results(int round) throws F1Client.F1Exception;

    List<F1Data.QualiResult> qualifying(int round) throws F1Client.F1Exception;

    List<F1Data.DriverSeasonResult> driverResults(String driverId) throws F1Client.F1Exception;

    List<F1Data.DriverSeasonResult> driverSprintResults(String driverId) throws F1Client.F1Exception;

    F1Data.NextRace next() throws F1Client.F1Exception;
}
