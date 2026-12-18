package pitwall;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Position-change computation between two standings snapshots. */
class PositionChangeTest {

    private List<F1Data.DriverStanding> round1() {
        return F1Data.parseDriverStandings(TestUtil.snapshot("driver-standings-round1.json")).drivers();
    }

    private List<F1Data.DriverStanding> round12() {
        return F1Data.parseDriverStandings(TestUtil.snapshot("driver-standings-round12.json")).drivers();
    }

    @Test
    void antonelliGainedOnePlaceFromRound1ToRound12() {
        Map<String, String> changes = F1Data.positionChanges(round12(), round1());
        assertEquals("▲1", changes.get("antonelli"));
    }

    @Test
    void russellLostOnePlaceFromRound1ToRound12() {
        Map<String, String> changes = F1Data.positionChanges(round12(), round1());
        assertEquals("▼1", changes.get("russell"));
    }

    @Test
    void hamiltonGainedOnePlaceFromRound1ToRound12() {
        Map<String, String> changes = F1Data.positionChanges(round12(), round1());
        assertEquals("▲1", changes.get("hamilton"));
    }

    @Test
    void verstappenUnchangedFromRound1ToRound12() {
        Map<String, String> changes = F1Data.positionChanges(round12(), round1());
        assertEquals("–", changes.get("max_verstappen"));
    }

    @Test
    void newDriverIsMarkedNew() {
        // Tsunoda appears in the round-12 standings but not in round 1.
        Map<String, String> changes = F1Data.positionChanges(round12(), round1());
        assertEquals("NEW", changes.get("tsunoda"));
    }

    @Test
    void identicalListsProduceNoMovement() {
        Map<String, String> changes = F1Data.positionChanges(round1(), round1());
        assertEquals("–", changes.get("russell"));
        assertEquals("–", changes.get("antonelli"));
    }
}
