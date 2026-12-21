package dev.chickensplash.bookrooms.client.compat;

// Before 1.21.2 only: the render-state way of drawing that the mod's renderers are written for (see MobRenderer).
//? if <1.21.2 {
/*import net.minecraft.client.model.geom.ModelPart;

// A model posed from a render state, as the game's are from 1.21.2 (MobRenderer hands it to the game as one of
// its own).
public abstract class EntityModel<S extends LivingEntityRenderState> {
    protected final ModelPart root;

    protected EntityModel(ModelPart root) {
        this.root = root;
    }

    public ModelPart root() {
        return root;
    }

    // As the game's: every part back to how the model file has it, for the subclass to pose.
    public void setupAnim(S state) {
        root.getAllParts().forEach(ModelPart::resetPose);
    }
}
*///?}
