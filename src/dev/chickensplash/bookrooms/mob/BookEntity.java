package dev.chickensplash.bookrooms.mob;

import dev.chickensplash.bookrooms.Bookrooms;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A flying book. It lives in a {@link BookNestBlock} and is neutral, as a bee is: it comes out now and
 * then to wander, up to ROAM_RANGE from its nest, and flies back in afterwards. If the nest has gone,
 * is full or can't be reached it keeps wandering and moves into another bookshelf with an open face
 * (which becomes a nest); with none in reach it wanders on. Books only ever go into bookshelves.
 *
 * <p>It goes for whoever sets off the alarm near it (see {@link Nests}): it finds its way with flying
 * pathfinding (as a bee or an allay does), swirls round its target and darts in to peck (half a heart,
 * then a short wait). Each book gives up by itself, when its target stays GIVE_UP_RANGE away for
 * GIVE_UP_TICKS or it has had no way to them for PATHLESS_TICKS. Saved with the world like any mob.
 *
 * <p>A book claimed with the book staff (see {@link BookStaffItem}) belongs to that player for good, as a
 * tamed wolf does, carries a bookmark ribbon (red, or any colour it is dyed) and is in one of three
 * {@link Mode}s, kept on the book itself, through nests too. It never goes for its owner or its owner's
 * other books, and hurting it sets off no alarm. Its owner's fights become its own (what hurts them, what
 * they hit) in Follow, and in Guard while they are within GUARD_RANGE; in Retreat it ignores them.
 */
public final class BookEntity extends PathfinderMob implements OwnableEntity {
    /** What a claimed book does, changed with the staff: Follow, Guard, Retreat, Follow again. */
    public enum Mode {
        /** Follows its owner as a wolf does: teleports to them when left behind, goes through portals with them. */
        FOLLOW,
        /** Lives as a wild book does, wandering and resting in shelves, but within GUARD_RANGE of its home. */
        GUARD,
        /** Goes into a shelf near its home and stays there; with none, it wanders near home. */
        RETREAT;

        public Mode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        /** The language key of its name, as the staff shows it. */
        public String key() {
            return "bookrooms.book_mode." + name().toLowerCase(Locale.ROOT);
        }

        static Mode of(String name) {
            for (Mode m : values()) if (m.name().equalsIgnoreCase(name)) return m;
            return FOLLOW;
        }
    }

    /** The ribbon's colour, for the client to draw: a DyeColor's id, or -1 for a wild book (no ribbon). */
    private static final EntityDataAccessor<Integer> RIBBON = SynchedEntityData.defineId(BookEntity.class, EntityDataSerializers.INT);
    /** Guard and Retreat: how far from home a book roams and looks for shelves; Guard: how near its owner must be for it to join their fights. */
    public static final double GUARD_RANGE = 16;
    /** Follow: how near its owner must be for it to join their fights. */
    private static final double FOLLOW_FIGHT_RANGE = 24;
    /** Follow: further than this from its owner and it teleports to them (as a wolf, 12). */
    private static final double TELEPORT_RANGE = 12;
    /** Follow: within this of its owner when they change dimension and it goes with them. */
    private static final double TRAVEL_RANGE = 16;
    /** How recent (ticks) an owner's hurt or hit must be for a book to take it up. */
    private static final int FIGHT_MEMORY = 40;
    public static final AttributeSupplier ATTRIBUTES = Mob.createMobAttributes()
        .add(Attributes.MAX_HEALTH, 2)
        .add(Attributes.ATTACK_DAMAGE, 1)
        .add(Attributes.FOLLOW_RANGE, 32)
        .add(Attributes.FLYING_SPEED, 0.7)
        .add(Attributes.MOVEMENT_SPEED, 0.3)
        .build();

    /** Ticks between pecks, at least, plus up to as many again at random so several books' pecks spread out. */
    private static final int PECK_WAIT = 20;
    /** Close enough, with a clear line, to stop pathfinding and fly straight at the target. */
    private static final double DART_RANGE = 4;
    private static final double GIVE_UP_RANGE = 24;
    private static final int GIVE_UP_TICKS = 100;
    private static final int PATHLESS_TICKS = 200;
    /** How far from its nest a book wanders. */
    private static final double ROAM_RANGE = 24;
    /** How long a wander lasts, at least, plus up to as long again. */
    private static final int OUTING_TICKS = 800;
    /** A book that hasn't reached its shelf by now wanders again and looks for another. */
    private static final int HOMING_TICKS = 300;

