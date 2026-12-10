package dev.lumenmc.styled;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ClockTest {
    @Test
    void clockStartsAtSix() {
        assertEquals("06:00", Placeholders.clock(0));
        assertEquals("12:00", Placeholders.clock(6000));
        assertEquals("18:00", Placeholders.clock(12000));
        assertEquals("00:00", Placeholders.clock(18000));
        assertEquals("05:59", Placeholders.clock(23999));
        assertEquals("06:00", Placeholders.clock(24000));
        assertEquals("07:30", Placeholders.clock(24000 * 5L + 1500));
    }

    @Test
    void dayparts() {
        assertEquals("dawn", Placeholders.daypart(0));
        assertEquals("day", Placeholders.daypart(1000));
        assertEquals("dusk", Placeholders.daypart(12000));
        assertEquals("night", Placeholders.daypart(13000));
        assertEquals("night", Placeholders.daypart(22999));
        assertEquals("dawn", Placeholders.daypart(23000));
    }
}
