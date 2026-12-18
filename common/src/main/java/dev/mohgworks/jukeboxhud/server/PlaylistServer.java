package dev.mohgworks.jukeboxhud.server;

import dev.mohgworks.jukeboxhud.JukeboxHud;
import dev.mohgworks.jukeboxhud.Platform;
import dev.mohgworks.jukeboxhud.net.ControlPayload;
import dev.mohgworks.jukeboxhud.net.StatusPayload;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/** Server side: tells each modded player about the nearest playing jukebox, and handles skip and shuffle. */
public final class PlaylistServer {
    private static final int UPDATE_INTERVAL = 10;
    private static final Set<UUID> SENT_ACTIVE = new HashSet<>();

    private PlaylistServer() {
    }

    public static void onServerTick(MinecraftServer server) {
        if (server.getTickCount() % UPDATE_INTERVAL != 0) {
            return;
        }
        Platform platform = Platform.get();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!platform.canSend(player, StatusPayload.TYPE)) {
                continue;
            }
            JukeboxBlockEntity jukebox = findNearestPlaying(player);
            if (jukebox != null) {
                platform.sendToPlayer(player, describe(jukebox));
                SENT_ACTIVE.add(player.getUUID());
            } else if (SENT_ACTIVE.remove(player.getUUID())) {
                platform.sendToPlayer(player, StatusPayload.INACTIVE);
            }
        }
    }

    public static void onPlayerLeave(ServerPlayer player) {
        SENT_ACTIVE.remove(player.getUUID());
    }

    static @Nullable JukeboxBlockEntity findNearestPlaying(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos origin = player.blockPosition();
        int cx = SectionPos.blockToSectionCoord(origin.getX());
        int cz = SectionPos.blockToSectionCoord(origin.getZ());
        int chunkRadius = (JukeboxHud.RANGE >> 4) + 1;
        double maxDistSq = (double) JukeboxHud.RANGE * JukeboxHud.RANGE;
        JukeboxBlockEntity best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (int x = cx - chunkRadius; x <= cx + chunkRadius; x++) {
            for (int z = cz - chunkRadius; z <= cz + chunkRadius; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof JukeboxBlockEntity jukebox && jukebox.getSongPlayer().isPlaying()) {
                        double d = be.getBlockPos().distToCenterSqr(player.position());
                        if (d <= maxDistSq && d < bestDistSq) {
                            best = jukebox;
                            bestDistSq = d;
                        }
                    }
                }
            }
        }
        return best;
    }

    public static StatusPayload describe(JukeboxBlockEntity jukebox) {
        ServerLevel level = (ServerLevel) jukebox.getLevel();
        BlockPos pos = jukebox.getBlockPos();
        long ticks = jukebox.getSongPlayer().getTicksSinceSongStarted();
        Container chest = playlistChest(level, pos);
        if (chest == null) {
            return new StatusPayload(true, pos, jukebox.getTheItem().copyWithCount(1), ticks, false, List.of(), 0);
        }
        List<Integer> order = upcomingSlots(chest, jukebox.dataAccess.get(JukeboxBlockEntity.DATA_PLAYLIST_POS));
        List<ItemStack> upcoming = new ArrayList<>();
        for (int i = 0; i < order.size() && i < JukeboxHud.MAX_UPCOMING; i++) {
            upcoming.add(chest.getItem(order.get(i)).copyWithCount(1));
        }
        return new StatusPayload(true, pos, jukebox.getTheItem().copyWithCount(1), ticks, true, upcoming, order.size());
    }

    /** Slots holding discs, in the order vanilla will play them (the slot after the current position first). */
    static List<Integer> upcomingSlots(Container chest, int position) {
        int size = chest.getContainerSize();
        List<Integer> slots = new ArrayList<>();
        if (size == 0) {
            return slots;
        }
        int start = Math.clamp(position, -1, size);
        for (int offset = 1; offset <= size; offset++) {
            int slot = Math.floorMod(start + offset, size);
            if (isDisc(chest.getItem(slot))) {
                slots.add(slot);
            }
        }
        return slots;
    }

    public static @Nullable Container playlistChest(ServerLevel level, BlockPos jukeboxPos) {
        if (!JukeboxBlockEntity.isInPlaylistMode(level, jukeboxPos)) {
            return null;
        }
        return level.getBlockEntity(jukeboxPos.above()) instanceof Container c ? c : null;
    }

    private static boolean isDisc(ItemStack stack) {
        return stack.has(net.minecraft.core.component.DataComponents.JUKEBOX_PLAYABLE);
    }

    public static void handleControl(ServerPlayer player, ControlPayload payload) {
        ServerLevel level = player.level();
        BlockPos pos = payload.pos();
        if (!level.isLoaded(pos) || pos.distToCenterSqr(player.position()) > (double) JukeboxHud.RANGE * JukeboxHud.RANGE) {
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof JukeboxBlockEntity jukebox)) {
            return;
        }
        Container chest = playlistChest(level, pos);
        if (chest == null) {
            player.sendOverlayMessage(Component.translatable("jukeboxhud.msg.no_playlist"));
            return;
        }
        if (!player.mayBuild() || !level.mayInteract(player, pos)) {
            player.sendOverlayMessage(Component.translatable("jukeboxhud.msg.not_allowed"));
            return;
        }
        Component result = switch (payload.action()) {
            case SKIP -> skip(jukebox, chest);
            case SHUFFLE -> shuffle(jukebox, chest, level.getRandom());
        };
        player.sendOverlayMessage(result);
    }

    /** Jumps to the next disc in the chest. Returns the message to show the player. */
    public static Component skip(JukeboxBlockEntity jukebox, Container chest) {
        int position = jukebox.dataAccess.get(JukeboxBlockEntity.DATA_PLAYLIST_POS);
        OptionalInt next = JukeboxBlockEntity.findNextPlaylistPosition(chest, position);
        if (next.isEmpty()) {
            return Component.translatable("jukeboxhud.msg.nothing_next");
        }
        // Same swap vanilla does when a song ends: the next disc goes in, the current one takes its slot.
        int slot = next.getAsInt();
        jukebox.dataAccess.set(JukeboxBlockEntity.DATA_PLAYLIST_POS, slot);
        ItemStack incoming = chest.getItem(slot);
        chest.setItem(slot, jukebox.getTheItem());
        jukebox.setTheItem(incoming);
        chest.setChanged();
        jukebox.setChanged();
        return Component.translatable("jukeboxhud.msg.skipped", SongNames.of(incoming));
    }

    /** Puts the discs waiting in the chest in a random order. Returns the message to show the player. */
    public static Component shuffle(JukeboxBlockEntity jukebox, Container chest, RandomSource random) {
        List<Integer> slots = upcomingSlots(chest, jukebox.dataAccess.get(JukeboxBlockEntity.DATA_PLAYLIST_POS));
        if (slots.size() < 2) {
            return Component.translatable("jukeboxhud.msg.too_few");
        }
        List<ItemStack> discs = new ArrayList<>(slots.size());
        for (int slot : slots) {
            discs.add(chest.getItem(slot));
        }
        // Fisher-Yates with the level's random source.
        for (int i = discs.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            ItemStack tmp = discs.get(i);
            discs.set(i, discs.get(j));
            discs.set(j, tmp);
        }
        for (int i = 0; i < slots.size(); i++) {
            chest.setItem(slots.get(i), discs.get(i));
        }
        chest.setChanged();
        return Component.translatable("jukeboxhud.msg.shuffled", slots.size());
    }
}
