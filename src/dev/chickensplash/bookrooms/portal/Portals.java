package dev.chickensplash.bookrooms.portal;

import dev.chickensplash.bookrooms.compat.Compat;
import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.world.Generated;
import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.world.layout.Layout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
//? if >=1.21.2
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.PortalShape;
//? if >=1.21
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Lantern-lit portals between the overworld and the Bookrooms.
 *
 * <p>A frame of bookshelves round an opening 1 to 3 wide and 2 to 3 high (corners optional) opens
 * when a lantern is placed in the opening: the lantern is used up and the opening fills with
 * {@link PortalBlock}, which then works like a nether portal, closing when the frame breaks.
 *
 * <p>Portals link by coordinates at 1:1, as nether portals do at 1:8: going through looks for a
 * lit portal within {@value #SEARCH} blocks of the same x and z on the other side (nearest first,
 * then the highest), and builds a matching one if there is none: on level 3 in the Bookrooms, or
 * in the overworld where the ground allows, as the nether does. Known portals are kept in
 * {@code bookrooms-portals.txt} in the world folder.
 */
public final class Portals {
    static final int MAX_WIDTH = 3, MIN_HEIGHT = 2, MAX_HEIGHT = 3;
    static final int SEARCH = 16;
    /** Portals built in the Bookrooms stand on this level (0-based: level 3 of 5). */
    static final int BOOKROOMS_LEVEL = 2;
    /** Placing portal blocks: tell clients, but don't let half a portal see itself and collapse. */
    private static final int QUIET = 2 | 16;

    /**
     * An opening: its lowest, most westerly or northerly block, its size, and whether it runs along
     * z (frame sides north and south of it, walked through east to west) or along x.
     */
    record Frame(ResourceKey<Level> dim, BlockPos origin, int w, int h, boolean alongZ) {
        Direction along() {
            return alongZ ? Direction.SOUTH : Direction.EAST;
        }

        Direction across() {
            return alongZ ? Direction.EAST : Direction.SOUTH;
        }

        BlockPos at(int i, int j) {
            return origin.relative(along(), i).above(j);
        }

        BlockPos at(int i, int j, int d) {
            return at(i, j).relative(across(), d);
        }

        /** Standing in the middle of the opening. */
        Vec3 arrival() {
            double x = origin.getX() + (alongZ ? 0.5 : w / 2.0), z = origin.getZ() + (alongZ ? w / 2.0 : 0.5);
            return new Vec3(x, origin.getY(), z);
        }

        /** One line of the list: dimension x y z w h axis. */
        String key() {
            return dim.identifier() + " " + origin.getX() + " " + origin.getY() + " " + origin.getZ() + " " + w + " " + h
                + " " + (alongZ ? "z" : "x");
        }

