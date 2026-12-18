package dev.mohgworks.jukeboxhud.neoforge;

import dev.mohgworks.jukeboxhud.JukeboxHud;
import dev.mohgworks.jukeboxhud.Platform;
import dev.mohgworks.jukeboxhud.net.ControlPayload;
import dev.mohgworks.jukeboxhud.net.StatusPayload;
import dev.mohgworks.jukeboxhud.server.PlaylistServer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(JukeboxHud.MOD_ID)
public final class JukeboxHudNeoForge {
    public JukeboxHudNeoForge(IEventBus modBus) {
        Platform.set(new Platform() {
            @Override
            public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
                return player.connection.hasChannel(type);
            }

            @Override
            public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        });
        modBus.addListener(JukeboxHudNeoForge::registerPayloads);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> PlaylistServer.onServerTick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                PlaylistServer.onPlayerLeave(player);
            }
        });
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        // optional(): players and servers without the mod can still connect.
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playToClient(StatusPayload.TYPE, StatusPayload.CODEC);
        registrar.playToServer(ControlPayload.TYPE, ControlPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                PlaylistServer.handleControl(player, payload);
            }
        });
    }
}
