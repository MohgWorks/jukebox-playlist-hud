package dev.mohgworks.jukeboxhud;

import net.minecraft.resources.Identifier;

/** Shared constants for Jukebox Playlist HUD. */
public final class JukeboxHud {
    public static final String MOD_ID = "jukeboxhud";

    /** How far away (in blocks) a playing jukebox is picked up by the HUD and can be controlled. */
    public static final int RANGE = 48;

    /** How many upcoming discs the server sends. */
    public static final int MAX_UPCOMING = 5;

    private JukeboxHud() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
