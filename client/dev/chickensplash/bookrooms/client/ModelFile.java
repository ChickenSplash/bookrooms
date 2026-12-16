package dev.chickensplash.bookrooms.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.chickensplash.bookrooms.Bookrooms;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.core.Direction;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;

/**
 * Reads a mob's model from assets/bookrooms/entity_models/&lt;name&gt;.json: the one description of its
 * boxes, which the showcase page draws from too (tools/models.py copies it there). The file is in the
 * game's own terms: pixels, y down with the feet at 24, the front towards -z. A part has a name, a
 * pivot (relative to its parent's), boxes (where on the texture, the corner nearest the origin, the
 * size, and optionally "faces": which of its faces to draw, by the game's names for them, down being the
 * one at the lowest y) and child parts that move with it.
 */
final class ModelFile {
    private ModelFile() {
    }

    static LayerDefinition load(EntityRendererProvider.Context context, String name) {
        Identifier id = Identifier.fromNamespaceAndPath(Bookrooms.ID, "entity_models/" + name + ".json");
        try (Reader reader = context.getResourceManager().openAsReader(id)) {
            JsonObject json = GsonHelper.parse(reader);
            MeshDefinition mesh = new MeshDefinition();
            for (JsonElement part : json.getAsJsonArray("parts")) add(mesh.getRoot(), part.getAsJsonObject());
            JsonArray size = json.getAsJsonArray("size");
            return LayerDefinition.create(mesh, size.get(0).getAsInt(), size.get(1).getAsInt());
        } catch (IOException e) {
            throw new UncheckedIOException("Bookrooms: can't read " + id, e);
        }
    }

    private static void add(PartDefinition parent, JsonObject part) {
        CubeListBuilder boxes = CubeListBuilder.create();
        for (JsonElement element : part.getAsJsonArray("boxes")) {
            JsonObject box = element.getAsJsonObject();
            JsonArray uv = box.getAsJsonArray("uv"), from = box.getAsJsonArray("from"), size = box.getAsJsonArray("size");
            boxes.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt());
            if (box.has("faces")) {
                // A flat sheet names the one face to draw: both faces of a box with no thickness are in the same place and would flicker.
                Set<Direction> faces = EnumSet.noneOf(Direction.class);
                for (JsonElement face : box.getAsJsonArray("faces")) faces.add(Direction.byName(face.getAsString()));
                boxes.addBox(f(from, 0), f(from, 1), f(from, 2), f(size, 0), f(size, 1), f(size, 2), faces);
            } else {
                boxes.addBox(f(from, 0), f(from, 1), f(from, 2), f(size, 0), f(size, 1), f(size, 2));
            }
        }
        JsonArray pivot = part.getAsJsonArray("pivot");
        PartDefinition made = parent.addOrReplaceChild(part.get("name").getAsString(), boxes, PartPose.offset(f(pivot, 0), f(pivot, 1), f(pivot, 2)));
        for (JsonElement child : part.getAsJsonArray("children")) add(made, child.getAsJsonObject());
    }

    private static float f(JsonArray array, int index) {
        return array.get(index).getAsFloat();
    }
}
