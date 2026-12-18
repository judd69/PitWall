package pitwall;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JsonTest {

    @Test
    void parsesRealDriverStandingsSnapshot() {
        Object parsed = Json.parse(TestUtil.snapshot("driver-standings-2026.json"));
        Map<String, Object> mr = Json.obj(Json.field(Json.obj(parsed), "MRData"));
        assertEquals("25", Json.strOrNum(Json.field(mr, "total")));
        Map<String, Object> table = Json.obj(Json.field(mr, "StandingsTable"));
        assertEquals("2026", Json.strOrNum(Json.field(table, "season")));
    }

    @Test
    void parsesRealCalendarSnapshot() {
        Object parsed = Json.parse(TestUtil.snapshot("calendar-2026.json"));
        Map<String, Object> mr = Json.obj(Json.field(Json.obj(parsed), "MRData"));
        assertEquals("23", Json.strOrNum(Json.field(mr, "total")));
    }

    @Test
    void parsesObjectsArraysStringsNumbersBooleansNull() {
        Object parsed = Json.parse(
                "{\"a\":[1,2.5,\"x\",true,false,null],\"b\":{\"c\":\"d\\u00e9\"}}");
        Map<String, Object> obj = Json.obj(parsed);
        List<Object> a = Json.arr(Json.field(obj, "a"));
        assertEquals(6, a.size());
        assertEquals(1.0, Json.num(a.get(0)));
        assertEquals(2.5, Json.num(a.get(1)));
        assertEquals("x", Json.str(a.get(2)));
        assertEquals(Boolean.TRUE, a.get(3));
        assertEquals(Boolean.FALSE, a.get(4));
        assertEquals(null, a.get(5));
        assertEquals("dé", Json.str(Json.field(Json.obj(Json.field(obj, "b")), "c")));
    }

    @Test
    void rejectsTrailingDataAndUnterminatedInput() {
        assertThrows(IllegalArgumentException.class, () -> Json.parse("{} extra"));
        assertThrows(IllegalArgumentException.class, () -> Json.parse("{\"a\":"));
        assertThrows(IllegalArgumentException.class, () -> Json.parse(""));
    }

    @Test
    void missingFieldThrows() {
        Map<String, Object> obj = Json.obj(Json.parse("{\"a\":1}"));
        assertThrows(IllegalArgumentException.class, () -> Json.field(obj, "b"));
    }

    @Test
    void strOrNumAcceptsBothForms() {
        assertEquals("442", Json.strOrNum("442"));
        assertEquals("442", Json.strOrNum(442.0));
        assertEquals("18.5", Json.strOrNum(18.5));
    }

    @Test
    void escapeRoundTripsQuotesAndNewlines() {
        String escaped = Json.escape("say \"hi\"\nbye\\");
        assertTrue(escaped.contains("\\\"hi\\\""));
        assertTrue(escaped.contains("\\n"));
        assertTrue(escaped.contains("\\\\"));
    }
}
