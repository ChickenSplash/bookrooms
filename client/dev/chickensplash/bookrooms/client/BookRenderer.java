package dev.chickensplash.bookrooms.client;

import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.book.BookArmorItem;
import dev.chickensplash.bookrooms.book.BookEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Draws a flying book: the mod's own model, a spine with two halves (a cover, its pages and one loose page) flapping
 * like wings. The spine is level and across the way the book flies, the open side forward, and each
 * half hangs from the edge where its cover meets the spine. Its boxes are in
 * assets/bookrooms/entity_models/book.json (see {@link ModelFile}), which the showcase page draws from
 * too, and tools/book.py paints the texture to that layout. A claimed book also gets its bookmark ribbon,
 * a sheet in the model that is clear in book.png and drawn again from book_ribbon.png in its dye colour, and its armour,
 * if it wears any: plates round its covers and spine, a model of their own with the same parts (entity_models/book_armor.json,
 * made with its textures, one a kind, by tools/book_armor.py).
 */
public final class BookRenderer extends MobRenderer<BookEntity, BookRenderer.State, BookRenderer.Model> {
    private static final Identifier TEXTURE = Bookrooms.id("textures/entity/book.png");
    private static final Identifier RIBBON = Bookrooms.id("textures/entity/book_ribbon.png");

    public static final class State extends LivingEntityRenderState {
        /** The ribbon's DyeColor id, or -1 for a wild book. */
        int ribbon = -1;
        /** The armour it wears, or null. */
        BookArmorItem.Kind armor;
    }

    public BookRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(ModelFile.load(context, "book").bakeRoot()), 0.15f);
        addLayer(new Armor(this, new Model(ModelFile.load(context, "book_armor").bakeRoot())));
        addLayer(new Ribbon(this));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BookEntity book, State state, float partial) {
        super.extractRenderState(book, state, partial);
        state.ribbon = book.ribbonColour();
        state.armor = BookArmorItem.kind(book.armor());
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return TEXTURE;
    }

    /** The plates round its covers and spine: a model of their own that moves as the book does. */
    private static final class Armor extends RenderLayer<State, Model> {
        private final Model plates;

        Armor(RenderLayerParent<State, Model> parent, Model plates) {
            super(parent);
            this.plates = plates;
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, State state, float yRot, float xRot) {
            if (state.armor == null || state.isInvisible) return;
            coloredCutoutModelCopyLayerRender(plates, Bookrooms.id("textures/entity/book_armor/" + state.armor.key() + ".png"),
                pose, collector, light, state, 0xFFFFFFFF, 1);
        }
    }

    /** The bookmark ribbon of a claimed book, in its dye colour. */
    private static final class Ribbon extends RenderLayer<State, Model> {
        Ribbon(RenderLayerParent<State, Model> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, State state, float yRot, float xRot) {
            if (state.ribbon < 0 || state.isInvisible) return;
            int rgb = BookEntity.ribbonRgb(net.minecraft.world.item.DyeColor.byId(state.ribbon));
            coloredCutoutModelCopyLayerRender(getParentModel(), RIBBON, pose, collector, light, state, 0xFF000000 | rgb, 1);
        }
    }

    /** A loose page's angle from the middle of the book as a share of its half's, and how far behind the flap it runs (radians of the flap). */
    private static final float LEAF_SHARE = 0.45f, LEAF_LAG = 0.6f;

    static final class Model extends EntityModel<State> {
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
        public void setupAnim(State state) {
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
