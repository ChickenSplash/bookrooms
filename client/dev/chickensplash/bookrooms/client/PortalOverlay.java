package dev.chickensplash.bookrooms.client;

import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.Bookrooms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Which portal's texture the game draws over the screen: while a player waits in a portal, and on
 * the loading screen after going through. The game always asks for the nether portal's; the mixins
 * pass that request through {@link #pick}, which answers with ours after a Bookrooms portal.
 */
public final class PortalOverlay {
    private static volatile boolean ours;

    private PortalOverlay() {}

    /** The block at a corner of the player's box: its lowest one, or its highest. */
    private static BlockPos corner(LocalPlayer player, boolean highest) {
        var box = player.getBoundingBox();
        return highest ? BlockPos.containing(box.maxX, box.maxY, box.maxZ) : BlockPos.containing(box.minX, box.minY, box.minZ);
    }


    /** The overlay while waiting: note which portal the player is standing in, if any, then pick. */
    public static BlockState waiting(BlockState vanilla) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            for (BlockPos pos : BlockPos.betweenClosed(corner(player, false), corner(player, true))) {
                BlockState state = player.level().getBlockState(pos);
                if (state.is(Content.portalBlock())) {
                    ours = true;
                    break;
                }
                if (state.is(Blocks.NETHER_PORTAL)) {
                    ours = false;
                    break;
                }
            }
        }
        return pick(vanilla);
    }

    /** A change of dimension: true if it goes to or from the Bookrooms, so it gets the portal loading screen. */
    public static boolean travelling(ResourceKey<Level> from, ResourceKey<Level> to) {
        if (from == Bookrooms.DIMENSION || to == Bookrooms.DIMENSION) {
            ours = true;
            return true;
        }
        if (from == Level.NETHER || to == Level.NETHER) ours = false;
        return false;
    }

    public static BlockState pick(BlockState vanilla) {
        return ours ? Content.portalBlock().defaultBlockState() : vanilla;
    }
}
