package dev.lumenmc.styled;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.junit.jupiter.api.Test;

class TextTest {
    @Test
    void plainTextAndPlaceholders() {
        var c = Text.render("hi {name}!", n -> n.equals("name") ? Component.literal("Lei") : null);
        assertEquals("hi Lei!", c.getString());
    }

    @Test
    void unknownPlaceholderStaysAsWritten() {
        assertEquals("a {nope} b {", Text.render("a {nope} b {", n -> null).getString());
    }

    @Test
    void colorCodesStyleTheTextAfterThem() {
        var c = Text.render("&cred &lbold", null);
        assertEquals("red bold", c.getString());
        Style first = c.getSiblings().get(0).getStyle();
        Style second = c.getSiblings().get(1).getStyle();
        assertNotNull(first.getColor());
        assertEquals(Boolean.TRUE, second.isBold());
        assertNotNull(second.getColor());
    }

    @Test
    void colorCodeResetsFormats() {
        var c = Text.render("&lA&cB", null);
        assertFalse(c.getSiblings().get(1).getStyle().isBold());
    }

    @Test
    void hexColorAndEscapes() {
        var c = Text.render("&#ff8800x && &z", null);
        assertEquals("x & &z", c.getString());
        assertEquals(0xff8800, c.getSiblings().get(0).getStyle().getColor().getValue());
    }

    @Test
    void stripAndHasCodes() {
        assertEquals("Lei", Text.strip("&cL&#00ff00e&li"));
        assertTrue(Text.hasCodes("&cLei"));
        assertFalse(Text.hasCodes("Lei && co"));
        assertEquals("a & b", Text.strip("a && b"));
    }

    @Test
    void placeholderInheritsTheStyleBeforeIt() {
        var c = Text.render("&a{x}", n -> Component.literal("v"));
        assertEquals("v", c.getString());
        assertNotNull(c.getSiblings().get(0).getStyle().getColor());
    }
}
