package dev.lumenmc.styled;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class NickRulesTest {
    @Test
    void goodNicknameIsAccepted() {
        assertNull(NickRules.check("Lei", 2, 16, false));
        assertNull(NickRules.check("  Lei the Great ", 2, 16, false));
    }

    @Test
    void lengthIgnoresColorCodes() {
        assertNull(NickRules.check("&c&lAbcdefghijklmnop", 2, 16, true));
        assertEquals("lumenstyled.nick.too_long", NickRules.check("Abcdefghijklmnopq", 2, 16, false).key());
        assertEquals("lumenstyled.nick.too_short", NickRules.check("A", 2, 16, false).key());
        assertEquals("lumenstyled.nick.too_short", NickRules.check("&cA", 2, 16, true).key());
    }

    @Test
    void colorsNeedPermission() {
        assertEquals("lumenstyled.nick.no_colors", NickRules.check("&cLei", 2, 16, false).key());
        assertNull(NickRules.check("&cLei", 2, 16, true));
    }

    @Test
    void badCharactersAreRejected() {
        assertEquals("lumenstyled.nick.invalid", NickRules.check("Le§i", 2, 16, true).key());
        assertEquals("lumenstyled.nick.invalid", NickRules.check("Le{i}", 2, 16, true).key());
        assertEquals("lumenstyled.nick.invalid", NickRules.check(null, 2, 16, true).key());
    }
}
