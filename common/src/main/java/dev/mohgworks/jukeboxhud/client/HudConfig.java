package dev.mohgworks.jukeboxhud.client;

import dev.mohgworks.jukeboxhud.JukeboxHud;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Plain .properties config in config/jukeboxhud.properties. No config library needed. */
public final class HudConfig {
    private static final Logger LOG = LoggerFactory.getLogger(JukeboxHud.MOD_ID);

    public enum Corner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

    public static boolean enabled = true;
    public static Corner corner = Corner.TOP_LEFT;
    public static int offsetX = 4;
    public static int offsetY = 4;
    /** How many upcoming songs to list (0 to 5). */
    public static int upNextLines = 3;
    public static boolean showKeyHints = true;

    private HudConfig() {
    }

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve(JukeboxHud.MOD_ID + ".properties");
    }

    public static void load() {
        Path path = file();
        if (Files.exists(path)) {
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(path)) {
                p.load(r);
                enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
                corner = parseCorner(p.getProperty("corner", "top_left"));
                offsetX = parseInt(p.getProperty("offset_x"), 4, 0, 1000);
                offsetY = parseInt(p.getProperty("offset_y"), 4, 0, 1000);
                upNextLines = parseInt(p.getProperty("up_next_lines"), 3, 0, JukeboxHud.MAX_UPCOMING);
                showKeyHints = Boolean.parseBoolean(p.getProperty("show_key_hints", "true"));
            } catch (IOException | RuntimeException e) {
                LOG.warn("Could not read {}, using defaults", path, e);
            }
        }
        save();
    }

    public static void save() {
        Path path = file();
        Properties p = new Properties();
        p.setProperty("enabled", Boolean.toString(enabled));
        p.setProperty("corner", corner.name().toLowerCase(Locale.ROOT));
        p.setProperty("offset_x", Integer.toString(offsetX));
        p.setProperty("offset_y", Integer.toString(offsetY));
        p.setProperty("up_next_lines", Integer.toString(upNextLines));
        p.setProperty("show_key_hints", Boolean.toString(showKeyHints));
        try {
            Files.createDirectories(path.getParent());
            try (Writer w = Files.newBufferedWriter(path)) {
                p.store(w, "Jukebox Playlist HUD. corner: top_left, top_right, bottom_left, bottom_right. up_next_lines: 0-5");
            }
        } catch (IOException e) {
            LOG.warn("Could not write {}", path, e);
        }
    }

    private static Corner parseCorner(String s) {
        try {
            return Corner.valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Corner.TOP_LEFT;
        }
    }

    private static int parseInt(String s, int fallback, int min, int max) {
        if (s == null) {
            return fallback;
        }
        try {
            return Math.clamp(Integer.parseInt(s.trim()), min, max);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
