package dev.mohgworks.jukeboxhud.client;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * What the HUD shows right now.
 *
 * @param icon          the disc (or a jukebox when only the song is known)
 * @param controllable  true when the server has the mod and this jukebox has a playlist chest
 */
public record NowPlaying(BlockPos pos, Component title, ItemStack icon, long elapsedTicks, long lengthTicks,
                         boolean playlist, List<Upcoming> upcoming, int totalUpcoming, boolean controllable) {

    public record Upcoming(ItemStack disc, Component title) {
    }
}
