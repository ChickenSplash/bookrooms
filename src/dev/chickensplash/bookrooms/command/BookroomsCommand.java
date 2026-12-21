package dev.chickensplash.bookrooms.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.book.BookNestBlockEntity;
import dev.chickensplash.bookrooms.book.Nests;
import dev.chickensplash.bookrooms.world.Generated;
import dev.chickensplash.bookrooms.world.layout.Galleries;
import dev.chickensplash.bookrooms.world.layout.Layout;
import dev.chickensplash.bookrooms.world.layout.Libraries;
import dev.chickensplash.bookrooms.world.layout.Openings;
import dev.chickensplash.bookrooms.world.layout.Stairs;
import dev.chickensplash.bookrooms.world.layout.Webs;
import dev.chickensplash.bookrooms.world.layout.Zone;
import dev.chickensplash.bookrooms.world.layout.Zones;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
//? if >1.21.1 {
import net.minecraft.commands.arguments.IntegerArgument;
//?} else
//import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerLevel;
//? if >1.21.1 {
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
//?}

/** /bookrooms: where in the Bookrooms you are, and (for operators) where the nearest of each feature is, worked out from the seed. */
public final class BookroomsCommand {
    private BookroomsCommand() {}

    /** /bookrooms: where you are; /bookrooms find: the nearest of a feature, or a nest. */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        //? if >1.21.1 {
        var find = Commands.literal("find").requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)));
        //?} else
        //var find = Commands.literal("find").requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS));
        for (Feature f : Feature.values()) {
            var literal = Commands.literal(f.name().toLowerCase(Locale.ROOT)).executes(c -> find(c.getSource(), f, 0));
            // /bookrooms find gallery <levels>: only galleries that many levels high.
            //? if >1.21.1 {
            if (f == Feature.GALLERY) literal.then(Commands.argument("levels", IntegerArgument.integer(1, Layout.LEVELS))
                .executes(c -> find(c.getSource(), f, IntegerArgument.getInteger(c, "levels"))));
            //?} else {
            /*if (f == Feature.GALLERY) literal.then(Commands.argument("levels", IntegerArgumentType.integer(1, Layout.LEVELS))
                .executes(c -> find(c.getSource(), f, IntegerArgumentType.getInteger(c, "levels"))));
            *///?}
            find.then(literal);
        }
        find.then(Commands.literal("nest").executes(c -> findNest(c.getSource())));
        dispatcher.register(Commands.literal("bookrooms").executes(c -> where(c.getSource())).then(find));
    }

    /** What /bookrooms find looks for. */
    private enum Feature {
        OPENING("big opening"), GALLERY("gallery"), STAIRS("stairwell"), CORRIDOR("corridor stairs"), SPIRAL("spiral staircase"), ENCHANTING("enchanting room"), SPAWNER("cave spider spawner");

        final String title;

        Feature(String title) {
            this.title = title;
        }
    }

    /** Where to stand to see a feature, which way to face, and a few words about it. */
    private record Found(double x, double y, double z, float yaw, String about) {}

    /** Searches regions outward from the player, from the seed alone (no chunks loaded), out to this many regions. */
    private static final int FIND_RADIUS = 25;

    /** The nearest feature to the player; {@code levels} (galleries only) asks for one that many levels high, 0 for any. */
    private static int find(CommandSourceStack source, Feature feature, int levels) {
        double px = source.getPosition().x, pz = source.getPosition().z;
        int prx = Math.floorDiv((int) Math.floor(px), Layout.REGION), prz = Math.floorDiv((int) Math.floor(pz), Layout.REGION);
        Found best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int ring = 0; ring <= FIND_RADIUS; ring++) {
            // Nothing in a further ring can be closer than this.
            if (best != null && (ring - 1) * Layout.REGION > bestDistance) break;
            for (int rx = prx - ring; rx <= prx + ring; rx++) {
                for (int rz = prz - ring; rz <= prz + ring; rz++) {
                    if (Math.max(Math.abs(rx - prx), Math.abs(rz - prz)) != ring) continue;
                    for (Found f : found(feature, rx, rz, levels)) {
                        double d = Math.hypot(f.x - px, f.z - pz);
                        if (d < bestDistance) {
                            bestDistance = d;
                            best = f;
                        }
                    }
                }
            }
        }
        if (best == null) {
            source.sendFailure(Component.literal("No " + feature.title + (levels == 0 ? "" : " " + levels + (levels == 1 ? " level" : " levels") + " high") + " within " + FIND_RADIUS * Layout.REGION + " blocks."));
            return 0;
        }
        Found f = best;
        String at = String.format(Locale.ROOT, "%.1f %.0f %.1f", f.x, f.y, f.z);
        String tp = "/execute in " + Bookrooms.DIMENSION.identifier() + " run tp @s " + at + " " + f.yaw + " 0";
        Component link = Component.literal("[" + at + "]").withStyle(style -> style.withColor(ChatFormatting.GREEN)
            .withClickEvent(click(tp, true)).withHoverEvent(hover("Teleport there")));
        long away = Math.round(bestDistance);
        source.sendSuccess(() -> Component.literal("Nearest " + f.about + ", " + away + " blocks away: ").append(link), false);
        return 1;
    }

    private static List<Found> found(Feature feature, int rx, int rz, int wantLevels) {
        List<Found> out = new ArrayList<>();
        switch (feature) {
            case OPENING -> {
                // On the top level, on the walkway west of the railing, looking east across the hole.
                for (Openings.Opening o : Openings.openings(Generated.seed(), rx, rz)) {
                    out.add(new Found(o.x0() - 0.5, Layout.floorY(o.top()) + 1, o.z0() + o.size() / 2.0, -90,
                        Feature.OPENING.title + " (levels " + (o.top() + 1) + " down to " + (o.gap() + 1) + ", " + o.span()
                            + (o.span() == 1 ? " floor, " : " floors, ") + o.size() + " across)"));
                }
            }
            case GALLERY -> {
                // On the top level, by the west wall (on its balcony, if it has levels), looking east across it.
                for (Galleries.Gallery g : Galleries.galleries(Generated.seed(), rx, rz)) {
                    int levels = g.span() + 1;
                    if (wantLevels != 0 && levels != wantLevels) continue;
                    out.add(new Found(g.x0() + 1.5, Layout.floorY(g.top()) + 1, g.z0() + g.d() / 2.0, -90,
                        Feature.GALLERY.title + (levels == 1 ? " (level " : " (levels ") + (g.gap() + 1) + (levels == 1 ? "" : " to " + (g.top() + 1)) + ", "
                            + (g.w() - 2) + " x " + (g.d() - 2) + (levels == 1 ? "" : ", balconies " + g.balcony() + " wide") + ")"));
                }
            }
            case STAIRS, CORRIDOR -> {
                // At the foot of the stairs, two back, looking up them.
                int[][] step = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
                float[] yaw = {180, -90, 0, 90};
                int kind = feature == Feature.STAIRS ? Stairs.STAIRWELL : Stairs.CORRIDOR;
                for (Stairs.Stair st : Stairs.stairs(Generated.seed(), rx, rz)) {
                    if (st.kind() != kind) continue;
                    int d = st.dir();
                    double half = st.width() / 2.0;
                    double x = st.x0() - 2 * step[d][0] + (d == 0 || d == 2 ? half : 0.5);
                    double z = st.z0() - 2 * step[d][1] + (d == 1 || d == 3 ? half : 0.5);
                    out.add(new Found(x, Layout.floorY(st.gap()) + 1, z, yaw[d], feature.title + " (levels " + (st.gap() + 1) + " up to "
                        + (st.gap() + 2) + (kind == Stairs.CORRIDOR ? ", " + st.width() + " wide" : "") + ")"));
                }
            }
            case SPIRAL -> {
                // Outside the way in, looking through it at the first flight.
                float[] yaw = {180, -90, 0, 90};
                for (Stairs.Stair st : Stairs.stairs(Generated.seed(), rx, rz)) {
                    if (st.kind() != Stairs.SPIRAL) continue;
                    int[] at = st.spiralAt(-1, st.wall() + 2);
                    out.add(new Found(at[0] + 0.5, Layout.floorY(st.gap()) + 1, at[1] + 0.5, yaw[st.spiralDir(0)],
                        feature.title + " (levels " + (st.gap() + 1) + " up to " + (st.gap() + 2) + ", flights " + st.flight() + " wide)"));
                }
            }
            case ENCHANTING -> {
                // Inside the ring, beside the table, looking at it.
                for (Libraries.Library l : Libraries.libraries(Generated.seed(), rx, rz)) {
                    out.add(new Found(l.x0() + 1.5, Layout.floorY(l.level()) + 1, l.z0() + 0.5, 90,
                        Feature.ENCHANTING.title + " (level " + (l.level() + 1) + ")"));
                }
            }
            case SPAWNER -> {
                // Standing on it, in its cobwebs.
                for (int[] s : Webs.spawners(Generated.seed(), rx, rz)) {
                    out.add(new Found(s[1] + 0.5, Layout.floorY(s[0]) + 2, s[2] + 0.5, 0,
                        Feature.SPAWNER.title + " (level " + (s[0] + 1) + ")"));
                }
            }
        }
        return out;
    }

    /** How far /bookrooms find nest looks (among loaded chunks' nests). */
    private static final int NEST_RADIUS = 32;

    private static int findNest(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        BlockPos at = BlockPos.containing(source.getPosition());
        BookNestBlockEntity nearest = null;
        for (BookNestBlockEntity n : Nests.nests(level, source.getPosition(), NEST_RADIUS)) {
            if (nearest == null || n.getBlockPos().distSqr(at) < nearest.getBlockPos().distSqr(at)) nearest = n;
        }
        if (nearest == null) {
            source.sendFailure(Component.literal("No nest within " + NEST_RADIUS + " blocks."));
            return 0;
        }
        BlockPos nest = nearest.getBlockPos();
        int books = nearest.count();
        String pos = nest.getX() + " " + nest.getY() + " " + nest.getZ();
        Component link = Component.literal("[" + pos + "]").withStyle(style -> style.withColor(ChatFormatting.GREEN)
            .withClickEvent(click("/tp @s " + pos, false)).withHoverEvent(hover("Put a teleport there in the chat box")));
        long away = Math.round(Math.sqrt(nest.distSqr(at)));
        source.sendSuccess(() -> Component.literal("Nearest nest (" + books + " books), " + away + " blocks away, in the shelf at ").append(link), false);
        return 1;
    }

    private static int where(CommandSourceStack source) {
        if (source.getLevel().dimension() != Bookrooms.DIMENSION) {
            source.sendSuccess(() -> Component.literal("You're not in the Bookrooms."), false);
            return 0;
        }
        BlockPos pos = BlockPos.containing(source.getPosition());
        int level = Layout.levelOf(pos.getY());
        int rx = Math.floorDiv(pos.getX(), Layout.REGION), rz = Math.floorDiv(pos.getZ(), Layout.REGION);
        Zone zone = Zones.zone(Generated.seed(), rx, rz, level);
        int width = Zones.period(Generated.seed(), rx, rz, level) - 1;
        String floor = Zones.stoneFloor(Generated.seed(), rx, rz, level) ? "stone brick" : "sandstone";
        source.sendSuccess(() -> Component.literal("Bookrooms · level " + (level + 1) + " of " + Layout.LEVELS
            + " · " + zone.title + " · " + width + "-wide corridors · " + floor + " floor"), false);
        return 1;
    }

    /** Clicked, the command runs (or with run false, goes in the chat box). */
    private static ClickEvent click(String command, boolean run) {
        //? if >=1.21.5 {
        return run ? new ClickEvent.RunCommand(command) : new ClickEvent.SuggestCommand(command);
        //?} else
        //return new ClickEvent(run ? ClickEvent.Action.RUN_COMMAND : ClickEvent.Action.SUGGEST_COMMAND, command);
    }

    private static HoverEvent hover(String text) {
        //? if >=1.21.5 {
        return new HoverEvent.ShowText(Component.literal(text));
        //?} else
        //return new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(text));
    }
}
