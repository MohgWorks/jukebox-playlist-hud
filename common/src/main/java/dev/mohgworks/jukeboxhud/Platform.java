package dev.mohgworks.jukeboxhud;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** The few things common code needs from the mod loader. Each loader sets {@link #INSTANCE} at startup. */
public interface Platform {
    Platform[] HOLDER = new Platform[1];

    static Platform get() {
        return HOLDER[0];
    }

    static void set(Platform platform) {
        HOLDER[0] = platform;
    }

    /** True if this player's client has the mod and listens on the payload's channel. */
    boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type);

    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);
}
