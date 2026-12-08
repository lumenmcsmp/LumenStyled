package dev.lumenmc.styled;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Tab list: per-player header and footer, and the name shown for every player. */
public final class Tab {
    private Tab() {}

    private static final Map<UUID, Component[]> HEADERS = new HashMap<>();
    private static final Map<UUID, Component> NAMES = new HashMap<>();
    private static boolean wasEnabled;

    /** The name for the list (Player#getTabListDisplayName hook). null = let the game draw its usual name. */
    public static Component nameFor(ServerPlayer p) {
        Config.Tab t = Config.get().tab;
        if (!t.enabled) return null;
        MinecraftServer server = p.level().getServer();
        Component name = Text.render(t.nameFormat, Placeholders.of(server, p));
        // The client only applies team colors itself when we send no name at all.
        return PlayerTeam.formatNameForTeam(p.getTeam(), name);
    }

    public static void tick(MinecraftServer server) {
        Config.Tab t = Config.get().tab;
        if (!t.enabled) {
            if (wasEnabled) clear(server);
            return;
        }
        if (server.getTickCount() % t.updateTicks != 0) return;
        wasEnabled = true;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) sendHeader(server, p);
        refreshNames(server);
    }

    public static void onJoin(MinecraftServer server, ServerPlayer p) {
        if (Config.get().tab.enabled) {
            wasEnabled = true;
            sendHeader(server, p);
        }
    }

    public static void forget(ServerPlayer p) {
        HEADERS.remove(p.getUUID());
        NAMES.remove(p.getUUID());
    }

    /** Sends the names that changed since the last time (nickname set, ping in the format, ...). */
    public static void refreshNames(MinecraftServer server) {
        List<ServerPlayer> changed = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Component now = p.getTabListDisplayName();
            if (!NAMES.containsKey(p.getUUID()) || !Objects.equals(NAMES.get(p.getUUID()), now)) {
                if (now == null) NAMES.remove(p.getUUID());
                else NAMES.put(p.getUUID(), now);
                changed.add(p);
            }
        }
        if (!changed.isEmpty()) {
            server.getPlayerList().broadcastAll(new ClientboundPlayerInfoUpdatePacket(
                    EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME), changed));
        }
    }

    /** Header and footer as the player would see them now. */
    public static Component[] render(MinecraftServer server, ServerPlayer p) {
        Config.Tab t = Config.get().tab;
        return new Component[]{Text.render(t.header, Placeholders.of(server, p)), Text.render(t.footer, Placeholders.of(server, p))};
    }

    private static void sendHeader(MinecraftServer server, ServerPlayer p) {
        Component[] now = render(server, p);
        Component[] old = HEADERS.get(p.getUUID());
        if (old != null && old[0].equals(now[0]) && old[1].equals(now[1])) return;
        HEADERS.put(p.getUUID(), now);
        p.connection.send(new ClientboundTabListPacket(now[0], now[1]));
    }

    /** The module was switched off by a reload: blank the headers and let names go back to vanilla. */
    private static void clear(MinecraftServer server) {
        wasEnabled = false;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.connection.send(new ClientboundTabListPacket(Component.empty(), Component.empty()));
        }
        HEADERS.clear();
        NAMES.clear();
        server.getPlayerList().broadcastAll(new ClientboundPlayerInfoUpdatePacket(
                EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME), server.getPlayerList().getPlayers()));
    }

    /** After a config reload: forget what was sent so the next tick sends everything again. */
    public static void invalidate() {
        HEADERS.clear();
        NAMES.clear();
    }
}
