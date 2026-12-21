package dev.chickensplash.bookrooms;

import dev.chickensplash.bookrooms.archivist.ArchivistEntity;
import dev.chickensplash.bookrooms.book.BookEntity;
import dev.chickensplash.bookrooms.lantern.LanternMob;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * Who belongs in the library, the one rule its hunters share: the Archivist and the living lanterns
 * (the Chainwarden, the Marionette and the Soulwick) kill everything alive that is foreign to it, players and mobs
 * alike, and leave its own alone until one of them hurts them.
 */
public final class Library {
    private Library() {}

    /**
     * What the library's hunters go for: everything alive except the library's own, which are the Archivists,
     * the living lanterns, flying books, endermen, creepers and bats.
     */
    public static boolean isPrey(LivingEntity entity) {
        return !(entity instanceof ArchivistEntity || entity instanceof LanternMob || entity instanceof BookEntity || entity instanceof Enderman
            || entity instanceof Creeper || entity instanceof Bat || entity instanceof ArmorStand);
    }

    /** Prey that can be gone for right now: alive, and not a player in creative or spectator (as vanilla's mobs). */
    public static boolean isLivePrey(LivingEntity entity) {
        return entity.isAlive() && !entity.isRemoved() && !entity.isSpectator() && !(entity instanceof Player p && p.isCreative()) && isPrey(entity);
    }

    /**
     * A hunter's target goal: the nearest prey it sees, player or not, looking as far up and down as across;
     * once seen, followed seen or not until it is out of the hunter's follow range. {@code also} lets a
     * hunter leave some prey alone (one it has just given up on).
     */
    public static NearestAttackableTargetGoal<LivingEntity> seek(Mob hunter, Predicate<LivingEntity> also) {
        //? if >=1.21.2
        return new NearestAttackableTargetGoal<>(hunter, LivingEntity.class, 10, false, false, (entity, level) -> isPrey(entity) && also.test(entity)) {
        //? else
        //return new NearestAttackableTargetGoal<>(hunter, LivingEntity.class, 10, false, false, entity -> isPrey(entity) && also.test(entity)) {
            @Override
            protected AABB getTargetSearchArea(double range) {
                return mob.getBoundingBox().inflate(range);
            }
        };
    }
}
