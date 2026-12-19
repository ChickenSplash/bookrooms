package dev.chickensplash.bookrooms.mob;

import dev.chickensplash.bookrooms.Bookrooms;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The book staff (working name; the "bookmark wand" picture, painted by tools/staff.py). Used on a wild flying book it claims it for good, angry
 * or not, for one use of the staff; used while sneaking on one of the player's own books it moves it to
 * the next {@link BookEntity.Mode}. Held down anywhere else (the air, a block, one of their books without
 * sneaking) it charges for CHARGE_TICKS, drawing glyphs in from a sphere of CHARGE_RANGE round the player,
 * and then tells all their books in that sphere, flying or resting in nests, the same mode: the one after
 * the mode most of them are in. Let go early and nothing happens. Used on a nest it does the same to every book inside: claiming its wild books
 * costs a use each (as many as the staff has left), and the player's own books there all change mode
 * together. 250 uses, as an iron tool; takes Unbreaking and Mending. Like an elytra it never breaks: on its
 * last point it is worn out and won't claim or craft until it is mended (it still changes modes and shows
 * nests, which cost nothing).
 *
 * <p>Held in either hand it shows its holder (only) the nests and flying books within REVEAL_RANGE with
 * enchanting glyphs: white ones drifting out of every open face of nests of wild books (as they drift from
 * bookshelves to an enchanting table) and drawn in to wild books, and the same in the books' ribbon colours
 * for the holder's own nests and books (see {@link Bookrooms#GLYPH}). Living lanterns show the same way,
 * with half as many white glyphs. Particles, so walls hide them.
 */
public final class BookStaffItem extends Item {
    /** How far from its holder the staff shows nests, and how often (ticks). */
    private static final double REVEAL_RANGE = 24;
    public static final int REVEAL_EVERY = 10;

    /** The charged staff: how long it is held (2 seconds) and how far its order reaches. */
    private static final int CHARGE_TICKS = 40;
    private static final double CHARGE_RANGE = 7;

    public BookStaffItem(Properties properties) {
        super(properties);
    }

    /** Uses left before it is worn out (one point short of breaking, as an elytra). */
    public static int usesLeft(ItemStack stack) {
        return Math.max(0, stack.getMaxDamage() - stack.getDamageValue() - 1);
    }

    /**
     * After a finished charge, a player must let go before charging again (unlike eating). Held down, the game
     * tries to use the item again every 4 ticks; a try within RELEASE_TICKS of the last one is still the same
     * press. Kept on each side (the client and the server each have their own player), so neither starts one.
     */
    private static final java.util.Map<Player, Integer> HELD = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final int RELEASE_TICKS = 6;

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        Integer last = HELD.get(player);
        if (last != null) {
            if (player.tickCount - last <= RELEASE_TICKS) {
                HELD.put(player, player.tickCount);
                return InteractionResult.FAIL;
            }
            HELD.remove(player);
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return CHARGE_TICKS;
    }

