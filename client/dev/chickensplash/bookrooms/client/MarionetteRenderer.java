package dev.chickensplash.bookrooms.client;

import dev.chickensplash.bookrooms.mob.MarionetteEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;

/** Draws the Marionette. A placeholder so far: nothing is drawn. */
public final class MarionetteRenderer extends NoopRenderer<MarionetteEntity> {
    public MarionetteRenderer(EntityRendererProvider.Context context) {
        super(context);
    }
}
