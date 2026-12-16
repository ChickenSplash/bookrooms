package dev.chickensplash.bookrooms.client;

import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.mob.BookEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Draws a flying book: the mod's own model, a spine with two halves (a cover, its pages and one loose page) flapping
 * like wings. The spine is level and across the way the book flies, the open side forward, and each
 * half hangs from the edge where its cover meets the spine. Its boxes are in
 * assets/bookrooms/entity_models/book.json (see {@link ModelFile}), which the showcase page draws from
 * too, and tools/book.py paints the texture to that layout.
 */
public final class BookRenderer extends MobRenderer<BookEntity, LivingEntityRenderState, BookRenderer.Model> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Bookrooms.ID, "textures/entity/book.png");

    public BookRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(ModelFile.load(context, "book").bakeRoot()), 0.15f);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    /** A loose page's angle from the middle of the book as a share of its half's, and how far behind the flap it runs (radians of the flap). */
    private static final float LEAF_SHARE = 0.45f, LEAF_LAG = 0.6f;

    static final class Model extends EntityModel<LivingEntityRenderState> {
        private final ModelPart upper, lower, leafUpper, leafLower;

        Model(ModelPart root) {
            super(root);
            ModelPart book = root.getChild("book");
            upper = book.getChild("upper");
            lower = book.getChild("lower");
            leafUpper = upper.getChild("leaf_upper");
            leafLower = lower.getChild("leaf_lower");
        }

        @Override
        public void setupAnim(LivingEntityRenderState state) {
            // From nearly shut to nearly flat, about three times a second.
            float open = 0.85f + 0.65f * Mth.sin(state.ageInTicks * 0.9f);
            upper.xRot = -open;
            lower.xRot = open;
            // A loose page over each half's pages, hinged at the spine: it trails a little behind its half and
            // stays nearer the middle, so the book shows pages between its covers when it opens.
            float trailing = 0.85f + 0.65f * Mth.sin(state.ageInTicks * 0.9f - LEAF_LAG);
            float lift = open - Math.min(LEAF_SHARE * trailing, open - 0.05f);
            leafUpper.xRot = lift;
            leafLower.xRot = -lift;
        }
    }
}
