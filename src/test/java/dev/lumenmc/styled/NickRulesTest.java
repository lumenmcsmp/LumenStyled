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

    @Test
    void invisibleAndLookalikeCharactersAreRejected() {
        assertEquals("lumenstyled.nick.invalid", NickRules.check("\u200b\u200b\u200b", 2, 16, true).key(), "zero width only");
        assertEquals("lumenstyled.nick.invalid", NickRules.check("Notch\u200b", 2, 16, true).key(), "zero width suffix");
        assertEquals("lumenstyled.nick.invalid", NickRules.check("ab\u202ecd", 2, 16, true).key(), "right-to-left override");
        assertEquals("lumenstyled.nick.invalid", NickRules.check("a\u00a0b", 2, 16, true).key(), "no-break space");
        assertNull(NickRules.check("Lei the Great", 2, 16, false));
        assertNull(NickRules.check("Ñandú \uD83D\uDE00", 2, 16, false));
    }

    @Test
    void normalizeMakesLookalikesEqual() {
        assertEquals(NickRules.normalize("Notch"), NickRules.normalize("N o t c h"));
        assertEquals(NickRules.normalize("Notch"), NickRules.normalize("\uFF2E\uFF4F\uFF54\uFF43\uFF48"), "fullwidth letters");
        assertEquals(NickRules.normalize("Notch"), NickRules.normalize("nOtCh\u200b"));
        assertNotEquals(NickRules.normalize("Notch"), NickRules.normalize("Notche"));
    }

    @Test
    void userCacheIsReadFromTheFileWithoutAnyNetwork(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        java.util.UUID id = java.util.UUID.randomUUID();
        java.nio.file.Path f = dir.resolve("usercache.json");
        java.nio.file.Files.writeString(f, "[{\"name\":\"Notch\",\"uuid\":\"" + id + "\",\"expiresOn\":\"2030-01-01 00:00:00 +0000\"}, {\"bad\":1}]");
        assertEquals(id, Nicks.userCacheOwner(f, NickRules.normalize("n o t c h")));
        assertNull(Nicks.userCacheOwner(f, "nobody"));
        assertNull(Nicks.userCacheOwner(dir.resolve("missing.json"), "notch"));
        java.nio.file.Files.writeString(f, "garbage");
        assertNull(Nicks.userCacheOwner(f, "notch"));
    }
}
