package dev.chickensplash.bookrooms.client;

import dev.chickensplash.bookrooms.archivist.ArchivistEntity;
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
        /** The call to the books from 0 to 1, or -1 for none; 0 legs tucked under it on all fours to 1 trailing. */
        float summon = -1, trail = 1;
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
        state.summon = entity.summonTicks > 0 ? 1 - (entity.summonTicks - partial) / ArchivistEntity.SUMMON_TICKS : -1;
        state.trail = Mth.lerp(partial, entity.trailAnimO, entity.trailAnim);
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

        /** Standing in a shelf it is this many pixels down in the floor, to fit under 3 blocks of shelves. */
        private static final float SINK = 6;
        /** How far back its legs trail on all fours, in degrees: just out of a shelf, and once it has moved off. */
        private static final float TUCKED = 46, TRAILING = 54;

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
            float cast = s.summon < 0 ? 0 : ease(s.summon / 0.25f) * (1 - ease((s.summon - 0.7f) / 0.3f));
            float open = s.open, crawl = s.crawl, trail = s.trail;

            // Coming out of a shelf (or, run backwards, going into one). It starts wholly inside the shelf block, a block behind where it
            // stands: upright, arms down, and sunk into the floor far enough to fit under the shelves. Then it leans out of the face
            // (lean 0 to 1), slides out (slide), and straightens (up). Nothing ever goes out of the back of the shelf.
            float lean = 1, slide = 1, up = 1, snap = 0;
            if (s.kind == ArchivistEntity.EMERGING) {
                float p = s.kindTime / ArchivistEntity.EMERGE_TICKS * 5;
                lean = ease(p / 1.6f);
                slide = ease((p - 1.4f) / 1.8f);
                up = ease((p - 3.2f) / 0.9f);
                snap = ease((p - 4.2f) / 0.25f) * (1 - ease((p - 4.7f) / 0.4f));
            } else if (s.kind == ArchivistEntity.LEAVING) {
                float q = s.kindTime / ArchivistEntity.LEAVE_TICKS;
                up = 1 - ease(q * 4);
                slide = 1 - ease((q - 0.15f) / 0.5f);
                lean = 1 - ease((q - 0.6f) / 0.4f);
            } else if (s.kind == ArchivistEntity.HIDDEN) {
                lean = slide = up = 0;
            }

            // Standing: hunched, breathing, the long stride; the arms come up and the cover opens when it has something to kill,
            // and both arms are thrown up, head back, when it calls the books.
            float hunch = (14 + walk * 6 + open * 6 + hit * 12 + (1 - up) * 26) * lean;
            float torsoX = hunch + breath * 1.2f * lean, headX = -hunch * 0.6f + breath * 1.5f * lean - hit * 8 - cast * 18;
            float headY = Mth.sin(t * 0.5f) * 6 * (1 - open) * lean;
            float hang = -hunch + 3 * lean, raised = -115 - hit * 30;
            float armLX = Mth.lerp(cast, Mth.lerp(open, hang + breath - stride * 16, raised), -165);
            float armRX = Mth.lerp(cast, Mth.lerp(open, hang - breath + stride * 16, raised), -165);
            float armSpread = 3 + open * 8 + cast * 22;
            float legLX = stride * 14, legRX = -stride * 14;
            if (up < 1) {
                // One arm reaches out of the shelf, then the other as the body follows; a step on the way.
                armRX = -lean * ((1 - up) * 90 + 11);
                armLX = -lean * ((1 - up) * (26 + slide * 29) + 11);
                legLX = Mth.sin(slide * Mth.TWO_PI) * 14;
                legRX = -legLX;
            }
            float standY = 24 - Math.abs(Mth.cos(phase)) * 0.8f * walk + SINK * (1 - slide);

            // On all fours: body level, legs trailing, an arm and the opposite leg swinging forward together, lifted clear, while the other
            // two stay down. Its legs trail less far (and its hips ride higher) until it has moved off from a shelf it came out of.
            // In the shelf its legs are straight down into the floor, and they swing back only as its hips slide out.
            float swing = Mth.sin(phase) * walk, liftA = Math.max(0, Mth.cos(phase)) * walk, liftB = Math.max(0, -Mth.cos(phase)) * walk;
            float back = Mth.lerp(trail, TUCKED, TRAILING), legs = back * slide, level = 84 * lean;
            // How high its hips are off the floor, in pixels: where its trailing legs put them, and under the shelves while it is still upright.
            float hips = Math.min(30 * Mth.cos(rad(back)), 30.5f - 22.5f * Mth.cos(rad(level)));
            torsoX = Mth.lerp(crawl, torsoX, level + swing * 2);
            headX = Mth.lerp(crawl, headX, -76 * lean - cast * 15);
            headY = Mth.lerp(crawl, headY, swing * 5);
            armLX = Mth.lerp(crawl, armLX, (-136 - swing * 16 - liftA * 9) * lean);
            armRX = Mth.lerp(crawl, armRX, (-136 + swing * 16 - liftB * 9) * lean);
            legLX = Mth.lerp(crawl, legLX, legs + swing * 13 + liftB * 7);
            legRX = Mth.lerp(crawl, legRX, legs - swing * 13 + liftA * 7);

            // Turning the design page's angles into the game's: the same about x, the other way about y and z.
            torso.xRot = rad(torsoX);
            torso.zRot = -rad(crawl * swing * 3);
            head.xRot = rad(headX) + rad(s.xRot) * (1 - crawl);
            head.yRot = -rad(headY) + rad(Math.clamp(s.yRot, -50f, 50f));
            cover.yRot = -rad(115 * Math.max(Math.max(open, snap), cast));
            armL.xRot = rad(armLX);
            armR.xRot = rad(armRX);
            armL.zRot = rad(Mth.lerp(crawl, armSpread, 4));
            armR.zRot = -armL.zRot;
            legL.xRot = rad(legLX);
            legR.xRot = rad(legRX);
            robe.xRot = rad(crawl * legs);
            // The whole figure: a little bob as it walks, down by the height its trailing legs lose and back so the hitbox sits under its middle
            // when it crawls, forward in a lunge when it strikes, and a block back, inside the shelf, before it has slid out.
            all.y = Mth.lerp(crawl, standY, 24 + 30 - hips);
            all.z = crawl * trail * 6 - hit * 7 + 16 * (1 - slide);
        }
    }
}
