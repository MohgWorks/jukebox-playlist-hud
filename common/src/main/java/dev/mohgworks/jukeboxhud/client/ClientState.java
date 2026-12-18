package dev.mohgworks.jukeboxhud.client;

import dev.mohgworks.jukeboxhud.JukeboxHud;
import dev.mohgworks.jukeboxhud.net.ControlPayload;
import dev.mohgworks.jukeboxhud.net.StatusPayload;
import dev.mohgworks.jukeboxhud.server.SongNames;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxSong;
import org.jspecify.annotations.Nullable;

/**
 * Keeps track of what nearby jukeboxes are playing.
 *
 * <p>Two sources: status packets from a server that has the mod (full playlist), and the vanilla
 * "jukebox started/stopped" level events every client receives (song only). The server's view wins
 * while it is fresh, so the HUD still shows the current song on servers without the mod.
 */
public final class ClientState {
    /** A server status older than this (in ticks) is ignored. Updates arrive every 10 ticks. */
    private static final long SERVER_STALE_TICKS = 40;

    private record LocalSong(Holder<JukeboxSong> song, long startedAt) {
    }

    private static final Map<BlockPos, LocalSong> LOCAL = new HashMap<>();
    private static @Nullable StatusPayload serverStatus;
    private static long serverReceivedAt;
    private static @Nullable ClientLevel trackedLevel;

    private ClientState() {
    }

    // --- inputs -----------------------------------------------------------------------------

    public static void onServerStatus(StatusPayload payload) {
        ClientLevel level = level();
        if (level == null) {
            return;
        }
        serverStatus = payload.active() ? payload : null;
        serverReceivedAt = level.getGameTime();
    }

    /** Called from the client mixin when vanilla starts a jukebox song. */
    public static void onSongStarted(Holder<JukeboxSong> song, BlockPos pos) {
        ClientLevel level = level();
        if (level != null) {
            LOCAL.put(pos.immutable(), new LocalSong(song, level.getGameTime()));
        }
    }

    /** Called from the client mixin when vanilla stops a jukebox song. */
    public static void onSongStopped(BlockPos pos) {
        LOCAL.remove(pos);
    }

    public static void reset() {
        LOCAL.clear();
        serverStatus = null;
        trackedLevel = null;
    }

    private static @Nullable ClientLevel level() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != trackedLevel) {
            LOCAL.clear();
            serverStatus = null;
            trackedLevel = level;
        }
        return level;
    }

    // --- controls ---------------------------------------------------------------------------

    /** Returns false when skip/shuffle can't work here, so the caller can explain why. */
    public static boolean sendControl(ControlPayload.Action action) {
        NowPlaying now = current();
        ClientPlatform platform = ClientPlatform.get();
        if (now == null || platform == null || !now.controllable()
                || !platform.canSendToServer(ControlPayload.TYPE)) {
            return false;
        }
        platform.sendToServer(new ControlPayload(now.pos(), action));
        return true;
    }

    public static boolean serverHasMod() {
        ClientPlatform platform = ClientPlatform.get();
        return platform != null && platform.canSendToServer(ControlPayload.TYPE);
    }

    // --- output -----------------------------------------------------------------------------

    public static @Nullable NowPlaying current() {
        ClientLevel level = level();
        Minecraft mc = Minecraft.getInstance();
        if (level == null || mc.player == null) {
            return null;
        }
        long now = level.getGameTime();

        StatusPayload status = serverStatus;
        if (status != null && now - serverReceivedAt <= SERVER_STALE_TICKS) {
            return fromServer(status, now - serverReceivedAt);
        }

        // Fall back to what vanilla told us: the nearest jukebox we heard start a song.
        double maxDistSq = (double) JukeboxHud.RANGE * JukeboxHud.RANGE;
        BlockPos bestPos = null;
        LocalSong best = null;
        double bestDistSq = Double.MAX_VALUE;
        Iterator<Map.Entry<BlockPos, LocalSong>> it = LOCAL.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, LocalSong> e = it.next();
            long elapsed = now - e.getValue().startedAt();
            if (elapsed > e.getValue().song().value().lengthInTicks() + 40L) {
                it.remove();
                continue;
            }
            double d = e.getKey().distToCenterSqr(mc.player.position());
            if (d <= maxDistSq && d < bestDistSq) {
                bestDistSq = d;
                bestPos = e.getKey();
                best = e.getValue();
            }
        }
        if (best == null) {
            return null;
        }
        JukeboxSong song = best.song().value();
        return new NowPlaying(bestPos, song.description(), new ItemStack(Items.JUKEBOX),
                Math.max(0, now - best.startedAt()), song.lengthInTicks(), false, List.of(), 0, false);
    }

    private static NowPlaying fromServer(StatusPayload status, long sinceReceived) {
        ItemStack disc = status.nowPlaying();
        long length = JukeboxSong.fromStack(disc).map(h -> (long) h.value().lengthInTicks()).orElse(0L);
        List<NowPlaying.Upcoming> upcoming = new ArrayList<>(status.upcoming().size());
        for (ItemStack stack : status.upcoming()) {
            upcoming.add(new NowPlaying.Upcoming(stack, SongNames.of(stack)));
        }
        long elapsed = status.ticks() + sinceReceived;
        if (length > 0) {
            elapsed = Math.min(elapsed, length);
        }
        return new NowPlaying(status.pos(), SongNames.of(disc), disc, elapsed, length, status.playlist(),
                upcoming, status.totalUpcoming(), status.playlist() && serverHasMod());
    }

}
