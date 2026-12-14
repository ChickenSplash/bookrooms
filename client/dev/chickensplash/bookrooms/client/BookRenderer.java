package dev.chickensplash.bookrooms.client;

import dev.chickensplash.bookrooms.BookEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Draws a flying book with the enchanting table's book model and texture, its covers flapping like wings. */
public final class BookRenderer extends MobRenderer<BookEntity, LivingEntityRenderState, BookRenderer.Model> {
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/enchantment/enchanting_table_book.png");

    public BookRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(), 0.15f);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    /**
     * The vanilla book model, its spine level and across the way it flies and its open side forward, so
     * the covers snap open and shut like a mouth as it comes at you.
     * Entity models hang from 24 pixels above the feet, so the book sits a little above them.
     */
    static final class Model extends EntityModel<LivingEntityRenderState> {
        private final BookModel book;

        Model() {
            this(BookModel.createBodyLayer().bakeRoot());
        }

        private Model(net.minecraft.client.model.geom.ModelPart root) {
            super(root);
            book = new BookModel(root);
        }

        @Override
        public void setupAnim(LivingEntityRenderState state) {
            float t = state.ageInTicks;
            // Openness: about 1.5 lies the covers flat; less folds them up into a V.
            float open = 0.85f + 0.65f * Mth.sin(t * 0.9f);
            float flip = Mth.frac(t * 0.05f);
            book.setupAnim(new BookModel.State(open, flip, Mth.frac(flip + 0.5f)));
            root.y = 20;
            root.xRot = Mth.HALF_PI;
            // A quarter turn about the vertical: the open side from the book's left to its front (model -Z).
            root.yRot = Mth.HALF_PI;
        }
    }
}
