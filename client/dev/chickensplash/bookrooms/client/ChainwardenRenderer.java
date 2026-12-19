package dev.chickensplash.bookrooms.client;

import dev.chickensplash.bookrooms.mob.ChainwardenEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;

/** Draws the Chainwarden. A placeholder so far: nothing is drawn. */
public final class ChainwardenRenderer extends NoopRenderer<ChainwardenEntity> {
    public ChainwardenRenderer(EntityRendererProvider.Context context) {
        super(context);
    }
}
