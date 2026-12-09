package dev.lumenmc.styled;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DataConfigTest {
    @Test
    void nicknamesAndSidebarChoiceSurviveARestart(@TempDir Path dir) {
        Path f = dir.resolve("data.json");
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        Data d = Data.open(f);
        d.setNick(a, "&cAlpha");
        d.setSidebar(b, false);
        Data again = Data.open(f);
        assertEquals("&cAlpha", again.nick(a));
        assertNull(again.nick(b));
        assertFalse(again.sidebarOn(b, true));
        assertTrue(again.sidebarOn(a, true));
        again.setNick(a, null);
        assertNull(Data.open(f).nick(a));
    }

    @Test
    void brokenDataFileGivesAnEmptyStore(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("data.json");
        Files.writeString(f, "{not json");
        assertNull(Data.open(f).nick(UUID.randomUUID()));
    }

    @Test
    void configFillsMissingKeysAndFixesBadValues() {
        Config c = Config.fromJson("{\"nick\":{\"maxLength\":500,\"minLength\":0},\"tab\":{\"updateTicks\":1},\"timeFormat\":\"{{bad\",\"timeZone\":\"Nope/Nowhere\",\"sidebar\":null}");
        assertEquals(32, c.nick.maxLength);
        assertEquals(1, c.nick.minLength);
        assertEquals(5, c.tab.updateTicks);
        assertEquals("HH:mm", c.timeFormat);
        assertEquals("", c.timeZone);
        assertNotNull(c.sidebar);
        assertTrue(c.chat.enabled);
        assertFalse(c.sidebar.lines.isEmpty());
    }

    @Test
    void sidebarIsCappedAtFifteenLines() {
        StringBuilder sb = new StringBuilder("{\"sidebar\":{\"lines\":[");
        for (int i = 0; i < 20; i++) sb.append(i == 0 ? "" : ",").append("\"l").append(i).append("\"");
        sb.append("]}}");
        assertEquals(15, Config.fromJson(sb.toString()).sidebar.lines.size());
    }

    @Test
    void tpsIsCappedAtTwenty() {
        assertEquals(20.0, Placeholders.tps(12.0));
        assertEquals(10.0, Placeholders.tps(100.0), 0.001);
    }

    @Test
    void brokenDataFileIsKeptAsACopy(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("data.json");
        Files.writeString(f, "{not json");
        Data d = Data.open(f);
        d.setNick(UUID.randomUUID(), "x");
        assertEquals("{not json", Files.readString(dir.resolve("data.json.broken")));
    }

    @Test
    void badEntriesInTheDataFileAreSkippedNotFatal(@TempDir Path dir) throws Exception {
        UUID ok = UUID.randomUUID();
        Path f = dir.resolve("data.json");
        Files.writeString(f, "{\"nicks\":{\"not-a-uuid\":\"x\",\"" + ok + "\":\"Fine\",\"" + UUID.randomUUID() + "\":null},"
                + "\"sidebar\":{\"" + ok + "\":null}}");
        Data d = Data.open(f);
        assertEquals(1, d.allNicks().size());
        assertTrue(d.sidebarOn(ok, true));
    }

    @Test
    void brokenConfigIsNeverOverwritten(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("lumenstyled.json");
        Files.writeString(f, "{\"chat\": {\"format\": \"my precious format\",");
        Config c = Config.load(f);
        assertTrue(c.chat.enabled);
        assertEquals("{\"chat\": {\"format\": \"my precious format\",", Files.readString(f));
        assertTrue(Files.exists(dir.resolve("lumenstyled.json.broken")));
        assertThrows(Exception.class, () -> Config.parse(f));
    }

    @org.junit.jupiter.api.Test
    void dimensionNamesAreSpanishByDefaultAndConfigurable() {
        Config d = Config.fromJson("{}");
        assertEquals("Superficie", Placeholders.dimensionName(d, "overworld"));
        assertEquals("End", Placeholders.dimensionName(d, "the_end"));
        assertEquals("mi_dim", Placeholders.dimensionName(d, "mi_dim"));
        Config c = Config.fromJson("{\"dimensionNames\":{\"overworld\":\"Arriba\",\"the_end\":null}}");
        assertEquals("Arriba", Placeholders.dimensionName(c, "overworld"));
        assertEquals("the_end", Placeholders.dimensionName(c, "the_end"));
        assertTrue(d.tab.header.contains("jugadores") && d.tab.footer.contains("Tu ping"));
    }
}
