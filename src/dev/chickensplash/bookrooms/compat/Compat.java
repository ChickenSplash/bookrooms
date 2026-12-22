package dev.chickensplash.bookrooms.compat;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelHeightAccessor;

/**
 * The game calls whose form differs between the Minecraft versions the mod is built for, each in the newest
 * version's terms, so the rest of the mod calls them one way. (Renames alone are in stonecutter.gradle.kts;
 * the save and load shims are {@link ValueInput} and {@link ValueOutput}.)
 */
public final class Compat {
    private Compat() {}

    /** The slot a flying book wears its armour in: an animal's, or before there was one, a chestplate's. */
    //? if >=1.20.5
    public static final net.minecraft.world.entity.EquipmentSlot BODY = net.minecraft.world.entity.EquipmentSlot.BODY;
    //? else
    //public static final net.minecraft.world.entity.EquipmentSlot BODY = net.minecraft.world.entity.EquipmentSlot.CHEST;

    /** An id from its text (namespace:path). (1.20.1's Forge marks the old way for removal, though it is the game's.) */
    @SuppressWarnings("removal")
    public static net.minecraft.resources.Identifier id(String text) {
        //? if >=1.21 {
        return net.minecraft.resources.Identifier.parse(text);
        //?} else
        //return new net.minecraft.resources.Identifier(text);
    }

    /** A message over the player's hotbar. */
    public static void overlay(Player player, Component message) {
        //? if >1.21.1
        player.sendOverlayMessage(message);
        //? else
        //player.displayClientMessage(message, true);
    }

    /** A sound the game keeps as a holder in some versions and as itself in others: the sound either way. */
    public static SoundEvent sound(Holder<SoundEvent> sound) {
        return sound.value();
    }

    public static SoundEvent sound(SoundEvent sound) {
        return sound;
    }

    /** The lowest block height in a level. */
    public static int minY(LevelHeightAccessor level) {
        //? if >=1.21.2
        return level.getMinY();
        //? else
        //return level.getMinBuildHeight();
    }

    /** The highest block height in a level (a block can be there; none above). */
    public static int maxY(LevelHeightAccessor level) {
        //? if >=1.21.2
        return level.getMaxY();
        //? else
        //return level.getMaxBuildHeight() - 1;
    }

    /** Puts an entity somewhere, facing a way, as if it had always been there (no movement in between). */
    public static void snapTo(Entity entity, double x, double y, double z, float yaw, float pitch) {
        //? if >=1.21.5
        entity.snapTo(x, y, z, yaw, pitch);
        //? else
        //entity.moveTo(x, y, z, yaw, pitch);
    }

    /** Hurts an entity, on the server; whether it was hurt. */
    public static boolean hurt(Entity entity, ServerLevel level, DamageSource source, float amount) {
        //? if >=1.21.2
        return entity.hurtServer(level, source, amount);
        //? else
        //return entity.hurt(source, amount);
    }

    /** The level a player is in. */
    public static ServerLevel level(ServerPlayer player) {
        //? if >1.21.1
        return player.level();
        //? else
        //return player.serverLevel();
    }

    /** Whether monsters may spawn in a level (the game rules allow it). */
    public static boolean spawningMonsters(ServerLevel level) {
        //? if >1.21.1
        return level.isSpawningMonsters();
        //? else
        //return level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING) && level.getServer().isSpawningMonsters();
    }

    /** A new entity of a type, not yet in the level; null if the type cannot be made here. */
    public static <T extends Entity> T create(EntityType<T> type, ServerLevel level, EntitySpawnReason reason) {
        //? if >=1.21.2
        return type.create(level, reason);
        //? else
        //return type.create(level);
    }

    /** Freezes an entity (as powder snow does) for this many more ticks, up to fully frozen. */
    public static void freeze(Entity entity, int ticks) {
        //? if >1.21.1 {
        entity.freezeForTicks(ticks);
        //?} else {
        /*if (entity.canFreeze()) entity.setTicksFrozen(Math.min(entity.getTicksRequiredToFreeze(), entity.getTicksFrozen() + ticks));
        *///?}
    }

