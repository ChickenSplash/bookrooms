package dev.chickensplash.bookrooms.book;

import dev.chickensplash.bookrooms.compat.Compat;
import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.lantern.LivingLanternBlockEntity;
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
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The book staff (working name; the "bookmark wand" picture, painted by tools/staff.py). Used on a wild flying book it claims it, angry
 * or not, for one use of the staff (a player can have at most {@link BookEntity#MAX_PER_PLAYER}); used while
 * sneaking on one of the player's own books it turns it back into its item ({@link FlyingBookItem}), dropped where it was, for one use. Used anywhere else (the air, a block, one of their books without
 * sneaking) it opens the menu of all their books ({@link BooksMenu}), near or far, where each book within
 * simulation distance can be told a mode or turned back the same way, one use an order. Used on a nest it claims its wild books, a use each (as many
 * as the staff has left and the player has room for), or moves the player's own books there all to the next
 * mode, one use. 250 uses, as an iron tool; takes Unbreaking and Mending. Like an elytra it never breaks: on its
 * last point it is worn out and won't claim, craft, give orders or unbind books until it is mended (it still
 * shows nests and opens the menu, which cost nothing).
 *
 * <p>Held in either hand it shows its holder (only) the nests and flying books within REVEAL_RANGE with
 * enchanting glyphs: white ones drifting out of every open face of nests of wild books (as they drift from
 * bookshelves to an enchanting table) and drawn in to wild books, and the same in the books' ribbon colours
 * for the holder's own nests and books (see {@link Content#GLYPH}). Living lanterns show the same way,
 * with half as many white glyphs. Particles, so walls hide them. An order bursts glyphs out of its holder, for
 * everyone to see, in the ribbon colours of the books it went to: the more books, the more glyphs.
 */
public final class BookStaffItem extends Item {
    /** How far from its holder the staff shows nests, and how often (ticks). */
    private static final double REVEAL_RANGE = 24;
    public static final int REVEAL_EVERY = 10;

    public BookStaffItem(Properties properties) {
        super(properties);
    }

    /** Uses left before it is worn out (one point short of breaking, as an elytra). */
    public static int usesLeft(ItemStack stack) {
        return Math.max(0, stack.getMaxDamage() - stack.getDamageValue() - 1);
    }

