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
}
