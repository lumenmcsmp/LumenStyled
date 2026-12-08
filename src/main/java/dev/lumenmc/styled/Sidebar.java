package dev.lumenmc.styled;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.BlankFormat;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundResetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Sidebar shown to one player at a time. It is a private objective that only exists in the packets sent to that player (the server's own
 * scoreboard is never touched), so every player can have different lines and nothing is saved in the world.
 */
public final class Sidebar {
    private Sidebar() {}

    static final String OBJECTIVE = "lumenstyled";
    private static final Scoreboard DUMMY = new Scoreboard();
    private static final Map<UUID, State> STATES = new HashMap<>();

    private static final class State {
        Objective objective;
        Component title;
        List<Component> lines = new ArrayList<>();
        boolean shown;
    }

    public static Consumer<Packet<?>> sinkOf(ServerPlayer p) {
        return packet -> p.connection.send(packet);
    }

    public static void tick(MinecraftServer server) {
        Config.Sidebar s = Config.get().sidebar;
        if (server.getTickCount() % s.updateTicks != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) update(server, p, sinkOf(p));
    }

    public static boolean wanted(ServerPlayer p) {
        Config.Sidebar s = Config.get().sidebar;
        return s.enabled && Data.get().sidebarOn(p.getUUID(), s.defaultOn);
    }

    /** The lines this player would see now, top to bottom. */
    public static List<Component> render(MinecraftServer server, ServerPlayer p) {
        List<Component> out = new ArrayList<>();
        for (String line : Config.get().sidebar.lines) out.add(Text.render(line, Placeholders.of(server, p)));
        return out;
    }

    /** Brings the player's screen in line with what it should show: shows, updates only what changed, or hides. */
    public static void update(MinecraftServer server, ServerPlayer p, Consumer<Packet<?>> sink) {
        State st = STATES.computeIfAbsent(p.getUUID(), k -> new State());
        if (!wanted(p)) {
            hide(st, sink);
            return;
        }
        Component title = Text.render(Config.get().sidebar.title, Placeholders.of(server, p));
        List<Component> lines = render(server, p);
        int n = lines.size();
        if (!st.shown) {
            st.objective = new Objective(DUMMY, OBJECTIVE, ObjectiveCriteria.DUMMY, title, ObjectiveCriteria.RenderType.INTEGER, false, BlankFormat.INSTANCE);
            sink.accept(new ClientboundSetObjectivePacket(st.objective, ClientboundSetObjectivePacket.METHOD_ADD));
            sink.accept(new ClientboundSetDisplayObjectivePacket(DisplaySlot.SIDEBAR, st.objective));
            for (int i = 0; i < n; i++) sink.accept(score(i, n, lines.get(i)));
            st.shown = true;
        } else {
            if (!title.equals(st.title)) {
                st.objective.setDisplayName(title);
                sink.accept(new ClientboundSetObjectivePacket(st.objective, ClientboundSetObjectivePacket.METHOD_CHANGE));
            }
            if (n != st.lines.size()) {
                // scores count down from the line count, so a different count renumbers every line
                for (int i = n; i < st.lines.size(); i++) sink.accept(new ClientboundResetScorePacket(owner(i), OBJECTIVE));
                for (int i = 0; i < n; i++) sink.accept(score(i, n, lines.get(i)));
            } else {
                for (int i = 0; i < n; i++) if (!lines.get(i).equals(st.lines.get(i))) sink.accept(score(i, n, lines.get(i)));
            }
        }
        st.title = title;
        st.lines = lines;
    }

    private static void hide(State st, Consumer<Packet<?>> sink) {
        if (!st.shown) return;
        sink.accept(new ClientboundSetObjectivePacket(st.objective, ClientboundSetObjectivePacket.METHOD_REMOVE));
        st.shown = false;
        st.lines = new ArrayList<>();
        st.title = null;
    }

    private static String owner(int i) {
        return "ls" + i;
    }

    private static ClientboundSetScorePacket score(int i, int total, Component line) {
        return new ClientboundSetScorePacket(owner(i), OBJECTIVE, total - i, Optional.of(line), Optional.of(BlankFormat.INSTANCE));
    }

    public static void forget(ServerPlayer p) {
        STATES.remove(p.getUUID());
    }

    /** After a config reload: take the sidebar down everywhere so the next tick draws it from scratch. */
    public static void invalidate(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            State st = STATES.get(p.getUUID());
            if (st != null) hide(st, sinkOf(p));
        }
    }
}
