package dev.mohgworks.jukeboxhud.mixin;

import dev.mohgworks.jukeboxhud.client.ClientState;
import net.minecraft.client.renderer.LevelEventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.JukeboxSong;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets the HUD show the current song even on servers that don't have the mod. */
@Mixin(LevelEventHandler.class)
public abstract class LevelEventHandlerMixin {
    @Inject(method = "playJukeboxSong", at = @At("HEAD"))
    private void jukeboxhud$onPlay(Holder<JukeboxSong> song, BlockPos pos, CallbackInfo ci) {
        ClientState.onSongStarted(song, pos);
    }

    @Inject(method = "stopJukeboxSong", at = @At("HEAD"))
    private void jukeboxhud$onStop(BlockPos pos, CallbackInfo ci) {
        ClientState.onSongStopped(pos);
    }
}
