package dev.lumenmc.styled;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LangTest {
    @Test
    void spanishVariantsGetSpanishAndEverythingElseEnglish() {
        assertEquals("es_ar", Lang.fileFor("es_ar"));
        assertEquals("es_ar", Lang.fileFor("ES_MX"));
        assertEquals("en_us", Lang.fileFor("en_gb"));
        assertEquals("en_us", Lang.fileFor(null));
    }

    @Test
    void bothLangFilesHaveTheSameKeysAndPlaceholders() {
        var en = Lang.load("en_us");
        var es = Lang.load("es_ar");
        assertFalse(en.isEmpty());
        assertEquals(en.keySet(), es.keySet());
        for (String k : en.keySet()) {
            assertEquals(en.get(k).contains("%1$s"), es.get(k).contains("%1$s"), "placeholder 1 in " + k);
            assertEquals(en.get(k).contains("%2$s"), es.get(k).contains("%2$s"), "placeholder 2 in " + k);
        }
    }

    @Test
    void messagesAreFormattedInTheClientLanguage() {
        assertEquals("Nickname removed", Lang.tr("en_us", "lumenstyled.nick.reset"));
        assertEquals("Apodo eliminado", Lang.tr("es_ar", "lumenstyled.nick.reset"));
        assertEquals("That nickname is too long (max 16 characters)", Lang.tr("en_us", "lumenstyled.nick.too_long", 16));
    }

    @Test
    void componentGoesWhereTheLanguagePutsIt() {
        var nick = net.minecraft.network.chat.Component.literal("Al");
        assertEquals("Your nickname is Al. Use /lumen nick reset to remove it", Lang.trWith("en_us", "lumenstyled.nick.current", nick).getString());
        assertEquals("Tu apodo es Al. Usá /lumen nick reset para sacarlo", Lang.trWith("es_ar", "lumenstyled.nick.current", nick).getString());
        assertEquals("Bob's nickname is now Al", Lang.trWith("en_us", "lumenstyled.nick.admin_set", nick, "Bob").getString());
        assertEquals("El apodo de Bob ahora es Al", Lang.trWith("es_ar", "lumenstyled.nick.admin_set", nick, "Bob").getString());
    }
}