    /** A dust particle of this colour (RGB) and size. */
    public static DustParticleOptions dust(int rgb, float scale) {
        //? if >=1.21.2
        return new DustParticleOptions(rgb, scale);
        //? else
        //return new DustParticleOptions(net.minecraft.world.phys.Vec3.fromRGB24(rgb).toVector3f(), scale);
    }

    /** An entity's saved data, as it saves itself (without its type). */
    public static CompoundTag save(Entity entity, ServerLevel level) {
        //? if >=1.21.6 {
        var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess());
        entity.saveWithoutId(out);
        return out.buildResult();
        //?} else
        //return entity.saveWithoutId(new CompoundTag());
    }

    /** An entity takes on saved data. */
    public static void load(Entity entity, ServerLevel level, CompoundTag saved) {
        //? if >=1.21.6
        entity.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), saved));
        //? else
        //entity.load(saved);
    }

    /** The item held in this hand takes so much wear (Unbreaking may spare it; creative never pays). */
    public static void wear(ItemStack stack, int amount, LivingEntity by, InteractionHand hand) {
        //? if >=1.21.2
        stack.hurtAndBreak(amount, by, hand);
        //? else if >=1.20.5
        //stack.hurtAndBreak(amount, by, LivingEntity.getSlotForHand(hand));
        //? else
        //stack.hurtAndBreak(amount, by, entity -> entity.broadcastBreakEvent(hand));
    }

    /** This player counts as having just hurt it (for as long as a hit of their own would: 5 seconds). */
    public static void hurtBy(LivingEntity target, java.util.UUID player) {
        //? if >=1.21.5 {
        target.setLastHurtByPlayer(player, 100);
        //?} else {
        /*Player by = target.level().getPlayerByUUID(player);
        if (by != null) target.setLastHurtByPlayer(by);
        *///?}
    }

    /** The mob hits target as in melee (its own attack, sounds and knockback). */
    public static boolean attack(Mob mob, ServerLevel level, Entity target) {
        //? if >=1.21.2
        return mob.doHurtTarget(level, target);
        //? else
        //return mob.doHurtTarget(target);
    }

    /** The server sends where it is now and how it moves (after moving it, or changing its motion). */
    public static void moved(Entity entity) {
        //? if >1.21.1
        entity.needsSync = true;
        //? else
        //entity.hurtMarked = true;
    }

    /** As {@link #moved}, for a player too: its client takes the new motion (a player moves itself). */
    public static void pushed(Entity entity) {
        //? if >1.21.1
        entity.syncVelocity = true;
        //? else
        //entity.hurtMarked = true;
    }

    /** The id of a pet's (or a claimed book's) owner, or null. */
    public static java.util.UUID owner(net.minecraft.world.entity.OwnableEntity pet) {
        //? if >1.21.1 {
        var owner = pet.getOwnerReference();
        return owner == null ? null : owner.getUUID();
        //?} else
        //return pet.getOwnerUUID();
    }

    /** Uses up so many of a stack, unless the player is in creative (or there is none: a dispenser, say). */
    public static void consume(ItemStack stack, int amount, Player player) {
        //? if >=1.20.5 {
        stack.consume(amount, player);
        //?} else
        //if (player == null || !player.getAbilities().instabuild) stack.shrink(amount);
    }

    /** Whether a player has endless items (creative). */
    public static boolean infinite(Player player) {
        //? if >=1.20.5 {
        return player.hasInfiniteMaterials();
        //?} else
        //return player.getAbilities().instabuild;
    }

    /** An enchantment's name with its level (Fire Aspect II), as an enchanted book lists it. */
    public static Component enchantmentName(Holder<net.minecraft.world.item.enchantment.Enchantment> enchantment, int level) {
        //? if >=1.21 {
        return net.minecraft.world.item.enchantment.Enchantment.getFullname(enchantment, level);
        //?} else
        //return enchantment.value().getFullname(level);
    }

    /** A use that did its work on the server (the client swings no arm for it). */
    public static InteractionResult serverSuccess() {
        //? if >=1.21.2
        return InteractionResult.SUCCESS_SERVER;
        //? else
        //return InteractionResult.CONSUME;
    }
}