        static Frame parse(String line) {
            String[] p = line.trim().split(" ");
            if (p.length != 7) return null;
            ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, Compat.id(p[0]));
            return new Frame(dim, new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3])),
                Integer.parseInt(p[4]), Integer.parseInt(p[5]), p[6].equals("z"));
        }
    }

    private record Pending(ServerLevel level, BlockPos beside, BlockPos clicked) {}

    private final List<Pending> pending = new ArrayList<>();
    /** Every portal known, loaded or not, by Frame.key(). */
    private final Map<String, Frame> known = new LinkedHashMap<>();
    private Path file;

    /** A block used with an item: a lantern placed in a linked dimension may light a portal. */
    public void used(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel server && linked(server) && player.getItemInHand(hand).getItem() instanceof BlockItem item
                && item.getBlock() instanceof LanternBlock) {
            // Look at the end of the tick, once the lantern has actually been placed.
            pending.add(new Pending(server, hit.getBlockPos().relative(hit.getDirection()), hit.getBlockPos()));
        }
    }

    private static boolean linked(ServerLevel level) {
        return level.dimension() == Level.OVERWORLD || level.dimension() == Bookrooms.DIMENSION;
    }

    public void tick(MinecraftServer server) {
        if (file == null) load(server);
        for (Pending p : pending) {
            if (!tryOpen(p.level, p.beside)) tryOpen(p.level, p.clicked);
        }
        pending.clear();
    }

    // ---- Opening ----

    /** If a lantern at pos sits in a framed opening, use it up and open the portal. Largest frames first. */
    private boolean tryOpen(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockState(pos).getBlock() instanceof LanternBlock)) return false;
        for (int w = MAX_WIDTH; w >= 1; w--) {
            for (int h = MAX_HEIGHT; h >= MIN_HEIGHT; h--) {
                for (boolean alongZ : new boolean[] {false, true}) {
                    Direction along = alongZ ? Direction.SOUTH : Direction.EAST;
                    for (int i = 0; i < w; i++) {
                        for (int j = 0; j < h; j++) {
                            Frame f = new Frame(level.dimension(), pos.relative(along, -i).below(j), w, h, alongZ);
                            if (!framed(level, f, pos)) continue;
                            level.removeBlock(pos, false);
                            light(level, f);
                            level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1f, 0.7f);
                            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f, 0.6f);
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    /** Bookshelves below, above and either side of an opening that is empty (bar the lantern being placed). */
    private static boolean framed(Level level, Frame f, BlockPos lantern) {
        for (int i = 0; i < f.w; i++) {
            for (int j = 0; j < f.h; j++) {
                BlockPos p = f.at(i, j);
                if (!p.equals(lantern) && !level.getBlockState(p).isAir()) return false;
            }
            if (!shelf(level, f.at(i, -1)) || !shelf(level, f.at(i, f.h))) return false;
        }
        for (int j = 0; j < f.h; j++) {
            if (!shelf(level, f.at(-1, j)) || !shelf(level, f.at(f.w, j))) return false;
        }
        return true;
    }

    private static boolean shelf(Level level, BlockPos pos) {
        return Generated.isShelf(level.getBlockState(pos));
    }

    private static BlockState portalState(boolean alongZ) {
        return Content.portalBlock().defaultBlockState()
            .setValue(NetherPortalBlock.AXIS, alongZ ? Direction.Axis.Z : Direction.Axis.X);
    }

    /** Fill the opening with portal blocks and remember the portal. */
    private void light(ServerLevel level, Frame f) {
        BlockState portal = portalState(f.alongZ);
        for (int i = 0; i < f.w; i++) {
            for (int j = 0; j < f.h; j++) level.setBlock(f.at(i, j), portal, QUIET);
        }
        remember(f);
    }

    private static boolean lit(Level level, Frame f) {
        BlockState portal = portalState(f.alongZ);
        for (int i = 0; i < f.w; i++) {
            for (int j = 0; j < f.h; j++) {
                if (level.getBlockState(f.at(i, j)) != portal) return false;
            }
        }
        return true;
    }

    /** The whole portal a portal block belongs to. */
    private static Frame frameAt(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Content.portalBlock())) return null;
        boolean alongZ = state.getValue(NetherPortalBlock.AXIS) == Direction.Axis.Z;
        Direction along = alongZ ? Direction.SOUTH : Direction.EAST;
        BlockPos o = pos;
        while (level.getBlockState(o.relative(along, -1)) == state) o = o.relative(along, -1);
        while (level.getBlockState(o.below()) == state) o = o.below();
        int w = 1, h = 1;
        while (w < MAX_WIDTH && level.getBlockState(o.relative(along, w)) == state) w++;
        while (h < MAX_HEIGHT && level.getBlockState(o.above(h)) == state) h++;
        return new Frame(level.dimension(), o, w, h, alongZ);
    }

    // ---- Travel ----

    /** Where an entity standing in the portal block at pos goes, as the nether portal works it out. */
    //? if >=1.21 {
    TeleportTransition destination(ServerLevel level, Entity entity, BlockPos pos) {
    //?} else
    //public net.minecraft.world.level.portal.PortalInfo destination(ServerLevel level, Entity entity, BlockPos pos) {
        Frame from = frameAt(level, pos);
        if (from == null || !linked(level)) return null;
        remember(from);
        Frame to = destination(level.getServer(), from);
        if (to == null) return null;
        ServerLevel there = level.getServer().getLevel(to.dim);
        //? if >=1.21 {
        Vec3 arrival = PortalShape.findCollisionFreePosition(to.arrival(), there, entity, entity.getDimensions(entity.getPose()));
        //?} else
        //Vec3 arrival = freePosition(to.arrival(), there, entity, entity.getDimensions(entity.getPose()));
        // Keep the entity's motion and its heading relative to the portal.
        float turn = from.alongZ == to.alongZ ? 0 : 90;
        //? if >=1.21.2 {
        return new TeleportTransition(there, arrival, Vec3.ZERO, turn, 0, Relative.union(Relative.DELTA, Relative.ROTATION),
            TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET));
        //?} else if >=1.21 {
        /*return new TeleportTransition(there, arrival, entity.getDeltaMovement(), entity.getYRot() + turn, entity.getXRot(),
            TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET));
        *///?} else {
        /*// Its chunk stays loaded a while, as at a nether portal (where the game's portal finder does this).
        BlockPos at = BlockPos.containing(arrival);
        there.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL, new net.minecraft.world.level.ChunkPos(at), 3, at);
        return new net.minecraft.world.level.portal.PortalInfo(arrival, entity.getDeltaMovement(), entity.getYRot() + turn, entity.getXRot());
        *///?}
    }
    //? if <1.21 {

    /*// The level on the other side of a portal in this one.
    public ServerLevel otherSide(ServerLevel level) {
        return level.getServer().getLevel(level.dimension() == Bookrooms.DIMENSION ? Level.OVERWORLD : Bookrooms.DIMENSION);
    }

    // Where near this spot the entity fits, as the game's own portals place it (PortalShape keeps this to itself in 1.20.1).
    private static Vec3 freePosition(Vec3 at, ServerLevel level, Entity entity, net.minecraft.world.entity.EntityDimensions size) {
        if (size.width > 4 || size.height > 4) return at;
        double half = size.height / 2.0;
        Vec3 centre = at.add(0, half, 0);
        var shape = net.minecraft.world.phys.shapes.Shapes.create(net.minecraft.world.phys.AABB.ofSize(centre, size.width, 0, size.width)
            .expandTowards(0, 1, 0).inflate(1.0E-6));
        return level.findFreePosition(entity, shape, centre, size.width, size.height, size.width).map(v -> v.subtract(0, half, 0)).orElse(at);
    }
    *///?}

    /** The portal on the other side: a lit one near the same x and z, or a new one. */
    private Frame destination(MinecraftServer server, Frame from) {
        ResourceKey<Level> dim = from.dim == Bookrooms.DIMENSION ? Level.OVERWORLD : Bookrooms.DIMENSION;
        ServerLevel level = server.getLevel(dim);
        if (level == null) return null;
        int x = from.origin.getX(), z = from.origin.getZ();
        List<Frame> near = new ArrayList<>();
        for (Frame f : known.values()) {
            if (f.dim == dim && Math.abs(f.origin.getX() - x) <= SEARCH && Math.abs(f.origin.getZ() - z) <= SEARCH) near.add(f);
        }
        // Nearest in x and z first; at the same distance, the highest.
        near.sort(Comparator.comparingLong((Frame f) -> sq(f.origin.getX() - x) + sq(f.origin.getZ() - z))
            .thenComparingInt(f -> -f.origin.getY()));
        for (Frame f : near) {
            level.getChunk(f.origin);
            if (lit(level, f)) return f;
            forget(f);
        }
        // The shelves a new portal carves out of the maze are the mod's doing, not anyone's vandalism: no Archivists for them.
        Frame[] made = new Frame[1];
        dev.chickensplash.bookrooms.archivist.Archivists.uncounted(() -> {
            made[0] = dim == Bookrooms.DIMENSION ? buildInBookrooms(level, from) : buildInOverworld(level, from);
            light(level, made[0]);
        });
        return made[0];
    }

    private static long sq(long v) {
        return v * v;
    }

    /** Same x and z, standing on level 3's floor, carved out of whatever maze is there. */
    private static Frame buildInBookrooms(ServerLevel level, Frame from) {
        int floor = Layout.floorY(BOOKROOMS_LEVEL);
        Frame f = new Frame(level.dimension(), new BlockPos(from.origin.getX(), floor + 1, from.origin.getZ()), from.w, from.h, from.alongZ);
        level.getChunk(f.origin);
        BlockState sandstone = Blocks.SANDSTONE.defaultBlockState();
        for (int i = -1; i <= f.w; i++) {
            for (int d = -2; d <= 2; d++) {
                for (int j = 0; j < 4; j++) clear(level, f.at(i, j, d));
                BlockPos under = f.at(i, -1, d);
                if (!level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)) level.setBlockAndUpdate(under, sandstone);
            }
        }
        frame(level, f);
        return f;
    }

    /**
     * Like the nether: the nearest spot within SEARCH blocks with sturdy dry ground and room for the
     * frame and a block either side of it, on the surface; otherwise at the same x and z, on a
     * small bookshelf platform with room cleared round it.
     */
    private static Frame buildInOverworld(ServerLevel level, Frame from) {
        int x0 = from.origin.getX(), z0 = from.origin.getZ();
        // Heights read as the bottom of the world in chunks that aren't loaded yet.
        for (int cx = (x0 - SEARCH - 4) >> 4; cx <= (x0 + SEARCH + 4) >> 4; cx++) {
            for (int cz = (z0 - SEARCH - 4) >> 4; cz <= (z0 + SEARCH + 4) >> 4; cz++) level.getChunk(cx, cz);
        }
        List<int[]> spots = new ArrayList<>();
        for (int dx = -SEARCH; dx <= SEARCH; dx++) {
            for (int dz = -SEARCH; dz <= SEARCH; dz++) spots.add(new int[] {dx, dz});
        }
        spots.sort(Comparator.comparingInt(s -> s[0] * s[0] + s[1] * s[1]));
        for (int[] s : spots) {
            int x = x0 + s[0], z = z0 + s[1];
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            Frame f = new Frame(level.dimension(), new BlockPos(x, y, z), from.w, from.h, from.alongZ);
            if (fits(level, f)) {
                for (int i = -1; i <= f.w; i++) {
                    for (int d = -1; d <= 1; d++) {
                        for (int j = 0; j <= f.h; j++) clear(level, f.at(i, j, d));
                    }
                }
                frame(level, f);
                return f;
            }
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x0, z0);
        y = Math.max(Compat.minY(level) + 2, Math.min(y, Compat.maxY(level) - from.h - 3));
        Frame f = new Frame(level.dimension(), new BlockPos(x0, y, z0), from.w, from.h, from.alongZ);
        for (int i = -1; i <= f.w; i++) {
            for (int d = -1; d <= 1; d++) {
                level.setBlockAndUpdate(f.at(i, -1, d), Blocks.BOOKSHELF.defaultBlockState());
                for (int j = 0; j <= f.h + 1; j++) clear(level, f.at(i, j, d));
            }
        }
        frame(level, f);
        return f;
    }

    /** Ground under the frame and a block either side is sturdy and dry, and the space above is free. */
    private static boolean fits(ServerLevel level, Frame f) {
        if (f.origin.getY() + f.h + 1 >= Compat.maxY(level) || f.origin.getY() - 1 <= Compat.minY(level)) return false;
        for (int i = -1; i <= f.w; i++) {
            for (int d = -1; d <= 1; d++) {
                BlockPos ground = f.at(i, -1, d);
                if (!level.getWorldBorder().isWithinBounds(ground)) return false;
                BlockState g = level.getBlockState(ground);
                if (!g.isFaceSturdy(level, ground, Direction.UP) || !g.getFluidState().isEmpty()) return false;
                for (int j = 0; j <= f.h; j++) {
                    BlockState above = level.getBlockState(f.at(i, j, d));
                    if (!above.canBeReplaced() || !above.getFluidState().isEmpty()) return false;
                }
            }
        }
        return true;
    }

    private static void clear(ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
    }

    /** Bookshelves all round the opening, corners included; the bottom row replaces the ground. */
    private static void frame(ServerLevel level, Frame f) {
        BlockState shelf = Blocks.BOOKSHELF.defaultBlockState();
        for (int i = -1; i <= f.w; i++) {
            for (int j = -1; j <= f.h; j++) {
                boolean edge = i == -1 || i == f.w || j == -1 || j == f.h;
                if (edge) level.setBlockAndUpdate(f.at(i, j), shelf);
                else clear(level, f.at(i, j));
            }
        }
    }

    // ---- The list of known portals ----

    private void remember(Frame f) {
        if (known.putIfAbsent(f.key(), f) == null) save();
    }

    private void forget(Frame f) {
        if (known.remove(f.key()) != null) save();
    }

    private void load(MinecraftServer server) {
        file = server.getWorldPath(LevelResource.ROOT).resolve("bookrooms-portals.txt");
        known.clear();
        if (!Files.exists(file)) return;
        try {
            for (String line : Files.readAllLines(file)) {
                Frame f = Frame.parse(line);
                if (f != null) known.put(f.key(), f);
            }
        } catch (IOException | RuntimeException e) {
            Bookrooms.LOG.warn("Could not read {}: {}", file, e.toString());
        }
    }

    private void save() {
        if (file == null) return;
        StringBuilder sb = new StringBuilder();
        for (String key : known.keySet()) sb.append(key).append('\n');
        try {
            Files.writeString(file, sb);
        } catch (IOException e) {
            Bookrooms.LOG.warn("Could not write {}: {}", file, e.toString());
        }
    }
}
