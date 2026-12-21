package dev.chickensplash.bookrooms.mixin;

import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.archivist.ArchivistEntity;
import dev.chickensplash.bookrooms.book.BookEntity;
import dev.chickensplash.bookrooms.lantern.ChainwardenEntity;
import dev.chickensplash.bookrooms.lantern.MarionetteEntity;
import dev.chickensplash.bookrooms.lantern.SoulwickEntity;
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
        if (type == Content.bookType()) cir.setReturnValue(BookEntity.ATTRIBUTES);
        if (type == Content.archivistType()) cir.setReturnValue(ArchivistEntity.ATTRIBUTES);
        if (type == Content.chainwardenType()) cir.setReturnValue(ChainwardenEntity.ATTRIBUTES);
        if (type == Content.marionetteType()) cir.setReturnValue(MarionetteEntity.ATTRIBUTES);
        if (type == Content.soulwickType()) cir.setReturnValue(SoulwickEntity.ATTRIBUTES);
    }

    @Inject(method = "hasSupplier", at = @At("HEAD"), cancellable = true)
    private static void bookrooms$has(EntityType<?> type, CallbackInfoReturnable<Boolean> cir) {
        if (type == Content.bookType() || type == Content.archivistType() || type == Content.chainwardenType()
            || type == Content.marionetteType() || type == Content.soulwickType()) cir.setReturnValue(true);
    }
}
