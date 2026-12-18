package dev.mohgworks.jukeboxhud.neoforge;

import dev.mohgworks.jukeboxhud.JukeboxHud;
import dev.mohgworks.jukeboxhud.client.ClientPlatform;
import dev.mohgworks.jukeboxhud.client.ClientState;
import dev.mohgworks.jukeboxhud.client.HudConfig;
import dev.mohgworks.jukeboxhud.client.HudRenderer;
import dev.mohgworks.jukeboxhud.client.Keys;
import dev.mohgworks.jukeboxhud.net.StatusPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = JukeboxHud.MOD_ID, dist = Dist.CLIENT)
public final class JukeboxHudNeoForgeClient {
    public JukeboxHudNeoForgeClient(IEventBus modBus) {
        ClientPlatform.set(new ClientPlatform() {
            @Override
            public boolean canSendToServer(CustomPacketPayload.Type<?> type) {
                ClientPacketListener connection = Minecraft.getInstance().getConnection();
                return connection != null && connection.hasChannel(type);
            }

            @Override
            public void sendToServer(CustomPacketPayload payload) {
                ClientPacketDistributor.sendToServer(payload);
            }
        });
        HudConfig.load();

        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.registerCategory(Keys.CATEGORY);
            for (KeyMapping key : Keys.all()) {
                event.register(key);
            }
        });
        modBus.addListener((RegisterClientPayloadHandlersEvent event) ->
                event.register(StatusPayload.TYPE, (payload, context) -> ClientState.onServerStatus(payload)));
        modBus.addListener((RegisterHudLayersEvent event) ->
                event.registerBelow(VanillaHudLayers.CHAT, JukeboxHud.id("hud"), HudRenderer::extract));

        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> Keys.onClientTick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientState.reset());
    }
}
