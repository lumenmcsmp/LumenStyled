package dev.lumenmc.styled;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Per-player saved state, by UUID, in config/lumenstyled-data.json: nicknames and the sidebar on/off choice. */
public final class Data {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static volatile Data instance;

    private final Path file;
    private Map<String, String> nicks = new LinkedHashMap<>();
    private Map<String, Boolean> sidebar = new LinkedHashMap<>();

    private Data(Path file) {
        this.file = file;
    }

    public static Data get() {
        Data d = instance;
        if (d == null) {
            synchronized (Data.class) {
                if (instance == null) instance = open(FabricLoader.getInstance().getConfigDir().resolve("lumenstyled-data.json"));
                d = instance;
            }
        }
        return d;
    }

    /** Test hook: use another file. */
    public static void use(Data d) {
        instance = d;
    }

    /** Reads a data file (a missing or broken file gives an empty store). */
    public static Data open(Path file) {
        Data d = new Data(file);
        try {
            if (Files.exists(file)) {
                Raw raw = GSON.fromJson(Files.readString(file), Raw.class);
                if (raw != null) {
                    if (raw.nicks != null) raw.nicks.forEach((k, v) -> {
                        if (validId(k) && v != null && !v.isBlank()) d.nicks.put(k, v);
                    });
                    if (raw.sidebar != null) raw.sidebar.forEach((k, v) -> {
                        if (validId(k) && v != null) d.sidebar.put(k, v);
                    });
                }
            }
        } catch (Exception e) {
            System.err.println("[LumenStyled] could not read " + file.getFileName() + ", starting empty (a copy is kept as .broken): " + e);
            Config.backupBroken(file);
        }
        return d;
    }

    private static boolean validId(String k) {
        try {
            UUID.fromString(k);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static final class Raw {
        Map<String, String> nicks;
        Map<String, Boolean> sidebar;
    }

    public String nick(UUID id) {
        return nicks.get(id.toString());
    }

    public void setNick(UUID id, String nick) {
        if (nick == null) nicks.remove(id.toString());
        else nicks.put(id.toString(), nick);
        save();
    }

    /** Every saved nickname with its owner. */
    public Map<UUID, String> allNicks() {
        Map<UUID, String> out = new LinkedHashMap<>();
        nicks.forEach((k, v) -> out.put(UUID.fromString(k), v));
        return out;
    }

    public boolean sidebarOn(UUID id, boolean def) {
        return sidebar.getOrDefault(id.toString(), def);
    }

    public void setSidebar(UUID id, boolean on) {
        sidebar.put(id.toString(), on);
        save();
    }

    public void save() {
        try {
            Raw raw = new Raw();
            raw.nicks = nicks;
            raw.sidebar = sidebar;
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(raw, new TypeToken<Raw>() {}.getType()));
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            System.err.println("[LumenStyled] could not save " + file.getFileName() + ": " + e);
        }
    }
}
