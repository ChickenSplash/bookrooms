package dev.chickensplash.bookrooms;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Lantern-lit portals between the overworld and the Bookrooms.
 *
 * <p>A frame of bookshelves round an opening 1 to 3 wide and 2 to 3 high (corners optional) opens
 * when a lantern is placed in the opening: the lantern is used up and each opening block gets its
 * own brown glass panel (a vanilla block display tagged {@value #TAG}). Breaking the frame or
 * filling the opening closes it.
 *
 * <p>Portals link by coordinates at 1:1, as nether portals do at 1:8: going through looks for a
 * lit portal within {@value #SEARCH} blocks of the same x and z on the other side (nearest first,
 * then the highest), and builds a matching one if there is none: on level 3 in the Bookrooms, or
 * in the overworld where the ground allows, as the nether does. Players wait {@value #WAIT} ticks
 * in a portal; everything else goes straight through. Known portals are kept in
 * {@code bookrooms-portals.txt} in the world folder.
 */
final class Portals {
    static final String TAG = "bookrooms_portal";
    static final String TAG_Z = "bookrooms_portal_z";
    /** Each panel also carries its portal's tag: this prefix, then x_y_z_w_h_axis of the opening. */
    static final String GROUP = "bookrooms_portal@";
    /** The mod was called Backrooms up to 0.8.0: its panels and list are taken over. */
    private static final String OLD_TAG = "backrooms_portal", OLD_GROUP = "backrooms_portal@", OLD_FILE = "backrooms-portals.txt";
    static final int MAX_WIDTH = 3, MIN_HEIGHT = 2, MAX_HEIGHT = 3;
    static final int SEARCH = 16;
    static final int WAIT = 80;
    /** Portals built in the Bookrooms stand on this level (0-based: level 3 of 5). */
    static final int BOOKROOMS_LEVEL = 2;
    private static final int BROWN = 0x8B5A2B;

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

        AABB box() {
            BlockPos far = at(w - 1, h - 1);
            return new AABB(origin.getX(), origin.getY(), origin.getZ(), far.getX() + 1, far.getY() + 1, far.getZ() + 1);
        }

        /** Standing in the middle of the opening. */
        Vec3 arrival() {
            double x = origin.getX() + (alongZ ? 0.5 : w / 2.0), z = origin.getZ() + (alongZ ? w / 2.0 : 0.5);
            return new Vec3(x, origin.getY(), z);
        }

        String tag() {
            return GROUP + origin.getX() + "_" + origin.getY() + "_" + origin.getZ() + "_" + w + "_" + h + "_" + (alongZ ? "z" : "x");
        }

        String key() {
            return dim.identifier() + " " + tag();
        }

        static Frame parse(ResourceKey<Level> dim, String tag) {
            String[] p = tag.substring(GROUP.length()).split("_");
            return new Frame(dim, new BlockPos(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])),
                Integer.parseInt(p[3]), Integer.parseInt(p[4]), p[5].equals("z"));
        }
    }

    private record Pending(ServerLevel level, BlockPos beside, BlockPos clicked) {}

    private final List<Pending> pending = new ArrayList<>();
    /** Portals open in loaded chunks, refreshed every second. */
    private final List<Frame> open = new ArrayList<>();
    /** Every portal known, loaded or not, by Frame.key(). */
    private final Map<String, Frame> known = new LinkedHashMap<>();
    private MinecraftServer server;
    private Path file;
    /** Ticks each entity has spent in a portal, and entities that must step out before using one again. */
    private final Map<UUID, Integer> inside = new HashMap<>();
    /** Arrival tick: an entity that has just arrived is left alone while it stays in the portal, and for 2 s anyway. */
    private final Map<UUID, Integer> arrived = new HashMap<>();
    private static final int SETTLE = 40;

    void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level instanceof ServerLevel server && linked(server) && player.getItemInHand(hand).getItem() instanceof BlockItem item
                    && item.getBlock() instanceof LanternBlock) {
                // Look at the end of the tick, once the lantern has actually been placed.
                pending.add(new Pending(server, hit.getBlockPos().relative(hit.getDirection()), hit.getBlockPos()));
            }
            return InteractionResult.PASS;
        });
    }

    private static boolean linked(ServerLevel level) {
        return level.dimension() == Level.OVERWORLD || level.dimension() == Bookrooms.DIMENSION;
    }

    void tick(MinecraftServer server) {
        if (file == null) load(server);
        for (Pending p : List.copyOf(pending)) {
            if (!tryOpen(p.level, p.beside)) tryOpen(p.level, p.clicked);
        }
        pending.clear();
        int t = server.getTickCount();
        if (t % 20 == 0) refresh();
        travel();
        if (t % 5 == 0) effects();
    }

    private ServerLevel levelOf(Frame f) {
        return server.getLevel(f.dim);
    }

    // ---- Opening and closing ----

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
                            if (!framed(level, f, pos) || lit(level, f)) continue;
                            level.removeBlock(pos, false);
                            light(level, f);
                            open.add(f);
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
    static boolean framed(Level level, Frame f, BlockPos lantern) {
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
        return level.getBlockState(pos).is(Blocks.BOOKSHELF);
    }

    /** One brown glass panel per opening block, 2 pixels thick, in the middle of the frame, always lit. */
    private void light(ServerLevel level, Frame f) {
        for (int i = 0; i < f.w; i++) {
            for (int j = 0; j < f.h; j++) summon(level, f, f.at(i, j));
        }
        known.put(f.key(), f);
        save();
    }

    private static void summon(ServerLevel level, Frame f, BlockPos cell) {
        String tags = "\"" + TAG + "\",\"" + f.tag() + "\"" + (f.alongZ ? ",\"" + TAG_Z + "\"" : "");
        String translation = f.alongZ ? "[0.4375f,0f,0f]" : "[0f,0f,0.4375f]";
        String scale = f.alongZ ? "[0.125f,1f,1f]" : "[1f,1f,0.125f]";
        String nbt = "{Tags:[" + tags + "],block_state:\"minecraft:brown_stained_glass\",brightness:{block:15,sky:15},"
            + "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:" + translation
            + ",scale:" + scale + "}}";
        MinecraftServer server = level.getServer();
        // Decimal coordinates: whole numbers in a command mean the block's centre.
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level).withSuppressedOutput(),
            "summon minecraft:block_display " + cell.getX() + ".0 " + cell.getY() + ".0 " + cell.getZ() + ".0 " + nbt);
    }

    private static BlockPos cellOf(Entity panel) {
        return BlockPos.containing(panel.position().add(0.01, 0.01, 0.01));
    }

    /** Every second: group the panels in loaded chunks by portal, close portals whose frame has gone, tidy strays. */
    private void refresh() {
        open.clear();
        for (ServerLevel level : server.getAllLevels()) {
            Map<String, List<Entity>> groups = new LinkedHashMap<>();
            for (Entity panel : level.getEntities(EntityTypes.BLOCK_DISPLAY, e -> e.entityTags().contains(OLD_TAG))) {
                // A panel from before the rename (or from 0.6 and 0.7, one per 1 x 2 portal): relight it the new way.
                String old = panel.entityTags().stream().filter(s -> s.startsWith(OLD_GROUP)).findFirst().orElse(null);
                Frame f = old != null ? Frame.parse(level.dimension(), GROUP + old.substring(OLD_GROUP.length()))
                    : new Frame(level.dimension(), cellOf(panel), 1, 2, panel.entityTags().contains(OLD_TAG + "_z"));
                panel.discard();
                if (linked(level) && framed(level, f, null) && !lit(level, f)) light(level, f);
            }
            for (Entity panel : level.getEntities(EntityTypes.BLOCK_DISPLAY, e -> e.entityTags().contains(TAG))) {
                String group = panel.entityTags().stream().filter(s -> s.startsWith(GROUP)).findFirst().orElse(null);
                if (group == null) {
                    panel.discard();
                    continue;
                }
                groups.computeIfAbsent(group, g -> new ArrayList<>()).add(panel);
            }
            for (Map.Entry<String, List<Entity>> g : groups.entrySet()) {
                Frame f = Frame.parse(level.dimension(), g.getKey());
                if (!framed(level, f, null)) {
                    close(level, f, g.getValue());
                    continue;
                }
                // Drop duplicates (two panels in one block).
                Set<BlockPos> cells = new HashSet<>();
                for (Entity panel : g.getValue()) {
                    if (!cells.add(cellOf(panel))) panel.discard();
                }
                if (known.putIfAbsent(f.key(), f) == null) save();
                open.add(f);
            }
        }
    }

    private void close(ServerLevel level, Frame f, List<Entity> panels) {
        panels.forEach(Entity::discard);
        if (known.remove(f.key()) != null) save();
        level.playSound(null, f.at(0, 0), SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.8f, 0.6f);
    }

    /** Brown dust drifting off both faces of every panel, and a low hum now and then. */
    private void effects() {
        for (Frame f : open) {
            ServerLevel level = levelOf(f);
            if (level == null) continue;
            Direction n = f.across();
            for (int i = 0; i < f.w; i++) {
                for (int j = 0; j < f.h; j++) {
                    Vec3 c = Vec3.atCenterOf(f.at(i, j));
                    for (int side : new int[] {-1, 1}) {
                        if (level.getRandom().nextInt(3) != 0) continue;
                        Vec3 p = c.add(n.getStepX() * 0.6 * side, 0, n.getStepZ() * 0.6 * side);
                        level.sendParticles(new DustParticleOptions(BROWN, 1.2f), p.x, p.y, p.z, 1,
                            f.alongZ ? 0.05 : 0.35, 0.4, f.alongZ ? 0.35 : 0.05, 0);
                    }
                }
            }
            if (level.getRandom().nextInt(16) == 0) {
                level.playSound(null, f.at(0, 0), SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 0.25f, 0.5f);
            }
        }
    }

    // ---- Travel ----

    private void travel() {
        Set<UUID> now = new HashSet<>();
        Map<Entity, Frame> ready = new LinkedHashMap<>();
        Set<UUID> counted = new HashSet<>();
        for (Frame f : List.copyOf(open)) {
            ServerLevel level = levelOf(f);
            if (level == null) continue;
            for (Entity e : level.getEntities((Entity) null, f.box(), e -> !(e instanceof Display) && !e.isSpectator())) {
                Entity root = e.getRootVehicle();
                now.add(e.getUUID());
                now.add(root.getUUID());
                if (!counted.add(root.getUUID()) || arrived.containsKey(root.getUUID())) continue;
                boolean player = root instanceof Player || root.getPassengers().stream().anyMatch(p -> p instanceof Player);
                int ticks = inside.merge(root.getUUID(), 1, Integer::sum);
                if (player && ticks == 1) {
                    level.playSound(null, root.blockPosition(), SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 0.5f, 0.7f);
                }
                if (ticks >= (player ? WAIT : 1) && root.canUsePortal(false)) ready.put(root, f);
            }
        }
        for (Map.Entry<Entity, Frame> go : ready.entrySet()) {
            Entity e = go.getKey();
            if (e.isRemoved()) continue;
            Frame to = destination(go.getValue());
            if (to == null) continue;
            TeleportTransition t = new TeleportTransition(levelOf(to), to.arrival(), Vec3.ZERO, e.getYRot(), e.getXRot(),
                e instanceof Player ? TeleportTransition.PLAY_PORTAL_SOUND : TeleportTransition.PLACE_PORTAL_TICKET);
            e.teleport(t);
            arrived.put(e.getUUID(), server.getTickCount());
            inside.remove(e.getUUID());
        }
        inside.keySet().retainAll(now);
        int tick = server.getTickCount();
        arrived.entrySet().removeIf(a -> !now.contains(a.getKey()) && tick - a.getValue() > SETTLE);
    }

    /** The portal on the other side: a lit one near the same x and z, or a new one. */
    private Frame destination(Frame from) {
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
            if (framed(level, f, null)) {
                relightIfDark(level, f);
                return f;
            }
            known.remove(f.key());
            save();
        }
        Frame made = dim == Bookrooms.DIMENSION ? buildInBookrooms(level, from) : buildInOverworld(level, from);
        light(level, made);
        open.add(made);
        return made;
    }

    private static long sq(long v) {
        return v * v;
    }

    private static boolean lit(ServerLevel level, Frame f) {
        return !level.getEntities(EntityTypes.BLOCK_DISPLAY, f.box().inflate(0.1), e -> e.entityTags().contains(f.tag())).isEmpty();
    }

    /** A known, framed portal whose panels were removed (say with /kill) gets them back. */
    private static void relightIfDark(ServerLevel level, Frame f) {
        if (!lit(level, f)) {
            for (int i = 0; i < f.w; i++) {
                for (int j = 0; j < f.h; j++) summon(level, f, f.at(i, j));
            }
        }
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
        y = Math.max(level.getMinY() + 2, Math.min(y, level.getMaxY() - from.h - 3));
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
        if (f.origin.getY() + f.h + 1 >= level.getMaxY() || f.origin.getY() - 1 <= level.getMinY()) return false;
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
        if (!level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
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

    private void load(MinecraftServer server) {
        this.server = server;
        file = server.getWorldPath(LevelResource.ROOT).resolve("bookrooms-portals.txt");
        known.clear();
        Path old = server.getWorldPath(LevelResource.ROOT).resolve(OLD_FILE);
        boolean migrate = !Files.exists(file) && Files.exists(old);
        if (!Files.exists(file) && !migrate) return;
        try {
            for (String line : Files.readAllLines(migrate ? old : file)) {
                String[] p = line.trim().split(" ");
                if (p.length != 2) continue;
                if (migrate) {
                    // Overworld portals carry over; the old dimension's portals went with it.
                    if (!p[0].equals("minecraft:overworld") || !p[1].startsWith(OLD_GROUP)) continue;
                    p[1] = GROUP + p[1].substring(OLD_GROUP.length());
                }
                ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, Identifier.parse(p[0]));
                Frame f = Frame.parse(dim, p[1]);
                known.put(f.key(), f);
            }
            if (migrate) save();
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
