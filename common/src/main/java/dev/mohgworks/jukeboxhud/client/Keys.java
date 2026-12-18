package dev.mohgworks.jukeboxhud.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mohgworks.jukeboxhud.JukeboxHud;
import dev.mohgworks.jukeboxhud.net.ControlPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Key bindings: skip, shuffle and show/hide. All can be changed in Controls. */
public final class Keys {
    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(JukeboxHud.id("controls"));

    public static final KeyMapping SKIP = new KeyMapping("key.jukeboxhud.skip",
            InputConstants.Type.KEYBOARD, InputConstants.KEY_RBRACKET, CATEGORY);
    public static final KeyMapping SHUFFLE = new KeyMapping("key.jukeboxhud.shuffle",
            InputConstants.Type.KEYBOARD, InputConstants.KEY_LBRACKET, CATEGORY);
    public static final KeyMapping TOGGLE = new KeyMapping("key.jukeboxhud.toggle",
            InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), CATEGORY);

    private Keys() {
    }

    public static KeyMapping[] all() {
        return new KeyMapping[] {SKIP, SHUFFLE, TOGGLE};
    }

    /** Call once per client tick. */
    public static void onClientTick(Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        while (TOGGLE.consumeClick()) {
            HudConfig.enabled = !HudConfig.enabled;
            HudConfig.save();
            mc.player.sendOverlayMessage(Component.translatable(
                    HudConfig.enabled ? "jukeboxhud.msg.hud_on" : "jukeboxhud.msg.hud_off"));
        }
        while (SKIP.consumeClick()) {
            control(mc, ControlPayload.Action.SKIP);
        }
        while (SHUFFLE.consumeClick()) {
            control(mc, ControlPayload.Action.SHUFFLE);
        }
    }

    private static void control(Minecraft mc, ControlPayload.Action action) {
        NowPlaying now = ClientState.current();
        if (now == null) {
            // Nothing playing nearby: stay quiet so the keys don't spam players who never use jukeboxes.
            return;
        }
        if (!ClientState.serverHasMod()) {
            mc.player.sendOverlayMessage(Component.translatable("jukeboxhud.msg.server_missing"));
        } else if (!now.playlist()) {
            mc.player.sendOverlayMessage(Component.translatable("jukeboxhud.msg.no_playlist"));
        } else {
            ClientState.sendControl(action);
        }
    }
}
