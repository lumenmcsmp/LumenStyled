package dev.lumenmc.styled;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;

/** /lumen nick, /lumen sidebar and /lumen style (reload, nick). */
public final class Commands {
    private Commands() {}

    private static final PermissionCheck[] LEVELS = {
            net.minecraft.commands.Commands.LEVEL_ALL, net.minecraft.commands.Commands.LEVEL_MODERATORS,
            net.minecraft.commands.Commands.LEVEL_GAMEMASTERS, net.minecraft.commands.Commands.LEVEL_ADMINS,
            net.minecraft.commands.Commands.LEVEL_OWNERS};

    /** Operator level check; 5 or more means nobody. */
    static boolean hasLevel(CommandSourceStack src, int level) {
        return level < LEVELS.length && LEVELS[Math.max(0, level)].check(src.permissions());
    }

    static String lang(CommandSourceStack src) {
        ServerPlayer p = src.getPlayer();
        return p == null ? "en_us" : p.clientInformation().language();
    }

    private static void ok(CommandSourceStack src, String key, Object... args) {
        src.sendSuccess(() -> Component.literal(Lang.tr(lang(src), key, args)), false);
    }

    private static int fail(CommandSourceStack src, String key, Object... args) {
        src.sendFailure(Component.literal(Lang.tr(lang(src), key, args)));
        return 0;
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(net.minecraft.commands.Commands.literal("lumen").then(net.minecraft.commands.Commands.literal("nick")
                .requires(s -> Config.get().nick.enabled && hasLevel(s, Config.get().nick.permissionLevel))
                .executes(ctx -> StyledMenu.open(ctx.getSource().getPlayerOrException()))
                .then(net.minecraft.commands.Commands.literal("show").executes(ctx -> showNick(ctx.getSource())))
                .then(net.minecraft.commands.Commands.literal("reset").executes(ctx -> {
                    CommandSourceStack src = ctx.getSource();
                    ServerPlayer p = src.getPlayerOrException();
                    Nicks.reset(src.getServer(), p);
                    ok(src, "lumenstyled.nick.reset");
                    return 1;
                }))
                .then(net.minecraft.commands.Commands.argument("text", StringArgumentType.greedyString()).executes(ctx -> {
                    CommandSourceStack src = ctx.getSource();
                    ServerPlayer p = src.getPlayerOrException();
                    return setNick(src, p, StringArgumentType.getString(ctx, "text"), false);
                }))));

        d.register(net.minecraft.commands.Commands.literal("lumen").then(net.minecraft.commands.Commands.literal("sidebar")
                .requires(s -> Config.get().sidebar.enabled)
                .executes(ctx -> StyledMenu.open(ctx.getSource().getPlayerOrException()))
                .then(net.minecraft.commands.Commands.literal("toggle").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    return setSidebar(ctx.getSource(), p, !Sidebar.wanted(p));
                }))
                .then(net.minecraft.commands.Commands.literal("on").executes(ctx -> setSidebar(ctx.getSource(), ctx.getSource().getPlayerOrException(), true)))
                .then(net.minecraft.commands.Commands.literal("off").executes(ctx -> setSidebar(ctx.getSource(), ctx.getSource().getPlayerOrException(), false)))));

        d.register(net.minecraft.commands.Commands.literal("lumen").then(net.minecraft.commands.Commands.literal("style")
                .requires(net.minecraft.commands.Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS))
                .then(net.minecraft.commands.Commands.literal("reload").executes(ctx -> reload(ctx.getSource())))
                .then(net.minecraft.commands.Commands.literal("nick")
                        .then(net.minecraft.commands.Commands.argument("player", EntityArgument.player())
                                .then(net.minecraft.commands.Commands.literal("reset").executes(ctx -> {
                                    CommandSourceStack src = ctx.getSource();
                                    ServerPlayer t = EntityArgument.getPlayer(ctx, "player");
                                    Nicks.reset(src.getServer(), t);
                                    ok(src, "lumenstyled.nick.admin_reset", t.getGameProfile().name());
                                    return 1;
                                }))
                                .then(net.minecraft.commands.Commands.argument("text", StringArgumentType.greedyString()).executes(ctx -> {
                                    CommandSourceStack src = ctx.getSource();
                                    ServerPlayer t = EntityArgument.getPlayer(ctx, "player");
                                    return setNick(src, t, StringArgumentType.getString(ctx, "text"), true);
                                }))))));
    }

    private static int showNick(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        Component nick = Nicks.nickComponent(p);
        if (nick == null) ok(src, "lumenstyled.nick.none");
        else src.sendSuccess(() -> Lang.trWith(lang(src), "lumenstyled.nick.current", nick), false);
        return 1;
    }

    /** Sets a nickname; the owner's own colors need colorPermissionLevel, an admin command always may use them. */
    private static int setNick(CommandSourceStack src, ServerPlayer target, String text, boolean admin) {
        boolean colors = admin || hasLevel(src, Config.get().nick.colorPermissionLevel);
        Nicks.Result r = Nicks.set(src.getServer(), target, text, colors);
        if (!r.ok()) return r.arg() == null ? fail(src, r.errorKey()) : fail(src, r.errorKey(), r.arg());
        Component shown = Nicks.nickComponent(target);
        if (admin) {
            src.sendSuccess(() -> Lang.trWith(lang(src), "lumenstyled.nick.admin_set", shown, target.getGameProfile().name()), true);
        } else {
            src.sendSuccess(() -> Lang.trWith(lang(src), "lumenstyled.nick.set", shown), false);
        }
        return 1;
    }

    static int setSidebar(CommandSourceStack src, ServerPlayer p, boolean on) {
        Data.get().setSidebar(p.getUUID(), on);
        Sidebar.update(src.getServer(), p, Sidebar.sinkOf(p));
        ok(src, on ? "lumenstyled.sidebar.on" : "lumenstyled.sidebar.off");
        return 1;
    }

    private static int reload(CommandSourceStack src) {
        MinecraftServer server = src.getServer();
        if (!Config.reload()) return fail(src, "lumenstyled.reload_failed");
        Sidebar.invalidate(server);
        Tab.invalidate();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) server.getCommands().sendCommands(p);
        ok(src, "lumenstyled.reload");
        return 1;
    }
}
