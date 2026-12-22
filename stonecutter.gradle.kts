// The Stonecutter controller: which version the sources in the repo are written for, and what the
// `//? if` comments in them can test.
plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "26.4-fabric"

stonecutter parameters {
    val loader = current.project.substringAfter('-')
    constants.match(loader, "fabric", "neoforge", "forge")
    properties { tags(current.version, loader) }

    // Renames, applied to the sources of the versions they name (and undone for the others), so the
    // code can use the newest name throughout.
    replacements {
        // 1.21.11 renamed ResourceLocation to Identifier.
        string(current.parsed < "1.21.11") {
            replace("Identifier", "ResourceLocation")
            replace(".identifier()", ".location()")
        }
        // 1.21 brought these factories of ResourceLocation (since renamed Identifier); before, its constructor and
        // these did. (Identifier.parse is Compat.id, as no replacement can span another's text.)
        string(current.parsed < "1.21") {
            replace("fromNamespaceAndPath(", "tryBuild(")
            replace("withDefaultNamespace(", "tryParse(")
        }
        // 1.21.9 brought copper chains, and the chain became the iron chain.
        string(current.parsed < "1.21.9") {
            replace("Blocks.IRON_CHAIN", "Blocks.CHAIN")
        }
        // Spelling fixes after 1.21.1.
        string(current.parsed <= "1.21.1") {
            replace("markPosForPostProcessing", "markPosForPostprocessing")
        }
        // Before 1.21.2 the game has no render states: the client draws through the mod's own small version of
        // that way (client/.../client/compat), and RenderType is where it was. Whole import lines only, so the
        // adapter can name the game's classes in full.
        string(current.parsed < "1.21.2") {
            replace("import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;", "import dev.chickensplash.bookrooms.client.compat.LivingEntityRenderState;")
            replace("import net.minecraft.client.renderer.entity.MobRenderer;", "import dev.chickensplash.bookrooms.client.compat.MobRenderer;")
            replace("import net.minecraft.client.model.EntityModel;", "import dev.chickensplash.bookrooms.client.compat.EntityModel;")
            replace("import net.minecraft.client.renderer.entity.layers.RenderLayer;", "import dev.chickensplash.bookrooms.client.compat.RenderLayer;")
            replace("import net.minecraft.client.renderer.entity.RenderLayerParent;", "import dev.chickensplash.bookrooms.client.compat.RenderLayerParent;")
            replace("import net.minecraft.client.renderer.entity.LivingEntityRenderer;", "import dev.chickensplash.bookrooms.client.compat.LivingEntityRenderer;")
            replace("import net.minecraft.client.renderer.SubmitNodeCollector;", "import dev.chickensplash.bookrooms.client.compat.SubmitNodeCollector;")
            replace("import net.minecraft.client.renderer.block.BlockModelRenderState;", "import dev.chickensplash.bookrooms.client.compat.BlockModelRenderState;")
            replace("import net.minecraft.client.renderer.block.BlockModelResolver;", "import dev.chickensplash.bookrooms.client.compat.BlockModelResolver;")
            replace("import net.minecraft.client.renderer.block.model.BlockDisplayContext;", "import dev.chickensplash.bookrooms.client.compat.BlockDisplayContext;")
            replace("import net.minecraft.util.LightCoordsUtil;", "import dev.chickensplash.bookrooms.client.compat.LightCoordsUtil;")
            replace("import net.minecraft.util.ARGB;", "import dev.chickensplash.bookrooms.client.compat.ARGB;")
            replace("import net.minecraft.client.renderer.rendertype.RenderTypes;", "import dev.chickensplash.bookrooms.client.compat.RenderTypes;")
            replace("import net.minecraft.client.renderer.rendertype.RenderType;", "import net.minecraft.client.renderer.RenderType;")
            replace("import net.minecraft.client.gui.GuiGraphicsExtractor;", "import dev.chickensplash.bookrooms.client.compat.GuiGraphicsExtractor;")
        }
        // Effects renamed after 1.21.1.
        string(current.parsed <= "1.21.1") {
            replace("MobEffects.SLOWNESS", "MobEffects.MOVEMENT_SLOWDOWN")
        }
        // EnderMan became Enderman after 1.21.1.
        string(current.parsed <= "1.21.1") {
            replace("Enderman", "EnderMan")
        }
        // 1.21.2 renamed MobSpawnType to EntitySpawnReason (and its SPAWN_EGG to SPAWN_ITEM_USE).
        string(current.parsed < "1.21.2") {
            replace("EntitySpawnReason", "MobSpawnType")
            replace("SPAWN_ITEM_USE", "SPAWN_EGG")
        }
        // 1.21.2 renamed DimensionTransition to TeleportTransition (the new one also says what is relative).
        string(current.parsed < "1.21.2") {
            replace("TeleportTransition", "DimensionTransition")
        }
        // 1.20.5 brought ColorParticleOption; before, the mod's own (src/.../compat/) stands in.
        string(current.parsed < "1.20.5") {
            replace("import net.minecraft.core.particles.ColorParticleOption;", "import dev.chickensplash.bookrooms.compat.ColorParticleOption;")
        }
        // Math.clamp is Java 21's; before 1.20.5 the game runs on Java 17, and its own does the same.
        string(current.parsed < "1.20.5") {
            replace("Math.clamp(", "net.minecraft.util.Mth.clamp(")
        }
        // 1.20.1's melee goal measures reach itself: the mod's own (src/.../compat/) asks the mob, as later ones do.
        string(current.parsed <= "1.20.1") {
            replace("import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;", "import dev.chickensplash.bookrooms.compat.MeleeAttackGoal;")
        }
        // 1.20.1 names a few of the game's classes otherwise.
        string(current.parsed <= "1.20.1") {
            replace("EnchantingTableBlockEntity", "EnchantmentTableBlockEntity")
        }
        // 1.20.1 way-finding: BlockPathTypes for PathType, and no PathfindingContext, so the mod's own stands in
        // (src/.../compat/), and the game's way to judge a place for a mob takes the level instead.
        string(current.parsed <= "1.20.1") {
            replace("import net.minecraft.world.level.pathfinder.PathType;", "import net.minecraft.world.level.pathfinder.BlockPathTypes;")
            replace("PathType.", "BlockPathTypes.")
            replace("import net.minecraft.world.level.pathfinder.PathfindingContext;", "import dev.chickensplash.bookrooms.compat.PathfindingContext;")
            replace("super.getPathTypeOfMob(context,", "super.getBlockPathType(context.level(),")
        }
        // In 1.20.1 a block's own behaviour (BlockBehaviour) is public, and an override can't narrow it.
        string(current.parsed <= "1.20.1") {
            replace("protected List<ItemStack> getDrops(", "public List<ItemStack> getDrops(")
            replace("protected boolean isRandomlyTicking(", "public boolean isRandomlyTicking(")
            replace("protected void randomTick(", "public void randomTick(")
            replace("protected BlockState updateShape(", "public BlockState updateShape(")
        }
        // Before 1.20.5 an entity's size by pose is getDimensions, and a public method.
        string(current.parsed < "1.20.5") {
            replace("protected EntityDimensions getDefaultDimensions(Pose pose)", "public EntityDimensions getDimensions(Pose pose)")
        }
        // 1.21.6 saves through ValueInput and ValueOutput; before, the mod's own of the same shape stand in
        // (src/.../compat/), over a CompoundTag.
        string(current.parsed < "1.21.6") {
            replace("net.minecraft.world.level.storage.ValueInput", "dev.chickensplash.bookrooms.compat.ValueInput")
            replace("net.minecraft.world.level.storage.ValueOutput", "dev.chickensplash.bookrooms.compat.ValueOutput")
        }
    }
}

// ./gradlew jars26: the newest version's jars alone. 1.21.1 and 1.20.1 are frozen at 0.20.0 for now (see docs/development.md, Older versions).
tasks.register("jars26") {
    group = "build"
    description = "Builds Minecraft 26.4 for every loader and copies the jars to build/jar/."
    dependsOn(listOf("fabric", "neoforge", "forge").map { ":26.4-$it:collectJar" })
}

// ./gradlew jars: every version's jar, in build/jar/<loader>/.
tasks.register("jars") {
    group = "build"
    description = "Builds every version and loader and copies the jars to build/jar/<loader>/."
    dependsOn(stonecutter.tasks.named("collectJar").map { it.values })
}
