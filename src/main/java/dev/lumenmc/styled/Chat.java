package dev.lumenmc.styled;

import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Chat formatting. Player messages are cancelled and re-sent as plain system messages with the configured template (the one way that
 * works for vanilla clients). Join, leave and death texts are swapped in PlayerListMixin through rewrite().
 */
public final class Chat {
    private Chat() {}

    /** Phase that runs after every other mod's ALLOW_CHAT_MESSAGE listener, so a mute or filter mod can still veto the message first. */
    public static final net.minecraft.resources.Identifier LATE = net.minecraft.resources.Identifier.fromNamespaceAndPath("lumenstyled", "late");

    /** Test hook: sees every message we deliver. */
    public static java.util.function.Consumer<Component> onDeliver;

    /** ServerMessageEvents.ALLOW_CHAT_MESSAGE: false = we sent it ourselves. Any failure here falls back to the vanilla message. */
    public static boolean allow(PlayerChatMessage message, ServerPlayer sender, ChatType.Bound params) {
        Config cfg = Config.get();
        if (!cfg.chat.enabled) return true;
        try {
            Component content = cfg.chat.playerColors ? Text.render(message.decoratedContent().getString(), null) : message.decoratedContent();
            MinecraftServer server = sender.level().getServer();
            Component out = format(server, sender, content);
            if (onDeliver != null) onDeliver.accept(out);
            server.sendSystemMessage(out);
            for (ServerPlayer p : server.getPlayerList().getPlayers()) p.sendSystemMessage(out, false);
            return false;
        } catch (RuntimeException e) {
            System.err.println("[LumenStyled] could not format a chat message, sending it as vanilla: " + e);
            return true;
        }
    }

    public static MutableComponent format(MinecraftServer server, ServerPlayer sender, Component message) {
        return Text.render(Config.get().chat.format, name -> "message".equals(name) ? message : Placeholders.resolve(server, sender, name));
    }

    /** Swaps a vanilla join, leave or death message for the configured one. Anything else is returned untouched. */
    public static Component rewrite(Component vanilla) {
        Config cfg = Config.get();
        if (!cfg.chat.enabled || !(vanilla.getContents() instanceof TranslatableContents tc)) return vanilla;
        String key = tc.getKey();
        String template;
        if (key.equals("multiplayer.player.joined") || key.equals("multiplayer.player.joined.renamed")) template = cfg.chat.join;
        else if (key.equals("multiplayer.player.left")) template = cfg.chat.leave;
        else if (key.startsWith("death.")) template = cfg.chat.death;
        else return vanilla;
        if (template.isEmpty()) return vanilla;
        try {
            return rewriteWith(template, vanilla, tc);
        } catch (RuntimeException e) {
            System.err.println("[LumenStyled] could not format a system message, keeping the vanilla one: " + e);
            return vanilla;
        }
    }

    private static Component rewriteWith(String template, Component vanilla, TranslatableContents tc) {
        Object[] args = tc.getArgs();
        Component first = args.length > 0 ? asComponent(args[0]) : Component.empty();
        return Text.render(template, name -> switch (name) {
            case "message" -> vanilla;
            case "player" -> first;
            case "time" -> Placeholders.timeOnly("time");
            case "date" -> Placeholders.timeOnly("date");
            default -> null;
        });
    }

    private static Component asComponent(Object o) {
        return o instanceof Component c ? c : Component.literal(String.valueOf(o));
    }
}
