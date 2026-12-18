package dev.mohgworks.jukeboxhud.server;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxPlayable;

/** Turns a disc into the song's name, e.g. "C418 - cat". */
public final class SongNames {
    private SongNames() {
    }

    public static Component of(ItemStack stack) {
        JukeboxPlayable playable = stack.get(DataComponents.JUKEBOX_PLAYABLE);
        if (playable != null) {
            return playable.song().value().description().copy();
        }
        return stack.getHoverName();
    }
}
