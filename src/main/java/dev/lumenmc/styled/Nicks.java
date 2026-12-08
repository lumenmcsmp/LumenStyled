package dev.lumenmc.styled;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;

/** Nicknames: lookup, the display-name hook used by the mixins, and the checks done when one is set. */
public final class Nicks {
    private Nicks() {}

    /** The nickname as saved (with codes), or null. */
    public static String raw(UUID id) {
        if (!Config.get().nick.enabled) return null;
        return Data.get().nick(id);
    }

    /** The nickname rendered with its colors, or null when the player has none. */
    public static Component nickComponent(ServerPlayer p) {
        String raw = raw(p.getUUID());
        return raw == null ? null : Text.render(raw, null);
    }

    /** Called from Player.getDisplayName: the vanilla name with the nickname's text instead, keeping hover, click and team color. */
    public static Component applyToDisplayName(ServerPlayer p, Component original) {
        Component nick = nickComponent(p);
        if (nick == null) return original;
        return Component.empty().withStyle(original.getStyle()).append(nick);
    }

    /** Result of a set attempt: null error = done. */
    public record Result(String errorKey, Object arg) {
        public boolean ok() {
            return errorKey == null;
        }
    }

    /** Validates and saves a nickname for target. colorsAllowed is decided by the caller from permissions. */
    public static Result set(MinecraftServer server, ServerPlayer target, String raw, boolean colorsAllowed) {
        Config.Nick c = Config.get().nick;
        if (!c.enabled) return new Result("lumenstyled.nick.disabled", null);
        NickRules.Error e = NickRules.check(raw, c.minLength, c.maxLength, colorsAllowed);
        if (e != null) return new Result(e.key(), e.arg() < 0 ? null : e.arg());
        String clean = raw.trim();
        if (c.unique && taken(server, target, Text.strip(clean).trim())) return new Result("lumenstyled.nick.taken", null);
        Data.get().setNick(target.getUUID(), clean);
        Tab.refreshNames(server);
        return new Result(null, null);
    }

    public static void reset(MinecraftServer server, ServerPlayer target) {
        Data.get().setNick(target.getUUID(), null);
        Tab.refreshNames(server);
    }

    private static boolean taken(MinecraftServer server, ServerPlayer target, String visible) {
        for (Map.Entry<UUID, String> e : Data.get().allNicks().entrySet()) {
            if (e.getKey().equals(target.getUUID())) continue;
            if (Text.strip(e.getValue()).trim().equalsIgnoreCase(visible)) return true;
        }
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other != target && other.getGameProfile().name().equalsIgnoreCase(visible)) return true;
        }
        return false;
    }
}
