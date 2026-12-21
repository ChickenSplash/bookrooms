package dev.chickensplash.bookrooms.lantern;

import dev.chickensplash.bookrooms.Library;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;

/**
 * What the living lanterns share (see {@link LivingLanternBlock}): what wakes one, turning the block into
 * its mob and the mob back into the block.
 *
 * <p>A hanging one watches its own column: the air under it down to the first block with a shape to stand
 * on, however far (a gallery's well is 30 blocks), and nothing beyond it, so never the floors below. Any
 * prey there wakes it, a player or a mob (the library's one rule, {@link Library#isPrey}). One standing on a
 * floor, where its mob settled with no ceiling to go back to, watches the blocks round itself instead.
 */
public final class Lanterns {
    /** How far down a hanging lantern looks. */
    private static final int MAX_DROP = 48;
    /** How far a standing one looks: this far sideways, and a block up. */
    private static final double STANDING_RANGE = 1.5;
    /** How long a lantern sleeps after its mob has gone back in (10 seconds), so it doesn't wake under the prey it just gave up on. */
    public static final int REST_TICKS = 200;

    private Lanterns() {}

    /** The prey a lantern can see from where it is, or null: nothing wakes in peaceful, where its mob couldn't stay. */
    static LivingEntity preyBelow(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return null;
        AABB box;
        if (state.getValue(LanternBlock.HANGING)) {
            BlockPos.MutableBlockPos at = pos.mutable();
            int bottom = pos.getY();
            for (int i = 1; i <= MAX_DROP; i++) {
                at.setY(pos.getY() - i);
                if (at.getY() < level.getMinY() || !level.getBlockState(at).getCollisionShape(level, at).isEmpty()) break;
                bottom = at.getY();
            }
            if (bottom == pos.getY()) return null;
            box = new AABB(pos.getX(), bottom, pos.getZ(), pos.getX() + 1, pos.getY(), pos.getZ() + 1);
        } else {
            box = new AABB(pos).inflate(STANDING_RANGE, 0, STANDING_RANGE).expandTowards(0, 1, 0);
        }
        LivingEntity nearest = null;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box, Library::isLivePrey)) {
            if (nearest == null || entity.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) < nearest.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5)) nearest = entity;
        }
        return nearest;
    }

    /** As {@link #wake(ServerLevel, BlockPos, BlockState, BlockEntity, LivingEntity, boolean)}, with the block entity that is there. */
    static Mob wake(ServerLevel level, BlockPos pos, BlockState state, LivingEntity prey, boolean remove) {
        return wake(level, pos, state, level.getBlockEntity(pos), prey, remove);
    }

    /**
     * The lantern at pos turns into its mob, which goes for prey (when it can be gone for). The mob is made
     * with its feet at the bottom centre of the lantern's block and told where it woke ({@link LanternMob#woken}),
     * so the wake itself, the fall and the unfolding, is the mob's own. It never despawns: it is the lantern.
     *
     * @param remove take the block away too (false when it is being broken, which does that itself)
     * @return the mob, or null if none could be made or it has no room to come out (then the lantern stays as it was)
     */
    static Mob wake(ServerLevel level, BlockPos pos, BlockState state, BlockEntity blockEntity, LivingEntity prey, boolean remove) {
        if (!(state.getBlock() instanceof LivingLanternBlock block)) return null;
        Mob mob = block.mob().create(level, EntitySpawnReason.TRIGGERED);
        if (mob == null) return null;
        CompoundTag saved = blockEntity instanceof LivingLanternBlockEntity lantern ? lantern.mob() : null;
        if (saved != null && !saved.isEmpty()) mob.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        float yaw = level.getRandom().nextFloat() * 360;
        if (prey != null) yaw = (float) (Math.toDegrees(Math.atan2(prey.getZ() - (pos.getZ() + 0.5), prey.getX() - (pos.getX() + 0.5))) - 90);
        mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setPersistenceRequired();
        // Woken by prey below (not broken): only where the mob has room to come out.
        if (remove && mob instanceof LanternMob lanternMob && !lanternMob.hasRoom(level, pos, state)) return null;
        if (remove) level.removeBlock(pos, false);
        if (mob instanceof LanternMob lanternMob) lanternMob.woken(pos, state, prey != null && Library.isLivePrey(prey) ? prey : null);
        level.addFreshEntity(mob);
        return mob;
    }

    /** Whether a mob could turn back into this lantern here: nothing in the block's place, and what it hangs from or stands on is there. */
    public static boolean canHang(ServerLevel level, BlockPos pos, BlockState state) {
        return state.getBlock() instanceof LivingLanternBlock && level.getBlockState(pos).canBeReplaced() && level.getFluidState(pos).isEmpty()
            && state.canSurvive(level, pos);
    }

    /**
     * A mob turns back into its lantern: the block goes at pos holding the mob's saved data, and the mob is
     * gone. The lantern then sleeps for REST_TICKS whatever comes under it. False (and nothing changes) when
     * it can't be there ({@link #canHang}).
     *
     * @param state the lantern to become: its block's default state with HANGING set (false to stand on the
     *     floor), and for the copper one its STAGE
     */
    public static boolean hang(ServerLevel level, BlockPos pos, BlockState state, Mob mob) {
        if (!canHang(level, pos, state)) return false;
        level.setBlockAndUpdate(pos, state);
        if (!(level.getBlockEntity(pos) instanceof LivingLanternBlockEntity lantern)) return false;
        mob.setTarget(null);
        lantern.keep(level, mob, REST_TICKS);
        mob.discard();
        return true;
    }
}
