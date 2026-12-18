package dev.mohgworks.jukeboxhud.client;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client-side loader hooks. Each loader sets one at client startup. */
public interface ClientPlatform {
    ClientPlatform[] HOLDER = new ClientPlatform[1];

    static ClientPlatform get() {
        return HOLDER[0];
    }

    static void set(ClientPlatform platform) {
        HOLDER[0] = platform;
    }

    /** True if the server has the mod and accepts this payload. */
    boolean canSendToServer(CustomPacketPayload.Type<?> type);

    void sendToServer(CustomPacketPayload payload);
}
