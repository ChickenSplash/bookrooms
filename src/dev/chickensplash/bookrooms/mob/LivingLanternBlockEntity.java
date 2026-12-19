package dev.chickensplash.bookrooms.mob;

import dev.chickensplash.bookrooms.Bookrooms;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The mob asleep in a {@link LivingLanternBlock}: its saved entity data (health, name and so on; empty for
 * one that has never been out), as a book nest keeps its books, and the watch on the air below the lantern.
 */
public final class LivingLanternBlockEntity extends BlockEntity {
    /** It looks below itself this often (half a second); each lantern on its own tick, so they don't all look at once. */
    private static final int CHECK_EVERY = 10;
    /** Left out of a stored mob: where it was and who it was, which it gets afresh on the way out. */
    private static final String[] FORGOTTEN = {"Pos", "Motion", "Rotation", "UUID", "fall_distance", "Fire", "OnGround", "HurtTime"};

    private CompoundTag mob = new CompoundTag();
    /** Ticks before it will wake again, set when its mob has just gone back in ({@link Lanterns#REST_TICKS}). */
    private int rest;

    public LivingLanternBlockEntity(BlockPos pos, BlockState state) {
        super(Bookrooms.lanternType(), pos, state);
    }

    /** The mob's saved data, empty for one that has never been out. */
    CompoundTag mob() {
        return mob;
    }

    /** The mob goes back in: its data is kept (not where it was), and it sleeps for a while whatever walks under it. */
    void keep(ServerLevel level, Mob entity, int rest) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        entity.saveWithoutId(out);
        mob = out.buildResult();
        for (String key : FORGOTTEN) mob.remove(key);
        this.rest = rest;
        setChanged();
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, LivingLanternBlockEntity lantern) {
        if (!(level instanceof ServerLevel server)) return;
        if (lantern.rest > 0) {
            lantern.rest--;
            return;
        }
        if (Math.floorMod(server.getGameTime() + pos.hashCode(), CHECK_EVERY) != 0) return;
        LivingEntity prey = Lanterns.preyBelow(server, pos, state);
        // With no room to come out it looks again after a rest, not every half second.
        if (prey != null && Lanterns.wake(server, pos, state, lantern, prey, true) == null) lantern.rest = Lanterns.REST_TICKS;
        // The Soulwick's comes out now and then by itself, to roam.
        else if (prey == null && state.getBlock() instanceof SoulLivingLanternBlock soul && soul.wandersOut(server, pos)
            && Lanterns.wake(server, pos, state, lantern, null, true) == null) lantern.rest = Lanterns.REST_TICKS;
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        mob = in.read("mob", CompoundTag.CODEC).map(CompoundTag::copy).orElseGet(CompoundTag::new);
        rest = in.getIntOr("rest", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!mob.isEmpty()) out.store("mob", CompoundTag.CODEC, mob);
        if (rest > 0) out.putInt("rest", rest);
    }
}