    /** The shelf it lives in or is moving into; null when it has none. */
    private BlockPos nest;
    /** A shelf it couldn't get to, not to be picked again straight away. */
    private BlockPos unreachable;
    /** Ticks of wandering left before it wants to go in. */
    private int outing = OUTING_TICKS / 2;
    private int homing, searchWait, roamWait;
    private Vec3 roam;
    private int peckWait;
    /** Ticks since it last had a path to its target, and ticks its target has been too far away. */
    private int pathless, away;
    /** It had a target last tick: when the game drops one (it died, say) the book settles and goes home, as when it gives up. */
    private boolean fighting;
    private final float wobble;

    /** Its owner, for good; null for a wild book. */
    private UUID owner;
    /** Which book it is, for good, from its claiming on: its entity UUID changes each time it leaves a nest (see {@link BookLedger}). */
    private UUID bookId;
    private Mode mode = Mode.FOLLOW;
    /** Guard and Retreat: where it stays near (where it was put in that mode). Follow: where its owner last was. */
    private BlockPos home;
    private DyeColor ribbon = DyeColor.RED;
    /** The owner's last hurt and hit (their timestamps) it has already answered. */
    private int seenHurtBy, seenHurt;

    public BookEntity(EntityType<? extends BookEntity> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl<>(this, 20, true);
        setNoGravity(true);
        xpReward = 1;
        wobble = random.nextFloat() * Mth.TWO_PI;
        peckWait = PECK_WAIT + random.nextInt(PECK_WAIT);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new Peck());
        goalSelector.addGoal(2, new Swirl());
        goalSelector.addGoal(3, new Idle());
    }

    /** Just out of the nest at this position: after someone, or for a wander. */
    void left(BlockPos from, LivingEntity after) {
        nest = from;
        outing = OUTING_TICKS + random.nextInt(OUTING_TICKS);
        // A claimed book taken somewhere else in its nest (Silk Touch) makes its home there.
        if (owner != null && mode != Mode.FOLLOW && (home == null || home.distSqr(from) > GUARD_RANGE * GUARD_RANGE)) home = from;
        if (owner != null) BookLedger.seen(this);
        if (after == null) return;
        if (owner == null) anger(after);
        else fight(after);
    }

    /** The alarm reached it: it goes for the culprit (never a player in creative, as vanilla's mobs). Claimed books don't answer it. */
    void anger(LivingEntity culprit) {
        if (owner != null || !Nests.prey(culprit)) return;
        setTarget(culprit);
        pathless = away = 0;
    }

    private void calm() {
        setTarget(null);
        fighting = false;
        pathless = away = 0;
        // A moment to settle, then home.
        outing = 40;
        roam = null;
    }

    @Override
    public void tick() {
        super.tick();
        if (peckWait > 0) peckWait--;
        if (!(level() instanceof ServerLevel level)) return;
        if (owner != null) {
            ownerTick(level);
            if (tickCount % 20 == 0) BookLedger.seen(this);
        }
        LivingEntity target = getTarget();
        if (target == null) {
            if (fighting) calm();
            if (outing > 0) outing--;
            return;
        }
        fighting = true;
        if (!Nests.prey(target) || target.level() != level() || owner != null && (mode == Mode.RETREAT || !enemy(target))) {
            calm();
            return;
        }
        away = distanceToSqr(target) > GIVE_UP_RANGE * GIVE_UP_RANGE ? away + 1 : 0;
        if (away >= GIVE_UP_TICKS || pathless >= PATHLESS_TICKS) calm();
    }

    /** Hurt one and every book and nest near it is after you. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (!hurt || !(source.getEntity() instanceof LivingEntity by)) return hurt;
        // A claimed book wakes nobody: it fights back itself (not its owner, and not in Retreat).
        // A wild book turns on whoever hurt it; the alarm then brings in the others not already in a fight.
        if (owner == null) {
            anger(by);
            Nests.alarm(level, position(), by, null);
        }
        else if (mode != Mode.RETREAT) fight(by);
        return hurt;
    }

    // Ownership (the book staff).

    public boolean isOwned() {
        return owner != null;
    }

    public boolean ownedBy(Player player) {
        return owner != null && owner.equals(player.getUUID());
    }

    public Mode mode() {
        return mode;
    }

    UUID ownerId() {
        return owner;
    }

    /** Which book it is (see {@link BookLedger}): given on claiming, or the first time it's asked for a book claimed before there was one. */
    UUID bookId() {
        if (bookId == null) bookId = UUID.randomUUID();
        return bookId;
    }

    /** Gone for good (killed, or removed): off the ledger, unless it only went into a nest. */
    @Override
    public void remove(RemovalReason reason) {
        if (owner != null && reason.shouldDestroy()) BookLedger.gone(this);
        super.remove(reason);
    }

    @Override
    public EntityReference<LivingEntity> getOwnerReference() {
        return owner == null ? null : EntityReference.of(owner);
    }

    /** Claimed with the staff: the player's for good, in Follow, done with any fight. */
    public void claim(Player player) {
        owner = player.getUUID();
        mode = Mode.FOLLOW;
        home = null;
        nest = null;
        unreachable = null;
        setTarget(null);
        pathless = away = 0;
        seenHurtBy = player.getLastHurtByMobTimestamp();
        seenHurt = player.getLastHurtMobTimestamp();
        entityData.set(RIBBON, ribbon.getId());
        bookId = UUID.randomUUID();
        BookLedger.seen(this);
    }

    /** The staff used on it by its owner: the next mode. */
    public Mode cycle() {
        setMode(mode.next());
        return mode;
    }

    /** Told a mode by the staff, or from its menu. Guard and Retreat make their home here. */
    public void setMode(Mode to) {
        mode = to;
        setTarget(null);
        pathless = away = 0;
        nest = null;
        unreachable = null;
        roam = null;
        searchWait = 0;
        homing = 0;
        home = mode == Mode.FOLLOW ? null : blockPosition();
        outing = mode == Mode.GUARD ? OUTING_TICKS / 2 : 0;
        BookLedger.seen(this);
    }

    /** The dyes' colours, by DyeColor id (the game's own, as on a wolf's collar, which only the client has). */
    private static final int[] DYES = {0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52,
        0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21};

    /** A ribbon's colour as RGB: for the renderer, and the staff's motes over its owner's nests. */
    public static int ribbonRgb(DyeColor colour) {
        return DYES[colour.getId()];
    }

    /** A stored book's ribbon colour (red for a book saved without one). */
    static DyeColor ribbonOf(CompoundTag tag) {
        return tag.read("ribbon", DyeColor.CODEC).orElse(DyeColor.RED);
    }

    /** The ribbon's colour for the renderer: a DyeColor id, or -1 for a wild book. */
    public int ribbonColour() {
        return entityData.get(RIBBON);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RIBBON, -1);
    }

    /** Its owner can dye its ribbon, as a wolf's collar. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        DyeColor dye = stack.get(DataComponents.DYE);
        if (dye == null || ribbonColour() < 0) return super.mobInteract(player, hand);
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (!ownedBy(player) || dye == ribbon) return InteractionResult.PASS;
        ribbon = dye;
        entityData.set(RIBBON, dye.getId());
        stack.consume(1, player);
        BookLedger.seen(this);
        level().playSound(null, this, SoundEvents.DYE_USE, getSoundSource(), 1f, 1f);
        return InteractionResult.SUCCESS_SERVER;
    }

    /** Never against its owner or their other books and pets. */
    @Override
    protected boolean considersEntityAsAlly(Entity entity) {
        if (owner != null && (entity.getUUID().equals(owner)
            || entity instanceof OwnableEntity o && o.getOwnerReference() != null && owner.equals(o.getOwnerReference().getUUID()))) return true;
        return super.considersEntityAsAlly(entity);
    }

    /** Something a claimed book may fight: prey (see {@link Nests#prey}) that isn't its owner or theirs. */
    private boolean enemy(LivingEntity entity) {
        return entity != this && Nests.prey(entity) && !considersEntityAsAlly(entity);
    }

    /** A claimed book takes up a fight. */
    private void fight(LivingEntity enemy) {
        if (!enemy(enemy) || enemy.level() != level()) return;
        setTarget(enemy);
        pathless = away = 0;
    }

    /** The owner, wherever they are on the server; null while they're offline. */
    private ServerPlayer ownerPlayer(ServerLevel level) {
        return owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
    }

    /**
     * Follow: the owner's books within TRAVEL_RANGE of them, as they are about to teleport (through a
     * portal, by command, by ender pearl; ServerPlayerMixin). See {@link #travel}.
     */
    public static java.util.List<BookEntity> following(ServerPlayer player) {
        return player.level().getEntitiesOfClass(BookEntity.class, player.getBoundingBox().inflate(TRAVEL_RANGE),
            book -> book.mode == Mode.FOLLOW && book.ownedBy(player) && book.distanceToSqr(player) <= TRAVEL_RANGE * TRAVEL_RANGE);
    }

    /** After the teleport: the books {@link #following} found go with their owner, to another dimension too, if it took them out of reach. */
    public static void travel(ServerPlayer player, java.util.List<BookEntity> books) {
        if (!(player.level() instanceof ServerLevel to)) return;
        for (BookEntity book : books) {
            if (book.isRemoved() || book.level() == to && book.distanceToSqr(player) <= TRAVEL_RANGE * TRAVEL_RANGE) continue;
            book.nest = null;
            book.home = null;
            book.setTarget(null);
            // In another dimension a copy of the book appears there and this one goes, as through a portal.
            book.teleportTo(to, player.getX(), player.getY() + 1, player.getZ(), Set.of(), book.getYRot(), book.getXRot(), false);
        }
    }

    /** A claimed book's turn: taking up its owner's fights. */
    private void ownerTick(ServerLevel level) {
        ServerPlayer player = ownerPlayer(level);
        if (player == null || player.level() != level || !player.isAlive() || player.isSpectator() || mode == Mode.RETREAT) return;
        double range = mode == Mode.FOLLOW ? FOLLOW_FIGHT_RANGE : GUARD_RANGE;
        if (distanceToSqr(player) > range * range) return;
        // As a wolf: what hurts its owner, and what its owner hits.
        int hurtBy = player.getLastHurtByMobTimestamp(), hurt = player.getLastHurtMobTimestamp();
        if (hurtBy != seenHurtBy) {
            seenHurtBy = hurtBy;
            if (player.tickCount - hurtBy < FIGHT_MEMORY && player.getLastHurtByMob() != null) fight(player.getLastHurtByMob());
        }
        if (hurt != seenHurt) {
            seenHurt = hurt;
            if (player.tickCount - hurt < FIGHT_MEMORY && player.getLastHurtMob() != null) fight(player.getLastHurtMob());
        }
    }

    /** Whether a guarding book's owner is near its nest and in a fight now: the nest lets it out after their enemy. */
    static LivingEntity guardCall(ServerLevel level, CompoundTag tag, BlockPos at) {
        UUID who = ownerOf(tag);
        if (who == null || modeOf(tag) != Mode.GUARD) return null;
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(who);
        if (player == null || player.level() != level || player.isSpectator()
            || player.distanceToSqr(Vec3.atCenterOf(at)) > GUARD_RANGE * GUARD_RANGE) return null;
        LivingEntity enemy = null;
        if (player.tickCount - player.getLastHurtByMobTimestamp() < 10) enemy = player.getLastHurtByMob();
        if (enemy == null && player.tickCount - player.getLastHurtMobTimestamp() < 10) enemy = player.getLastHurtMob();
        if (enemy == null || enemy == player || !Nests.prey(enemy) || enemy instanceof BookEntity b && who.equals(b.owner)) return null;
        return enemy;
    }

    // A stored book's data in a nest (see BookNestBlockEntity): the same keys as the book saves.

    static UUID ownerOf(CompoundTag tag) {
        return tag.read("owner", UUIDUtil.CODEC).orElse(null);
    }

    /** A stored book's book id (see {@link BookLedger}), or null for one stored before it had one. */
    static UUID idOf(CompoundTag tag) {
        return tag.read("book_id", UUIDUtil.CODEC).orElse(null);
    }

    static Mode modeOf(CompoundTag tag) {
        return Mode.of(tag.getStringOr("mode", ""));
    }

    /** A stored book's new mode, and (Guard, Retreat) its home: the nest it's in. */
    static void setMode(CompoundTag tag, Mode mode, BlockPos nest) {
        tag.putString("mode", mode.name());
        if (mode == Mode.FOLLOW) tag.remove("home");
        else tag.store("home", BlockPos.CODEC, nest);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.storeNullable("nest", BlockPos.CODEC, nest);
        out.storeNullable("owner", UUIDUtil.CODEC, owner);
        if (owner != null) {
            out.putString("mode", mode.name());
            out.storeNullable("home", BlockPos.CODEC, home);
            out.store("ribbon", DyeColor.CODEC, ribbon);
            out.store("book_id", UUIDUtil.CODEC, bookId());
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        nest = in.read("nest", BlockPos.CODEC).orElse(null);
        owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
        mode = Mode.of(in.getStringOr("mode", ""));
        home = in.read("home", BlockPos.CODEC).orElse(null);
        ribbon = in.read("ribbon", DyeColor.CODEC).orElse(DyeColor.RED);
        bookId = in.read("book_id", UUIDUtil.CODEC).orElse(null);
        entityData.set(RIBBON, owner == null ? -1 : ribbon.getId());
    }

    /** Books stay, as bees do, and don't take up room that other mobs would spawn into. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    /** Flying: no fall damage (as a bee or a parrot). */
    @Override
    protected void checkFallDamage(boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Too thin to suffocate: brushing a wall in a narrow corridor shouldn't hurt it. */
    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BOOK_PAGE_TURN.value();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 60;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BOOK_PUT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BOOK_PAGE_TURN.value();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6f;
    }

    /** Heads for the target by path, counting how long it has been without one. */
    private void chase(LivingEntity target, double speed) {
        if (tickCount % 10 != 0 && !navigation.isDone()) return;
        if (navigation.moveTo(target, speed)) pathless = 0;
        else pathless += 10;
    }

    private boolean dartable(LivingEntity target) {
        return distanceToSqr(target) < DART_RANGE * DART_RANGE && hasLineOfSight(target);
    }

    private void flyTo(Vec3 to, double near, double speed) {
        if (distanceToSqr(to) < near * near) moveControl.setWantedPosition(to.x, to.y, to.z, speed);
        else if (tickCount % 10 == 0 || navigation.isDone()) navigation.moveTo(to.x, to.y, to.z, speed);
    }

    /** Dart in at the target, peck on contact, then wait a little. */
    private final class Peck extends Goal {
        Peck() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && peckWait == 0 && distanceToSqr(target) < 12 * 12;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && peckWait == 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            if (getBoundingBox().inflate(0.2).intersects(target.getBoundingBox())) {
                if (level() instanceof ServerLevel level) doHurtTarget(level, target);
                peckWait = PECK_WAIT + random.nextInt(PECK_WAIT);
                // Bounce off.
                setDeltaMovement(getDeltaMovement().scale(-0.6).add(0, 0.15, 0));
                return;
            }
            if (!dartable(target)) {
                chase(target, 1.2);
                return;
            }
            navigation.stop();
            pathless = 0;
            Vec3 eye = target.getEyePosition().add(0, -0.3, 0);
            moveControl.setWantedPosition(eye.x, eye.y, eye.z, 1.4);
        }
    }

    /** Between pecks: swirl round the target when it can see it close by, on its own wobbling orbit; otherwise find a way to it. */
    private final class Swirl extends Goal {
        Swirl() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            if (!(distanceToSqr(target) < 6 * 6 && hasLineOfSight(target))) {
                chase(target, 1.0);
                return;
            }
            pathless = 0;
            navigation.stop();
            Vec3 centre = target.position().add(0, target.getBbHeight() * 0.6, 0);
            float t = tickCount * 0.12f + wobble;
            double radius = 1.8 + 0.6 * Mth.sin(t * 0.7f);
            moveControl.setWantedPosition(centre.x + radius * Mth.cos(t), centre.y + 0.8 + 0.5 * Mth.sin(t * 1.3f),
                centre.z + radius * Mth.sin(t), 0.8);
        }
    }

    /** Nobody to chase: wander, and when the wander is over fly into a shelf. */
    private final class Idle extends Goal {
        Idle() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel level)) return;
            if (owner != null && mode == Mode.FOLLOW) follow(level);
            else if (owner != null && mode == Mode.RETREAT) {
                if (!goHome(level)) wander(level);
            } else if (outing > 0 || !goHome(level)) wander(level);
        }

        /** Follow: keep near its owner, circling over their head, and teleport to them when left behind. */
        private void follow(ServerLevel level) {
            ServerPlayer player = ownerPlayer(level);
            if (player == null || player.level() != level || !player.isAlive() || player.isSpectator()) {
                // Owner away: wait round where they were last seen.
                if (home == null) home = blockPosition();
                wander(level);
                return;
            }
            home = player.blockPosition();
            nest = null;
            double d = distanceToSqr(player);
            Vec3 head = player.position().add(0, player.getBbHeight() + 0.4, 0);
            if (d > TELEPORT_RANGE * TELEPORT_RANGE && teleportNear(level, player)) return;
            if (d > 4 * 4) {
                flyTo(head, 3, 1.1);
                return;
            }
            navigation.stop();
            float t = tickCount * 0.06f + wobble;
            moveControl.setWantedPosition(head.x + 1.4 * Mth.cos(t), head.y + 0.3 * Mth.sin(t * 1.3f), head.z + 1.4 * Mth.sin(t), 0.6);
        }

        /** As a wolf: to a free spot 2 to 3 blocks from its owner, if there is one. */
        private boolean teleportNear(ServerLevel level, ServerPlayer player) {
            for (int i = 0; i < 10; i++) {
                int dx = random.nextInt(7) - 3, dz = random.nextInt(7) - 3;
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                BlockPos p = player.blockPosition().offset(dx, random.nextInt(3), dz);
                if (!level.getBlockState(p).isAir()) continue;
                Vec3 at = Vec3.atCenterOf(p);
                if (!level.noCollision(BookEntity.this, getBoundingBox().move(at.subtract(position())))) continue;
                snapTo(at.x, at.y, at.z, getYRot(), getXRot());
                navigation.stop();
                roam = null;
                return true;
            }
            return false;
        }

        /** Flies to its shelf and in. False when it has no shelf to go to (yet). */
        private boolean goHome(ServerLevel level) {
            if (nest != null && !Nests.vacancy(level, nest, owner)) nest = null;
            if (nest == null) {
                if (searchWait-- > 0) return false;
                searchWait = 100;
                // A claimed book only looks round its home, and only at shelves empty or holding its owner's books.
                nest = Nests.findShelf(level, owner != null && home != null ? home : blockPosition(), unreachable, owner);
                homing = 0;
                if (nest == null) return false;
            }
            // The open face on its own side: a shelf in a wall one block thick has one on each side.
            BlockPos door = Nests.door(level, nest, position());
            if (door == null) {
                nest = null;
                return false;
            }
            Vec3 at = Vec3.atCenterOf(door);
            if (distanceToSqr(at) < 1.2 * 1.2) {
                if (Nests.enter(level, nest, BookEntity.this)) discard();
                else nest = null;
                return true;
            }
            if (++homing > HOMING_TICKS) {
                // Can't get there: wander a while, then try another.
                unreachable = nest;
                nest = null;
                outing = owner != null && mode == Mode.RETREAT ? 0 : OUTING_TICKS / 2;
                return false;
            }
            flyTo(at, 3, 0.8);
            return true;
        }

        private void wander(ServerLevel level) {
            // A wild book roams round its nest; a claimed one round its home, and flies back when it has strayed (as a happy ghast).
            BlockPos anchor = owner == null ? nest : home;
            double range = owner == null ? ROAM_RANGE : GUARD_RANGE;
            if (owner != null && anchor != null && blockPosition().distSqr(anchor) > (range + 4) * (range + 4)) {
                roam = null;
                flyTo(Vec3.atCenterOf(anchor), 3, 0.8);
                return;
            }
            if (roam == null || roamWait-- <= 0) {
                roamWait = 60 + random.nextInt(80);
                for (int i = 0; i < 8; i++) {
                    BlockPos p = blockPosition().offset(random.nextInt(13) - 6, random.nextInt(4) - 1, random.nextInt(13) - 6);
                    if (!level.isLoaded(p) || !level.getBlockState(p).isAir()) continue;
                    if (anchor != null && p.distSqr(anchor) > range * range && p.distSqr(anchor) >= blockPosition().distSqr(anchor)) continue;
                    roam = Vec3.atCenterOf(p);
                    break;
                }
                if (roam == null) roam = position();
            }
            if (distanceToSqr(roam) > 2 * 2) {
                flyTo(roam, 0, 0.6);
                return;
            }
            navigation.stop();
            float t = tickCount * 0.08f + wobble;
            moveControl.setWantedPosition(roam.x + 0.8 * Mth.cos(t), roam.y + 0.3 * Mth.sin(t * 1.3f), roam.z + 0.8 * Mth.sin(t), 0.4);
        }
    }
}
