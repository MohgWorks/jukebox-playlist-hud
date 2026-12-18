package dev.mohgworks.jukeboxhud.net;

import dev.mohgworks.jukeboxhud.JukeboxHud;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: skip or shuffle the playlist of the jukebox at {@code pos}. */
public record ControlPayload(BlockPos pos, Action action) implements CustomPacketPayload {

    public enum Action { SKIP, SHUFFLE }

    public static final Type<ControlPayload> TYPE = new Type<>(JukeboxHud.id("control"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ControlPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBlockPos(p.pos);
                buf.writeByte(p.action.ordinal());
            },
            buf -> new ControlPayload(buf.readBlockPos(), Action.values()[Math.floorMod(buf.readByte(), Action.values().length)]));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
