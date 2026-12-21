package dev.chickensplash.bookrooms.mixin;

// Before 1.21 only, where every portal block leads to the Nether: from 1.21 a portal block says where it leads
// (PortalBlock.getPortalDestination). The build names this mixin in the mixin config only where it has a body
// (buildSrc's bookrooms.gradle.kts).
//? if <1.21 {
/*import dev.chickensplash.bookrooms.portal.PortalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.PortalInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// An entity that has waited out its time in a bookshelf portal goes to the other side of the mod's portals
// (Portals), not to the Nether: the same wait, the same cooldown, and the game's own way of moving it there.
@Mixin(Entity.class)
abstract class EntityPortalMixin {
    @Shadow
    protected boolean isInsidePortal;

    @Shadow
    protected BlockPos portalEntrancePos;

    // The bookshelf portal it is standing in this tick, or null.
    @Unique
    private PortalBlock bookrooms$portal() {
        Entity self = (Entity) (Object) this;
        if (!isInsidePortal || portalEntrancePos == null || !(self.level() instanceof ServerLevel level)) return null;
        return level.getBlockState(portalEntrancePos).getBlock() instanceof PortalBlock portal ? portal : null;
    }

    @Redirect(method = "handleNetherPortal", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/MinecraftServer;getLevel(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/server/level/ServerLevel;"))
    private ServerLevel bookrooms$otherSide(MinecraftServer server, ResourceKey<Level> nether) {
        PortalBlock portal = bookrooms$portal();
        return portal != null ? portal.portals().otherSide((ServerLevel) ((Entity) (Object) this).level()) : server.getLevel(nether);
    }

    // A server without the Nether still has the Bookrooms.
    @Redirect(method = "handleNetherPortal", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;isNetherEnabled()Z"))
    private boolean bookrooms$open(MinecraftServer server) {
        return bookrooms$portal() != null || server.isNetherEnabled();
    }

    @Inject(method = "findDimensionEntryPoint", at = @At("HEAD"), cancellable = true)
    private void bookrooms$arrival(ServerLevel destination, CallbackInfoReturnable<PortalInfo> cir) {
        PortalBlock portal = bookrooms$portal();
        Entity self = (Entity) (Object) this;
        if (portal != null) cir.setReturnValue(portal.portals().destination((ServerLevel) self.level(), self, portalEntrancePos));
    }
}
*///?}
