package dev.chickensplash.bookrooms.compat;

// Before 1.20.5 only: an entity defined its synced data straight on its SynchedEntityData, with no builder.
//? if <1.20.5 {
/*import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;

// SynchedEntityData.Builder's one call, so an entity's defineSynchedData reads the same on every version.
public record SynchedData(SynchedEntityData data) {
    public <T> SynchedData define(EntityDataAccessor<T> key, T value) {
        data.define(key, value);
        return this;
    }
}
*///?}
