package dev.chickensplash.bookrooms.mixin;

import dev.chickensplash.bookrooms.mob.ArchivistEntity;
import dev.chickensplash.bookrooms.mob.BookEntity;
import dev.chickensplash.bookrooms.mob.ChainwardenEntity;
import dev.chickensplash.bookrooms.mob.MarionetteEntity;
import dev.chickensplash.bookrooms.mob.SoulwickEntity;
import dev.chickensplash.bookrooms.Bookrooms;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The mod's mobs' attributes, the same way on every loader. */
@Mixin(DefaultAttributes.class)
abstract class DefaultAttributesMixin {
    @Inject(method = "getSupplier", at = @At("HEAD"), cancellable = true)
    private static void bookrooms$supplier(EntityType<?> type, CallbackInfoReturnable<AttributeSupplier> cir) {
        if (type == Bookrooms.bookType()) cir.setReturnValue(BookEntity.ATTRIBUTES);
        if (type == Bookrooms.archivistType()) cir.setReturnValue(ArchivistEntity.ATTRIBUTES);
        if (type == Bookrooms.chainwardenType()) cir.setReturnValue(ChainwardenEntity.ATTRIBUTES);
        if (type == Bookrooms.marionetteType()) cir.setReturnValue(MarionetteEntity.ATTRIBUTES);
        if (type == Bookrooms.soulwickType()) cir.setReturnValue(SoulwickEntity.ATTRIBUTES);
    }

    @Inject(method = "hasSupplier", at = @At("HEAD"), cancellable = true)
    private static void bookrooms$has(EntityType<?> type, CallbackInfoReturnable<Boolean> cir) {
        if (type == Bookrooms.bookType() || type == Bookrooms.archivistType() || type == Bookrooms.chainwardenType()
            || type == Bookrooms.marionetteType() || type == Bookrooms.soulwickType()) cir.setReturnValue(true);
    }
}
