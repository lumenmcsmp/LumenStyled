package dev.lumenmc.styled;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * config/lumenstyled.json. Every module has its own "enabled" switch so it can be turned off when another mod owns that feature.
 * Missing keys keep the defaults below; the file is rewritten with all keys on load.
 */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static volatile Config instance;

    /** Time zone for {time} and {date}; empty = the server's own. Example: "America/Argentina/Buenos_Aires". */
    public String timeZone = "";
    /** java.time pattern for {time}. */
    public String timeFormat = "HH:mm";
    /** java.time pattern for {date}. */
    public String dateFormat = "dd/MM/yyyy";

    /** Text for {dimension}, by dimension id path. A dimension that is not listed shows its id. */
    public Map<String, String> dimensionNames = defaultDimensionNames();

    public Chat chat = new Chat();
    public Tab tab = new Tab();
    public Sidebar sidebar = new Sidebar();
    public Nick nick = new Nick();

    public static final class Chat {
        public boolean enabled = true;
        /** Placeholders: {player} (display name with hover), {name} (real name), {nick}, {time}, {date}, {message}, plus the ones in the README. */
        public String format = "&8[{time}] &r{player}&8: &f{message}";
        /** Let players use &-color codes in what they type. */
        public boolean playerColors = false;
        /** Join / leave / death texts. Empty = leave the vanilla message alone. {player}, {time}, {date}; death also has {message} (the vanilla text). */
        public String join = "&8[&a+&8] &7{player}";
        public String leave = "&8[&c-&8] &7{player}";
        public String death = "&8[&c†&8] &7{message}";
    }

    public static final class Tab {
        public boolean enabled = true;
        /** Header and footer; \n for a new line. Placeholders as in the sidebar. */
        public String header = "&6&lLumenMC\n&7{online}/{max} jugadores";
        public String footer = "&7TPS &f{tps}&8  |  &7MSPT &f{mspt}\n&7Tu ping &f{ping} ms";
        /** How each player's name looks in the list. Add {ping} here to show it next to every name. */
        public String nameFormat = "{nick}";
        /** Ticks between refreshes (20 = 1 s). */
        public int updateTicks = 40;
    }

    public static final class Sidebar {
        public boolean enabled = true;
        /** Shown to players who never ran /lumen sidebar. */
        public boolean defaultOn = true;
        public String title = "&6&lLumenMC";
        /** Up to 15 lines, top to bottom. Placeholders: see the README. */
        public List<String> lines = new ArrayList<>(List.of(
                "&7{date} {time}",
                "",
                "&fConectados: &a{online}/{max}",
                "&fPing: &e{ping} ms",
                "&fTPS: &a{tps}",
                "",
                "&fXYZ: &e{x} {y} {z}",
                "&fMundo: &b{dimension}",
                "&fBioma: &a{biome}",
                "&fHora: &e{clock} &7{daytime}",
                "&fClima: &b{weather}"));
        public int updateTicks = 20;
    }

    public static final class Nick {
        /** Off = no /lumen nick command, no nicknames anywhere. (The command only appears after a restart.) */
        public boolean enabled = true;
        /** Visible characters, color codes not counted. */
        public int maxLength = 16;
        public int minLength = 2;
        /** Operator level needed for /lumen nick: 0 everybody, 1-4 vanilla levels, 5 nobody. */
        public int permissionLevel = 0;
        /** Operator level needed to use &-colors in a nickname (5 = nobody). */
        public int colorPermissionLevel = 2;
        /** No two players with the same nickname, and no nickname equal to another player's name. */
        public boolean unique = true;
    }

    private static Map<String, String> defaultDimensionNames() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("overworld", "Superficie");
        m.put("the_nether", "Nether");
        m.put("the_end", "End");
        return m;
    }

    public static Config get() {
        Config c = instance;
        if (c == null) {
            synchronized (Config.class) {
                if (instance == null) instance = load(path());
                c = instance;
            }
        }
        return c;
    }

    /** Re-reads the file (also used by /lumen style reload). A broken file keeps the current settings and returns false. */
    public static boolean reload() {
        Path file = path();
        try {
            Config c = parse(file);
            c.save(file);
            instance = c;
            return true;
        } catch (Exception e) {
            System.err.println("[LumenStyled] reload failed, keeping the current settings: " + e);
            return false;
        }
    }

    /** Test hook. */
    public static void set(Config c) {
        instance = c;
    }

    static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("lumenstyled.json");
    }

    /** Reads and sanitizes the file; a missing file gives the defaults, a file that cannot be parsed throws. */
    static Config parse(Path file) throws Exception {
        Config c = Files.exists(file) ? GSON.fromJson(Files.readString(file), Config.class) : null;
        if (c == null) c = new Config();
        c.sanitize();
        return c;
    }

    /** At startup: a broken file is copied to .broken and left alone (never overwritten); the defaults are used for this run. */
    static Config load(Path file) {
        try {
            Config c = parse(file);
            c.save(file);
            return c;
        } catch (Exception e) {
            System.err.println("[LumenStyled] bad config " + file.getFileName() + ", using defaults this run (the file is left as it is): " + e);
            backupBroken(file);
            Config c = new Config();
            c.sanitize();
            return c;
        }
    }

    /** Copies an unreadable file next to itself as NAME.broken so nothing the user wrote is ever lost. */
    static void backupBroken(Path file) {
        try {
            Path copy = file.resolveSibling(file.getFileName() + ".broken");
            if (Files.exists(file)) Files.copy(file, copy, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            System.err.println("[LumenStyled] could not back up " + file.getFileName() + ": " + e);
        }
    }

    static Config fromJson(String json) {
        Config c = GSON.fromJson(json, Config.class);
        if (c == null) c = new Config();
        c.sanitize();
        return c;
    }

    String toJson() {
        return GSON.toJson(this);
    }

    /** Fixes nulls and out-of-range values so the rest of the code can trust the config. */
    void sanitize() {
        if (chat == null) chat = new Chat();
        if (tab == null) tab = new Tab();
        if (sidebar == null) sidebar = new Sidebar();
        if (nick == null) nick = new Nick();
        Config d = new Config();
        if (dimensionNames == null) dimensionNames = defaultDimensionNames();
        dimensionNames.values().removeIf(java.util.Objects::isNull);
        if (timeZone == null) timeZone = "";
        if (timeFormat == null || !validPattern(timeFormat)) timeFormat = d.timeFormat;
        if (dateFormat == null || !validPattern(dateFormat)) dateFormat = d.dateFormat;
        if (!timeZone.isEmpty()) {
            try {
                ZoneId.of(timeZone);
            } catch (Exception e) {
                System.err.println("[LumenStyled] unknown timeZone '" + timeZone + "', using the server's");
                timeZone = "";
            }
        }
        if (chat.format == null) chat.format = d.chat.format;
        if (chat.join == null) chat.join = "";
        if (chat.leave == null) chat.leave = "";
        if (chat.death == null) chat.death = "";
        if (tab.header == null) tab.header = "";
        if (tab.footer == null) tab.footer = "";
        if (tab.nameFormat == null || tab.nameFormat.isBlank()) tab.nameFormat = d.tab.nameFormat;
        tab.updateTicks = Math.max(5, tab.updateTicks);
        if (sidebar.title == null) sidebar.title = "";
        if (sidebar.lines == null) sidebar.lines = new ArrayList<>();
        sidebar.lines = new ArrayList<>(sidebar.lines.stream().map(s -> s == null ? "" : s).limit(15).toList());
        sidebar.updateTicks = Math.max(5, sidebar.updateTicks);
        nick.maxLength = Math.max(1, Math.min(32, nick.maxLength));
        nick.minLength = Math.max(1, Math.min(nick.maxLength, nick.minLength));
        nick.permissionLevel = Math.max(0, Math.min(5, nick.permissionLevel));
        nick.colorPermissionLevel = Math.max(0, Math.min(5, nick.colorPermissionLevel));
    }

    private static boolean validPattern(String p) {
        try {
            DateTimeFormatter.ofPattern(p).format(ZonedDateTime.now());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public ZoneId zone() {
        return timeZone.isEmpty() ? ZoneId.systemDefault() : ZoneId.of(timeZone);
    }

    void save(Path file) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, toJson());
        } catch (Exception e) {
            System.err.println("[LumenStyled] could not save config: " + e);
        }
    }
}
