package dev.lumenmc.styled;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Function;

/**
 * Placeholders for tab, sidebar and chat. {player} {name} {nick} {online} {max} {time} {date} {x} {y} {z} {dimension} {ping} {tps} {mspt}
 * {health} {biome} {clock} (in-game time) {daytime} (dawn/day/dusk/night) {weather}. Unknown names stay as written.
 */
public final class Placeholders {
    private Placeholders() {}

    public static Function<String, Component> of(MinecraftServer server, ServerPlayer p) {
        return name -> resolve(server, p, name);
    }

    public static Component resolve(MinecraftServer server, ServerPlayer p, String name) {
        Config cfg = Config.get();
        switch (name) {
            case "player":
                return p.getDisplayName();
            case "name":
                return Component.literal(p.getGameProfile().name());
            case "nick": {
                Component n = Nicks.nickComponent(p);
                return n != null ? n : Component.literal(p.getGameProfile().name());
            }
            case "online":
                return num(server.getPlayerCount());
            case "max":
                return num(server.getMaxPlayers());
            case "time":
                return Component.literal(now(cfg).format(DateTimeFormatter.ofPattern(cfg.timeFormat)));
            case "date":
                return Component.literal(now(cfg).format(DateTimeFormatter.ofPattern(cfg.dateFormat)));
            case "x":
                return num(p.getBlockX());
            case "y":
                return num(p.getBlockY());
            case "z":
                return num(p.getBlockZ());
            case "dimension":
                return Component.literal(dimensionName(cfg, p.level().dimension().identifier().getPath()));
            case "ping":
                return num(p.connection == null ? 0 : p.connection.latency());
            case "tps":
                return Component.literal(String.format(Locale.ROOT, "%.1f", tps(msptOf(server))));
            case "mspt":
                return Component.literal(String.format(Locale.ROOT, "%.1f", msptOf(server)));
            case "biome": {
                var key = p.level().getBiome(p.blockPosition()).unwrapKey();
                if (key.isEmpty()) return Component.literal("?");
                var id = key.get().identifier();
                return Component.translatable("biome." + id.getNamespace() + "." + id.getPath());
            }
            case "clock":
                return Component.literal(clock(p.level().getOverworldClockTime()));
            case "daytime":
                return Component.literal(Lang.tr(p.clientInformation().language(), "placeholder.daytime." + daypart(p.level().getOverworldClockTime())));
            case "weather": {
                var level = p.level();
                String w = level.isThundering() ? "thunder" : level.isRaining() ? "rain" : "clear";
                return Component.literal(Lang.tr(p.clientInformation().language(), "placeholder.weather." + w));
            }
            case "health":
                return Component.literal(String.format(Locale.ROOT, "%.0f", p.getHealth()));
            default:
                return null;
        }
    }

    /** In-game clock as HH:MM: tick 0 of the day is 06:00, 6000 is noon, 18000 is midnight. */
    public static String clock(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        long minutes = (t * 60 / 1000 + 6 * 60) % (24 * 60);
        return String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60);
    }

    /** dawn, day, dusk or night for a day time (the usual sleep/mob rules: night is 13000..23000). */
    public static String daypart(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        if (t < 1000 || t >= 23000) return "dawn";
        if (t < 12000) return "day";
        if (t < 13000) return "dusk";
        return "night";
    }

    /** {time} or {date} without a server or a player. */
    public static Component timeOnly(String which) {
        Config cfg = Config.get();
        return Component.literal(now(cfg).format(DateTimeFormatter.ofPattern("time".equals(which) ? cfg.timeFormat : cfg.dateFormat)));
    }

    private static MutableComponent num(int n) {
        return Component.literal(Integer.toString(n));
    }

    private static ZonedDateTime now(Config cfg) {
        return ZonedDateTime.now(cfg.zone());
    }

    static double msptOf(MinecraftServer server) {
        return server.getAverageTickTimeNanos() / 1_000_000.0;
    }

    /** Ticks per second implied by the average tick time (capped at 20). */
    public static double tps(double mspt) {
        return mspt <= 50.0 ? 20.0 : 1000.0 / mspt;
    }

    static String dimensionName(Config cfg, String path) {
        return cfg.dimensionNames.getOrDefault(path, path);
    }
}
