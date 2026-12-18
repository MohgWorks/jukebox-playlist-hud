package dev.mohgworks.jukeboxhud.fabric;

import dev.mohgworks.jukeboxhud.Platform;
import dev.mohgworks.jukeboxhud.net.ControlPayload;
import dev.mohgworks.jukeboxhud.net.StatusPayload;
import dev.mohgworks.jukeboxhud.server.PlaylistServer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class JukeboxHudFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Platform.set(new Platform() {
            @Override
            public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
                return ServerPlayNetworking.canSend(player, type);
            }

            @Override
            public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
                ServerPlayNetworking.send(player, payload);
            }
        });

        PayloadTypeRegistry.clientboundPlay().register(StatusPayload.TYPE, StatusPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ControlPayload.TYPE, ControlPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ControlPayload.TYPE,
                (payload, context) -> PlaylistServer.handleControl(context.player(), payload));
        ServerTickEvents.END_SERVER_TICK.register(PlaylistServer::onServerTick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PlaylistServer.onPlayerLeave(handler.player));
    }
}
