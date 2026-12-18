package dev.mohgworks.jukeboxhud.fabric;

import dev.mohgworks.jukeboxhud.JukeboxHud;
import dev.mohgworks.jukeboxhud.client.ClientPlatform;
import dev.mohgworks.jukeboxhud.client.ClientState;
import dev.mohgworks.jukeboxhud.client.HudConfig;
import dev.mohgworks.jukeboxhud.client.HudRenderer;
import dev.mohgworks.jukeboxhud.client.Keys;
import dev.mohgworks.jukeboxhud.net.StatusPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class JukeboxHudFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlatform.set(new ClientPlatform() {
            @Override
            public boolean canSendToServer(CustomPacketPayload.Type<?> type) {
                return ClientPlayNetworking.canSend(type);
            }

            @Override
            public void sendToServer(CustomPacketPayload payload) {
                ClientPlayNetworking.send(payload);
            }
        });
        HudConfig.load();

        KeyMapping.Category.register(Keys.CATEGORY.id());
        for (KeyMapping key : Keys.all()) {
            KeyMappingHelper.registerKeyMapping(key);
        }

        ClientPlayNetworking.registerGlobalReceiver(StatusPayload.TYPE,
                (payload, context) -> ClientState.onServerStatus(payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.reset());
        ClientTickEvents.END_CLIENT_TICK.register(Keys::onClientTick);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, JukeboxHud.id("hud"), HudRenderer::extract);
    }
}
