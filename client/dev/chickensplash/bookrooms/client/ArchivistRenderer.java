package dev.chickensplash.bookrooms.client;

import dev.chickensplash.bookrooms.mob.ArchivistEntity;
import dev.chickensplash.bookrooms.Bookrooms;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Draws the Archivist: an enderman's build in a bell-shaped robe of pages, with a book for a head whose
 * front cover swings open when it attacks. The model and its poses were worked out in
 * design/librarian.html. Its boxes are in assets/bookrooms/entity_models/archivist.json (see {@link ModelFile}),
 * which the showcase page draws from too, and tools/archivist.py paints the texture to that layout. Angles here are in degrees, as in the design page.
 */
public final class ArchivistRenderer extends MobRenderer<ArchivistEntity, ArchivistRenderer.State, ArchivistRenderer.Model> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Bookrooms.ID, "textures/entity/archivist.png");

    public ArchivistRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(ModelFile.load(context, "archivist").bakeRoot()), 0.5f);
    }

    /** What the model needs to know about one Archivist for one frame. */
    public static final class State extends LivingEntityRenderState {
        /** 0 standing to 1 on all fours; 0 cover closed to 1 open; the strike from 0 to 1, or -1 for none. */
        float crawl, open, strike = -1;
        byte kind;
        /** Ticks into coming out of a shelf or going into one. */
        float kindTime;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ArchivistEntity entity, State state, float partial) {
        super.extractRenderState(entity, state, partial);
        state.crawl = Mth.lerp(partial, entity.crawlAnimO, entity.crawlAnim);
        state.open = Mth.lerp(partial, entity.openAnimO, entity.openAnim);
        state.strike = entity.strikeTicks > 0 ? 1 - (entity.strikeTicks - partial) / ArchivistEntity.STRIKE_TICKS : -1;
        state.kind = entity.state();
        state.kindTime = entity.stateAge + partial;
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return TEXTURE;
    }

    static final class Model extends EntityModel<State> {
        private final ModelPart all, legL, legR, robe, torso, head, cover, armL, armR;

        Model(ModelPart root) {
            super(root);
            all = root.getChild("all");
            legL = all.getChild("leg_l");
            legR = all.getChild("leg_r");
            robe = all.getChild("robe");
            torso = all.getChild("torso");
            head = torso.getChild("head");
            cover = head.getChild("cover");
            armL = torso.getChild("arm_l");
            armR = torso.getChild("arm_r");
        }

        private static float ease(float t) {
            return t < 0 ? 0 : t > 1 ? 1 : t * t * (3 - 2 * t);
        }

        private static float rad(float degrees) {
            return degrees * Mth.DEG_TO_RAD;
        }

        @Override
        public void setupAnim(State s) {
            float t = s.ageInTicks / 20f, breath = Mth.sin(t * 1.6f);
            float walk = Math.min(1, s.walkAnimationSpeed), phase = s.walkAnimationPos * 0.5f;
            float stride = Mth.sin(phase) * walk;
            float hit = s.strike < 0 ? 0 : Mth.sin(s.strike * Mth.PI);
            float open = s.open, crawl = s.crawl;

            // Coming out of a shelf (or, run backwards, going into one): how far the reaching arm, the body and the straightening have got.
            float reach = 0, push = 1, up = 1, snap = 0, inShelf = 0;
            if (s.kind == ArchivistEntity.EMERGING) {
                float p = s.kindTime / ArchivistEntity.EMERGE_TICKS * 5;
                reach = ease(p / 1.1f);
                push = ease((p - 1.2f) / 1.8f);
                up = ease((p - 3.2f) / 0.9f);
                snap = ease((p - 4.2f) / 0.25f) * (1 - ease((p - 4.7f) / 0.4f));
                inShelf = 32 - reach * 5 - push * 27;
            } else if (s.kind == ArchivistEntity.LEAVING) {
                float q = s.kindTime / ArchivistEntity.LEAVE_TICKS;
                up = 1 - ease(q * 3);
                reach = 1;
                push = 1 - ease((q - 0.2f) / 0.8f);
                inShelf = 27 - push * 27;
            }

            // Standing: hunched, breathing, the long stride; the arms come up and the cover opens when it has something to kill.
            float hunch = 14 + walk * 6 + open * 6 + hit * 12 + (1 - up) * 26;
            float torsoX = hunch + breath * 1.2f, headX = -hunch * 0.6f + breath * 1.5f - hit * 8, headY = Mth.sin(t * 0.5f) * 6 * (1 - open);
            float hang = -hunch + 3, raised = -115 - hit * 30;
            float armLX = Mth.lerp(open, hang + breath - stride * 16, raised), armRX = Mth.lerp(open, hang - breath + stride * 16, raised);
            float armSpread = 3 + open * 8;
            float legLX = stride * 14, legRX = -stride * 14;
            if (up < 1) {
                armRX = -(1 - up) * (20 + reach * 70) - 11;
                armLX = -(1 - up) * push * 55 - 11;
                legLX = Mth.sin(push * Mth.TWO_PI) * 14;
                legRX = -legLX;
            }

            // On all fours: body level, legs trailing, an arm and the opposite leg swinging forward together, lifted clear, while the other two stay down.
            float swing = Mth.sin(phase) * walk, liftA = Math.max(0, Mth.cos(phase)) * walk, liftB = Math.max(0, -Mth.cos(phase)) * walk, back = 54;
            torsoX = Mth.lerp(crawl, torsoX, 84 + swing * 2);
            headX = Mth.lerp(crawl, headX, -76);
            headY = Mth.lerp(crawl, headY, swing * 5);
            armLX = Mth.lerp(crawl, armLX, -136 - swing * 16 - liftA * 9);
            armRX = Mth.lerp(crawl, armRX, -136 + swing * 16 - liftB * 9);
            legLX = Mth.lerp(crawl, legLX, back + swing * 13 + liftB * 7);
            legRX = Mth.lerp(crawl, legRX, back - swing * 13 + liftA * 7);

            // Turning the design page's angles into the game's: the same about x, the other way about y and z.
            torso.xRot = rad(torsoX);
            torso.zRot = -rad(crawl * swing * 3);
            head.xRot = rad(headX) + rad(s.xRot) * (1 - crawl);
            head.yRot = -rad(headY) + rad(Math.clamp(s.yRot, -50f, 50f));
            cover.yRot = -rad(115 * Math.max(open, snap));
            armL.xRot = rad(armLX);
            armR.xRot = rad(armRX);
            armL.zRot = rad(Mth.lerp(crawl, armSpread, 4));
            armR.zRot = -armL.zRot;
            legL.xRot = rad(legLX);
            legR.xRot = rad(legRX);
            robe.xRot = rad(crawl * back);
            // The whole figure: a little bob as it walks, down by the height its trailing legs lose and back so the hitbox sits under its middle
            // when it crawls, forward in a lunge when it strikes, and back inside the shelf it is coming out of.
            all.y = 24 - Math.abs(Mth.cos(phase)) * 0.8f * walk * (1 - crawl) + crawl * (30 - 30 * Mth.cos(rad(back)));
            all.z = crawl * 6 - hit * 7 + inShelf;
        }
    }
}