    /** Raised overhead, as a trident. */
    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.TRIDENT;
    }

    /** The player's books within CHARGE_RANGE, flying. */
    private static java.util.List<BookEntity> books(ServerLevel level, Player player) {
        return level.getEntitiesOfClass(BookEntity.class, player.getBoundingBox().inflate(CHARGE_RANGE),
            book -> book.ownedBy(player) && book.distanceToSqr(player) <= CHARGE_RANGE * CHARGE_RANGE);
    }

    /** Their nests within CHARGE_RANGE (of the nest's centre). */
    private static java.util.List<BookNestBlockEntity> nests(ServerLevel level, Player player) {
        return Nests.nests(level, player.position(), CHARGE_RANGE).stream()
            .filter(nest -> player.getUUID().equals(nest.owner())).toList();
    }

    /** The mode a charge tells them: the one after the mode most of them are in (ties: the earlier mode). Null with no books. */
    private static BookEntity.Mode order(java.util.List<BookEntity> books, java.util.List<BookNestBlockEntity> nests, Player player) {
        int[] count = new int[BookEntity.Mode.values().length];
        for (BookEntity book : books) count[book.mode().ordinal()]++;
        for (BookNestBlockEntity nest : nests) for (BookEntity.Mode m : nest.modes(player.getUUID())) count[m.ordinal()]++;
        int most = -1;
        for (int i = 0; i < count.length; i++) if (count[i] > 0 && (most < 0 || count[i] > count[most])) most = i;
        return most < 0 ? null : BookEntity.Mode.values()[most].next();
    }

    private static int total(java.util.List<BookEntity> books, java.util.List<BookNestBlockEntity> nests) {
        return books.size() + nests.stream().mapToInt(BookNestBlockEntity::count).sum();
    }

    /** While charging: glyphs drawn in from the sphere, motes on the books it will reach, and what it will do above the hotbar. */
    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        // The charge is ending: from now the press has to end before the next.
        if (remaining <= 1 && user instanceof Player p) HELD.put(p, p.tickCount);
        if (!(level instanceof ServerLevel server) || !(user instanceof ServerPlayer player)) return;
        var random = server.getRandom();
        Vec3 centre = player.position().add(0, player.getBbHeight() / 2, 0);
        // Glyphs fly from where they start (target + speed) to the target: from points on the sphere in towards the player.
        for (int i = 0; i < 6; i++) {
            double y = random.nextDouble() * 2 - 1, a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(1 - y * y);
            Vec3 out = new Vec3(r * Math.cos(a), y, r * Math.sin(a)).scale(CHARGE_RANGE);
            Vec3 to = centre.add(out.scale(0.75));
            Vec3 v = out.scale(0.25);
            server.sendParticles(ParticleTypes.ENCHANT, true, true, to.x, to.y, to.z, 0, v.x, v.y, v.z, 1);
        }
        if (remaining % 4 != 0) return;
        var books = books(server, player);
        var nests = nests(server, player);
        // What it will reach: its books draw in glyphs in their colours, its nests give them out.
        for (BookEntity book : books) for (int i = 0; i < 2; i++) bookGlyph(server, null, book, ribbon(book));
        for (BookNestBlockEntity nest : nests) nestGlyphs(server, null, nest, nest.ribbons());
        if (remaining % 10 == 0) {
            BookEntity.Mode to = order(books, nests, player);
            player.sendOverlayMessage(to == null ? Component.translatable("bookrooms.staff.no_books", (int) CHARGE_RANGE)
                : Component.translatable("bookrooms.staff.charging", Component.translatable(to.key()), total(books, nests)));
        }
    }

    /** Held for CHARGE_TICKS: every book of theirs in reach gets the same mode. */
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!(level instanceof ServerLevel server) || !(user instanceof ServerPlayer player)) return stack;
        var books = books(server, player);
        var nests = nests(server, player);
        BookEntity.Mode to = order(books, nests, player);
        if (to == null) {
            player.sendOverlayMessage(Component.translatable("bookrooms.staff.no_books", (int) CHARGE_RANGE));
            return stack;
        }
        int total = total(books, nests);
        for (BookEntity book : books) {
            book.setMode(to);
            changed(server, book.position());
        }
        for (BookNestBlockEntity nest : nests) {
            changed(server, Vec3.atCenterOf(nest.getBlockPos()));
            nest.setModes(server, to);
        }
        Vec3 at = player.position().add(0, 1, 0);
        server.sendParticles(ParticleTypes.ENCHANT, at.x, at.y, at.z, 60, 0.6, 0.8, 0.6, 1.2);
        server.playSound(null, at.x, at.y, at.z, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.7f, 0.9f);
        player.sendOverlayMessage(Component.translatable("bookrooms.staff.mode_area", total, Component.translatable(to.key())));
        return stack;
    }

    /** Every REVEAL_EVERY ticks, for each player (from Bookrooms.tick): the nests and books round them, if they hold a staff. */
    public static void reveal(ServerPlayer player) {
        if (!(player.getMainHandItem().getItem() instanceof BookStaffItem || player.getOffhandItem().getItem() instanceof BookStaffItem)
            || player.isSpectator() || !(player.level() instanceof ServerLevel level)) return;
        for (BookNestBlockEntity nest : Nests.nests(level, player.position(), REVEAL_RANGE)) {
            java.util.UUID owner = nest.owner();
            if (owner == null) nestGlyphs(level, player, nest, java.util.List.of());
            else if (owner.equals(player.getUUID())) nestGlyphs(level, player, nest, nest.ribbons());
        }
        // A living lantern gives itself away the same way, more faintly: one white glyph a face.
        for (LivingLanternBlockEntity lantern : Nests.near(level, player.position(), REVEAL_RANGE, LivingLanternBlockEntity.class)) {
            blockGlyphs(level, player, lantern.getBlockPos(), java.util.List.of(), 1);
        }
        for (BookEntity book : level.getEntitiesOfClass(BookEntity.class, player.getBoundingBox().inflate(REVEAL_RANGE),
                book -> book.distanceToSqr(player) <= REVEAL_RANGE * REVEAL_RANGE)) {
            if (!book.isOwned()) bookGlyph(level, player, book, null);
            else if (book.ownedBy(player)) bookGlyph(level, player, book, ribbon(book));
        }
    }

    /** A claimed book's ribbon colour. */
    private static net.minecraft.world.item.DyeColor ribbon(BookEntity book) {
        return net.minecraft.world.item.DyeColor.byId(Math.max(0, book.ribbonColour()));
    }

    /** White glyphs for wild books (none given), else glyphs in the books' ribbon colours. */
    private static net.minecraft.core.particles.ParticleOptions glyph(java.util.List<net.minecraft.world.item.DyeColor> colours, net.minecraft.util.RandomSource random) {
        return colours.isEmpty() ? ParticleTypes.ENCHANT : Bookrooms.glyph(BookEntity.ribbonRgb(colours.get(random.nextInt(colours.size()))));
    }

    /**
     * A glyph flies from where it starts (target + speed) to the target. Sent to one player, or (player null) to
     * everyone near.
     */
    private static void fly(ServerLevel level, ServerPlayer player, net.minecraft.core.particles.ParticleOptions glyph, Vec3 from, Vec3 to) {
        Vec3 v = from.subtract(to);
        if (player != null) level.sendParticles(player, glyph, false, true, to.x, to.y, to.z, 0, v.x, v.y, v.z, 1);
        else level.sendParticles(glyph, true, true, to.x, to.y, to.z, 0, v.x, v.y, v.z, 1);
    }

    /** Two glyphs out of every face of a nest with air in front of it (the hidden ones would show nothing anyway). */
    private static void nestGlyphs(ServerLevel level, ServerPlayer player, BookNestBlockEntity nest, java.util.List<net.minecraft.world.item.DyeColor> colours) {
        blockGlyphs(level, player, nest.getBlockPos(), colours, 2);
    }

    /** So many glyphs out of every face of a block with air in front of it: a nest's, or a living lantern's. */
    private static void blockGlyphs(ServerLevel level, ServerPlayer player, BlockPos pos, java.util.List<net.minecraft.world.item.DyeColor> colours, int each) {
        var random = level.getRandom();
        for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
            BlockPos door = pos.relative(side);
            if (!level.getBlockState(door).isAir()) continue;
            Vec3 face = Vec3.atCenterOf(pos).add(Vec3.atCenterOf(door)).scale(0.5);
            for (int i = 0; i < each; i++) {
                // From the block's face out into the room.
                Vec3 to = Vec3.atCenterOf(door).add(random.nextDouble() - 0.5, random.nextDouble() * 0.6, random.nextDouble() - 0.5);
                Vec3 from = face.add((random.nextDouble() - 0.5) * 0.8, (random.nextDouble() - 0.5) * 0.8, (random.nextDouble() - 0.5) * 0.8);
                fly(level, player, glyph(colours, random), from, to);
            }
        }
    }

    /** A glyph drawn in to a flying book from round it: white for a wild one (colour null), its ribbon colour for one of the player's. */
    private static void bookGlyph(ServerLevel level, ServerPlayer player, BookEntity book, net.minecraft.world.item.DyeColor colour) {
        var random = level.getRandom();
        Vec3 to = book.position().add(0, book.getBbHeight() / 2, 0);
        Vec3 from = to.add((random.nextDouble() - 0.5) * 1.6, random.nextDouble() * 0.8 + 0.2, (random.nextDouble() - 0.5) * 1.6);
        fly(level, player, glyph(colour == null ? java.util.List.of() : java.util.List.of(colour), random), from, to);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof BookEntity book)) return InteractionResult.PASS;
        // A claimed book (the client knows only that, from its ribbon) clicked without sneaking: the click starts a charge, as in the air.
        if (book.ribbonColour() >= 0 && !player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!(player.level() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        if (!book.isOwned()) {
            if (usesLeft(stack) <= 0 && !player.hasInfiniteMaterials()) {
                player.sendOverlayMessage(Component.translatable("bookrooms.staff.worn_out"));
                return InteractionResult.FAIL;
            }
            book.claim(player);
            stack.hurtAndBreak(1, player, hand);
            claimed(level, book.position());
            player.sendOverlayMessage(Component.translatable("bookrooms.staff.claimed", Component.translatable(book.mode().key())));
            return InteractionResult.SUCCESS_SERVER;
        }
        if (!book.ownedBy(player)) {
            player.sendOverlayMessage(Component.translatable("bookrooms.staff.not_yours"));
            return InteractionResult.FAIL;
        }
        BookEntity.Mode mode = book.cycle();
        changed(level, book.position());
        player.sendOverlayMessage(Component.translatable("bookrooms.staff.mode", Component.translatable(mode.key())));
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null || !level.getBlockState(pos).is(Bookrooms.nestBlock())) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof BookNestBlockEntity nest)) return InteractionResult.PASS;
        ItemStack stack = context.getItemInHand();
        int uses = player.hasInfiniteMaterials() ? Integer.MAX_VALUE : usesLeft(stack);
        int done = nest.staff(server, player, uses);
        Vec3 at = Vec3.atCenterOf(pos);
        if (done > 0) {
            stack.hurtAndBreak(done, player, context.getHand());
            claimed(server, at);
            player.sendOverlayMessage(Component.translatable("bookrooms.staff.claimed_nest", done, Component.translatable(BookEntity.Mode.FOLLOW.key())));
            return InteractionResult.SUCCESS_SERVER;
        }
        if (done < 0) {
            changed(server, at);
            player.sendOverlayMessage(Component.translatable("bookrooms.staff.mode_nest", Component.translatable(nest.mode().key())));
            return InteractionResult.SUCCESS_SERVER;
        }
        // Nothing done: worn out with wild books to claim, or someone else's.
        player.sendOverlayMessage(Component.translatable(uses <= 0 && nest.owner() == null ? "bookrooms.staff.worn_out" : "bookrooms.staff.not_yours"));
        return InteractionResult.FAIL;
    }

    private static void claimed(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y + 0.3, at.z, 20, 0.3, 0.3, 0.3, 0.5);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8f, 1.4f);
    }

    private static void changed(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y + 0.3, at.z, 6, 0.2, 0.2, 0.2, 0.3);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, 1f, 1.3f);
    }
}
