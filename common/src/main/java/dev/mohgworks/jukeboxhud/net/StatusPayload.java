package dev.mohgworks.jukeboxhud.net;

import dev.mohgworks.jukeboxhud.JukeboxHud;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * Server to client: the jukebox nearest to the player that is playing something.
 *
 * @param active      false means nothing is playing nearby (all other fields are ignored)
 * @param pos         the jukebox
 * @param nowPlaying  the disc in the jukebox
 * @param ticks       ticks since the current song started
 * @param playlist    true if a chest on top feeds this jukebox a playlist
 * @param upcoming    the next discs in play order (at most {@link JukeboxHud#MAX_UPCOMING})
 * @param totalUpcoming how many discs are waiting in the chest in total
 */
public record StatusPayload(boolean active, BlockPos pos, ItemStack nowPlaying, long ticks, boolean playlist,
                            List<ItemStack> upcoming, int totalUpcoming) implements CustomPacketPayload {

    public static final Type<StatusPayload> TYPE = new Type<>(JukeboxHud.id("status"));

    public static final StatusPayload INACTIVE =
            new StatusPayload(false, BlockPos.ZERO, ItemStack.EMPTY, 0, false, List.of(), 0);

    public static final StreamCodec<RegistryFriendlyByteBuf, StatusPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBoolean(p.active);
                if (!p.active) {
                    return;
                }
                buf.writeBlockPos(p.pos);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, p.nowPlaying);
                buf.writeVarLong(p.ticks);
                buf.writeBoolean(p.playlist);
                buf.writeVarInt(p.upcoming.size());
                for (ItemStack stack : p.upcoming) {
                    ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, stack);
                }
                buf.writeVarInt(p.totalUpcoming);
            },
            buf -> {
                if (!buf.readBoolean()) {
                    return INACTIVE;
                }
                BlockPos pos = buf.readBlockPos();
                ItemStack now = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
                long ticks = buf.readVarLong();
                boolean playlist = buf.readBoolean();
                int n = Math.min(buf.readVarInt(), JukeboxHud.MAX_UPCOMING);
                List<ItemStack> upcoming = new ArrayList<>(n);
                for (int i = 0; i < n; i++) {
                    upcoming.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
                }
                int total = buf.readVarInt();
                return new StatusPayload(true, pos, now, ticks, playlist, upcoming, total);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
