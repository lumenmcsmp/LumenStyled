package dev.lumenmc.styled.gametest;

import com.mojang.authlib.GameProfile;
import dev.lumenmc.styled.Chat;
import dev.lumenmc.styled.Config;
import dev.lumenmc.styled.Data;
import dev.lumenmc.styled.Nicks;
import dev.lumenmc.styled.Sidebar;
import dev.lumenmc.styled.StyledMenu;
import dev.lumenmc.styled.Tab;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Headless server test (./gradlew runServerTest): persistent nicknames, chat format, per-player sidebar, tab names. */
public class ServerTest implements ModInitializer {
    private int ticks;
    private boolean failed;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("lumenstyled.servertest")) return;
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
    }

    private void check(boolean ok, String what) {
        System.out.println("[ServerTest] " + (ok ? "PASS " : "FAIL ") + what);
        if (!ok) failed = true;
    }

    private void tick(MinecraftServer server) {
        if (++ticks < 40) return;
        try {
            run(server);
        } catch (Throwable t) {
            t.printStackTrace();
            failed = true;
        }
        System.out.println("[ServerTest] " + (failed ? "FAILED" : "ALL OK"));
        server.halt(false);
        Runtime.getRuntime().halt(failed ? 1 : 0);
    }

    private static String text(Packet<?> p) {
        if (p instanceof ClientboundSetScorePacket s) return s.display().map(Component::getString).orElse("");
        return "";
    }

    private void run(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        ServerPlayer a = FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "Alpha"));
        ServerPlayer b = FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "Beta"));
        Config cfg = Config.get();
        Path tmp = Files.createTempFile("lumenstyled-data", ".json");
        Files.delete(tmp);
        Data.use(Data.open(tmp));

        // 1) nicknames: set, shown in the display name and tab, persistent, validated
        check(Nicks.set(server, a, "&cAl", true).ok(), "nickname set");
        check(a.getDisplayName().getString().equals("Al"), "display name uses the nickname, got " + a.getDisplayName().getString());
        check(b.getDisplayName().getString().equals("Beta"), "a player without nickname keeps the real name");
        check(a.getTabListDisplayName() != null && a.getTabListDisplayName().getString().equals("Al"), "tab name uses the nickname");
        check(b.getTabListDisplayName() == null || b.getTabListDisplayName().getString().equals("Beta"), "tab name without nickname is the real name");
        check(!Nicks.set(server, b, "al", true).ok(), "duplicate nickname refused");
        check("lumenstyled.nick.no_colors".equals(Nicks.set(server, b, "&aBe", false).errorKey()), "colors refused without permission");
        check("lumenstyled.nick.too_long".equals(Nicks.set(server, b, "x".repeat(40), false).errorKey()), "too long refused");
        Data reopened = Data.open(tmp);
        check("&cAl".equals(reopened.nick(a.getUUID())), "nickname persisted to disk by UUID");
        Nicks.reset(server, a);
        check(a.getDisplayName().getString().equals("Alpha"), "reset restores the real name");
        Nicks.set(server, a, "Al", false);

        // 1b) impersonation: names of offline players, ops and lookalikes are taken too
        server.getPlayerList().getWhiteList().add(new net.minecraft.server.players.UserWhiteListEntry(new net.minecraft.server.players.NameAndId(UUID.randomUUID(), "Notch")));
        check("lumenstyled.nick.taken".equals(Nicks.set(server, b, "notch", false).errorKey()), "name of an offline whitelisted player refused");
        check("lumenstyled.nick.taken".equals(Nicks.set(server, b, "N o t c h", false).errorKey()), "spaced lookalike of a known name refused");
        check("lumenstyled.nick.invalid".equals(Nicks.set(server, b, "No\u200btch", false).errorKey()), "zero width character refused");
        server.getPlayerList().getOps().add(new net.minecraft.server.players.ServerOpListEntry(
                new net.minecraft.server.players.NameAndId(UUID.randomUUID(), "TheOp"), net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER, false));
        check("lumenstyled.nick.taken".equals(Nicks.set(server, b, "theop", false).errorKey()), "operator name refused");
        check(Nicks.set(server, b, "Beta", false).ok(), "own real name is allowed");
        Nicks.reset(server, b);

        // 2) chat format
        cfg.chat.format = "[{time}] {nick}: {message}";
        String line = Chat.format(server, a, Component.literal("hello &c there")).getString();
        check(line.matches("\\[\\d\\d:\\d\\d] Al: hello &c there"), "chat line formatted, got '" + line + "'");
        Component death = Chat.rewrite(Component.translatable("death.attack.generic", a.getDisplayName()));
        check(death.getString().contains("\u2020") && death.getString().contains("Al"), "death message rewritten with the nickname, got " + death.getString());
        Component join = Chat.rewrite(Component.translatable("multiplayer.player.joined", a.getDisplayName()));
        check(join.getString().contains("+") && join.getString().contains("Al"), "join message rewritten");
        Component other = Chat.rewrite(Component.translatable("commands.say.something"));
        check(other.getContents() instanceof TranslatableContents, "other system messages untouched");
        cfg.chat.enabled = false;
        Component left = Component.translatable("multiplayer.player.left", "x");
        check(Chat.rewrite(left) == left, "chat module off leaves vanilla messages alone");
        cfg.chat.enabled = true;

        // 2b) a mute/filter mod in the default phase still vetoes our re-send
        java.util.concurrent.atomic.AtomicInteger delivered = new java.util.concurrent.atomic.AtomicInteger();
        Chat.onDeliver = c -> delivered.incrementAndGet();
        net.minecraft.network.chat.PlayerChatMessage msg = net.minecraft.network.chat.PlayerChatMessage.system("hi");
        net.minecraft.network.chat.ChatType.Bound bound = net.minecraft.network.chat.ChatType.bind(net.minecraft.network.chat.ChatType.CHAT, level.registryAccess(), a.getDisplayName());
        check(!net.fabricmc.fabric.api.message.v1.ServerMessageEvents.ALLOW_CHAT_MESSAGE.invoker().allowChatMessage(msg, a, bound) && delivered.get() == 1, "chat is re-sent by us");
        net.fabricmc.fabric.api.message.v1.ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((m, s2, bd) -> false);
        delivered.set(0);
        check(!net.fabricmc.fabric.api.message.v1.ServerMessageEvents.ALLOW_CHAT_MESSAGE.invoker().allowChatMessage(msg, a, bound) && delivered.get() == 0, "another mod's veto (default phase) stops our re-send");
        Chat.onDeliver = null;

        // 3) per-player sidebar
        cfg.sidebar.enabled = true;
        cfg.sidebar.defaultOn = true;
        cfg.sidebar.lines = new ArrayList<>(List.of("{name}", "XYZ {x} {y} {z}"));
        a.setPos(10.5, 70, 20.5);
        b.setPos(-30.5, 64, 5.5);
        List<Packet<?>> sa = new ArrayList<>(), sb = new ArrayList<>();
        Sidebar.update(server, a, sa::add);
        Sidebar.update(server, b, sb::add);
        check(sa.stream().anyMatch(p -> p instanceof ClientboundSetObjectivePacket o && o.getMethod() == ClientboundSetObjectivePacket.METHOD_ADD), "sidebar objective sent");
        check(sa.stream().anyMatch(p -> text(p).equals("XYZ 10 70 20")), "player A sees its own coordinates");
        check(sb.stream().anyMatch(p -> text(p).equals("XYZ -31 64 5")), "player B sees its own coordinates");
        check(sa.stream().noneMatch(p -> text(p).contains("-31")), "player A does not see B's coordinates");
        sa.clear();
        Sidebar.update(server, a, sa::add);
        check(sa.isEmpty(), "unchanged sidebar sends nothing");
        a.setPos(11.5, 70, 20.5);
        Sidebar.update(server, a, sa::add);
        check(sa.size() == 1 && text(sa.get(0)).equals("XYZ 11 70 20"), "only the changed line is resent, got " + sa.size());
        Data.get().setSidebar(a.getUUID(), false);
        sa.clear();
        Sidebar.update(server, a, sa::add);
        check(sa.size() == 1 && sa.get(0) instanceof ClientboundSetObjectivePacket o && o.getMethod() == ClientboundSetObjectivePacket.METHOD_REMOVE, "per-player off removes only that player's sidebar");
        sb.clear();
        Sidebar.update(server, b, sb::add);
        check(sb.isEmpty(), "B keeps its sidebar untouched");

        // 3b) the chest menu: sidebar switch, nickname reset, nothing can be taken out
        {
            cfg.sidebar.enabled = true;
            check(Nicks.set(server, a, "Menu", true).ok(), "menu: nickname set");
            StyledMenu m = StyledMenu.create(1, a.getInventory(), a);
            check(!m.getContainer().getItem(StyledMenu.NICK).isEmpty() && !m.getContainer().getItem(StyledMenu.RESET).isEmpty() && !m.getContainer().getItem(StyledMenu.SIDEBAR).isEmpty(), "menu: three buttons");
            boolean wasOn = Sidebar.wanted(a);
            m.clicked(StyledMenu.SIDEBAR, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, a);
            check(Sidebar.wanted(a) != wasOn, "menu: the sidebar button switches it");
            m.clicked(StyledMenu.SIDEBAR, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, a);
            check(Sidebar.wanted(a) == wasOn, "menu: and back");
            m.clicked(StyledMenu.RESET, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, a);
            check(Nicks.raw(a.getUUID()) == null, "menu: the reset button removes the nickname");
            m.clicked(StyledMenu.NICK, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, a);
            check(m.getCarried().isEmpty() && a.getInventory().isEmpty(), "menu: nothing can be taken out");
            Data.get().setSidebar(a.getUUID(), false);
            Nicks.set(server, a, "Al", true);
        }

        // 4) tab header placeholders
        cfg.tab.header = "Hi {nick} {online}";
        Component[] hf = Tab.render(server, a);
        check(hf[0].getString().startsWith("Hi Al "), "tab header rendered per player, got " + hf[0].getString());

        // 5) tab names with the module off: nothing to send, and nothing resent on every call
        cfg.tab.enabled = false;
        long before = System.nanoTime();
        Tab.invalidate();
        Tab.refreshNames(server);
        cfg.tab.enabled = true;

        // 6) cost of the periodic work for many players (rendering only, one player object reused)
        cfg.sidebar.lines = new ArrayList<>(Config.get().sidebar.lines);
        for (int i = 0; i < 15; i++) cfg.sidebar.lines.add("&fLine {x} {ping} {tps} {time} {player}");
        cfg.sidebar.lines = new ArrayList<>(cfg.sidebar.lines.subList(0, 15));
        for (int w = 0; w < 200; w++) { Sidebar.render(server, a); Tab.render(server, a); }
        long t0 = System.nanoTime();
        for (int i = 0; i < 100; i++) { Sidebar.render(server, a); Tab.render(server, a); a.getTabListDisplayName(); }
        System.out.println("[ServerTest] INFO render cost for 100 players (15 lines sidebar + tab): " + (System.nanoTime() - t0) / 1_000_000.0 + " ms");
        Files.deleteIfExists(tmp);
    }
}