    /** Used in the air (or on a block that isn't a nest, or on one of the player's books without sneaking): the menu of all their books. */
    @Override
    //? if >=1.21.2
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
    //? else
    //public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer server) {
            server.openMenu(new SimpleMenuProvider((id, inventory, p) -> new BooksMenu(id, inventory, server, hand),
                Component.translatable("bookrooms.books.title")));
        }
        //? if >=1.21.2
        return InteractionResult.SUCCESS;
        //? else
        //return net.minecraft.world.InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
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
        return colours.isEmpty() ? ParticleTypes.ENCHANT : Content.glyph(BookEntity.ribbonRgb(colours.get(random.nextInt(colours.size()))));
    }

    /** A glyph flies from where it starts (target + speed) to the target, for the staff's holder only. */
    private static void fly(ServerLevel level, ServerPlayer player, net.minecraft.core.particles.ParticleOptions glyph, Vec3 from, Vec3 to) {
        Vec3 v = from.subtract(to);
        //? if >1.21.1
        level.sendParticles(player, glyph, false, true, to.x, to.y, to.z, 0, v.x, v.y, v.z, 1);
        //? else
        //level.sendParticles(player, glyph, false, to.x, to.y, to.z, 0, v.x, v.y, v.z, 1);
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

    /** Whether the staff can pay for one use: not worn out, or in creative (which costs nothing). Says so to the player when it can't. */
    static boolean canSpend(ItemStack staff, Player player) {
        if (Compat.infinite(player) || usesLeft(staff) > 0) return true;
        Compat.overlay(player, Component.translatable("bookrooms.staff.worn_out"));
        return false;
    }

    /** One use of the staff (Unbreaking may spare it; creative never pays). */
    static void spend(ItemStack staff, Player player, InteractionHand hand) {
        Compat.wear(staff, 1, player, hand);
    }

    /** Whether this player has claimed as many books as anyone may. */
    public static boolean full(ServerLevel level, java.util.UUID player) {
        return BookLedger.count(level.getServer(), player) >= BookEntity.MAX_PER_PLAYER;
    }

    /** Room for more books: how many more the player may claim (see BookEntity.MAX_PER_PLAYER). Says so when there is none. */
    static int room(ServerLevel level, Player player) {
        int room = BookEntity.MAX_PER_PLAYER - BookLedger.count(level.getServer(), player.getUUID());
        if (room <= 0) Compat.overlay(player, Component.translatable("bookrooms.staff.too_many", BookEntity.MAX_PER_PLAYER));
        return room;
    }

    /**
     * On a wild book: claims it (one use). Sneaking on one of the player's own: back to its item, bound
     * to them (one use; see {@link BookEntity#toItem}). Plain on their own: the menu, as in the air.
     */
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof BookEntity book)) return InteractionResult.PASS;
        // A claimed book (the client knows only that, from its ribbon) clicked without sneaking: the menu, as in the air.
        if (book.ribbonColour() >= 0 && !player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!(player.level() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        if (!book.isOwned()) {
            if (!canSpend(stack, player) || room(level, player) <= 0) return InteractionResult.FAIL;
            book.claim(player);
            spend(stack, player, hand);
            claimed(level, book.position());
            Compat.overlay(player, Component.translatable("bookrooms.staff.claimed", Component.translatable(book.mode().key())));
            return Compat.serverSuccess();
        }
        if (!book.ownedBy(player)) {
            Compat.overlay(player, Component.translatable("bookrooms.staff.not_yours"));
            return InteractionResult.FAIL;
        }
        if (!canSpend(stack, player)) return InteractionResult.FAIL;
        ordered(level, player, java.util.List.of(ribbon(book)));
        drop(level, player, book);
        spend(stack, player, hand);
        chime(level, player.position());
        Compat.overlay(player, Component.translatable("bookrooms.staff.unawakened"));
        return Compat.serverSuccess();
    }

    /** On a nest of wild books: claims them, a use each (as many as uses and room allow). On a nest of the player's own: all to the next mode, one use. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null || !level.getBlockState(pos).is(Content.nestBlock())) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof BookNestBlockEntity nest) || nest.count() == 0) return InteractionResult.PASS;
        ItemStack stack = context.getItemInHand();
        Vec3 at = Vec3.atCenterOf(pos);
        java.util.UUID owner = nest.owner();
        if (owner == null) {
            if (!canSpend(stack, player)) return InteractionResult.FAIL;
            int room = room(server, player);
            if (room <= 0) return InteractionResult.FAIL;
            int done = nest.claimWild(server, player, context.getClickedFace(), Math.min(room, Compat.infinite(player) ? Integer.MAX_VALUE : usesLeft(stack)));
            if (done == 0) return InteractionResult.FAIL;
            Compat.wear(stack, done, player, context.getHand());
            claimed(server, at);
            Compat.overlay(player, Component.translatable("bookrooms.staff.claimed_nest", done, Component.translatable(BookEntity.Mode.FOLLOW.key())));
            return Compat.serverSuccess();
        }
        if (!owner.equals(player.getUUID())) {
            Compat.overlay(player, Component.translatable("bookrooms.staff.not_yours"));
            return InteractionResult.FAIL;
        }
        if (!canSpend(stack, player)) return InteractionResult.FAIL;
        BookEntity.Mode to = nest.mode().next();
        ordered(server, player, nest.ribbons());
        nest.setModes(server, player, context.getClickedFace(), to);
        spend(stack, player, context.getHand());
        changed(server, at);
        chime(server, player.position());
        Compat.overlay(player, Component.translatable("bookrooms.staff.mode_nest", Component.translatable(to.key())));
        return Compat.serverSuccess();
    }

    /** One of the player's books back to its item, dropped where the book was, with any armour it wore beside it. They lie there until picked up, however long. */
    static void drop(ServerLevel level, Player player, BookEntity book) {
        Vec3 at = book.position();
        ItemStack armor = book.dress(ItemStack.EMPTY);
        for (ItemStack stack : java.util.List.of(book.toItem(player), armor)) {
            if (stack.isEmpty()) continue;
            ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, stack);
            item.setDefaultPickUpDelay();
            item.setUnlimitedLifetime();
            level.addFreshEntity(item);
        }
        glyphs(level, at);
    }

    /** Into the player's inventory, or at their feet when it is full. */
    static void give(Player player, ItemStack stack) {
        if (stack.isEmpty() || player.getInventory().add(stack)) return;
        ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), stack);
        item.setDefaultPickUpDelay();
        player.level().addFreshEntity(item);
    }

    /** Glyphs a book in the burst of an order, and how far they go (blocks, the usual spread each way). */
    private static final int GLYPHS_A_BOOK = 16;
    private static final double BURST = 1.7;

    /** An order given to books with these ribbons: glyphs burst out of the middle of the player all round, so many a book, each in its ribbon's colour. */
    static void ordered(ServerLevel level, Player player, java.util.List<net.minecraft.world.item.DyeColor> ribbons) {
        for (var colour : java.util.EnumSet.copyOf(ribbons)) {
            level.sendParticles(Content.burstGlyph(BookEntity.ribbonRgb(colour)), player.getX(), player.getY(0.5), player.getZ(),
                GLYPHS_A_BOOK * java.util.Collections.frequency(ribbons, colour), 0, 0, 0, BURST);
        }
    }

    private static void claimed(ServerLevel level, Vec3 at) {
        glyphs(level, at);
        chime(level, at);
    }

    private static void glyphs(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y + 0.3, at.z, 20, 0.3, 0.3, 0.3, 0.5);
    }

    /** The staff at work: once for an order, however many books it goes to. */
    static void chime(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8f, 1.4f);
    }

    static void changed(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y + 0.3, at.z, 6, 0.2, 0.2, 0.2, 0.3);
        level.playSound(null, at.x, at.y, at.z, Compat.sound(SoundEvents.BOOK_PAGE_TURN), SoundSource.PLAYERS, 1f, 1.3f);
    }
}
