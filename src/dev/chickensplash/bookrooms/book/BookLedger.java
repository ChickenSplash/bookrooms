package dev.chickensplash.bookrooms.book;

import dev.chickensplash.bookrooms.compat.Compat;
import dev.chickensplash.bookrooms.compat.Tags;
import dev.chickensplash.bookrooms.Bookrooms;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
//? if >=1.21.5
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

/**
 * Every claimed flying book on the server and where it was last seen, so the book staff's menu (see
 * {@link BooksMenu}) can list a player's books even when they are far away in unloaded chunks. A book is
 * known by its book id (kept in its saved data, so it lasts through nests, which give a book a new entity
 * UUID each time it comes out). Kept up to date by the books themselves (every second while they fly, and on
 * each change), by the nests they rest in, and dropped when a book dies. Saved with the world (from
 * MinecraftServerMixin) to {@code bookrooms-books.json} in the world folder.
 */
public final class BookLedger {
    /** One book, as last seen. */
    public static final class Entry {
        final UUID id, owner;
        /** The book's entity while it flies; null while it rests in a nest. */
        UUID entity;
        /** Its name (a name tag), or null. */
        String name;
        int ribbon;
        BookEntity.Mode mode = BookEntity.Mode.FOLLOW;
        float health, maxHealth = 2;
        ResourceKey<Level> dimension = Level.OVERWORLD;
        Vec3 pos = Vec3.ZERO;
        /** The nest it rests in, or null while it flies. */
        BlockPos nest;
        /** Its ability's enchantment id and level (see BookEntity.ability), or null. */
        String ability;
        int abilityLevel;

        Entry(UUID id, UUID owner) {
            this.id = id;
            this.owner = owner;
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<UUID, Entry> BOOKS = new LinkedHashMap<>();
    private static MinecraftServer server;
    private static Path file;
    private static boolean dirty;

    private BookLedger() {}

    /** The ledger of this server, read from its world the first time. */
    private static Map<UUID, Entry> books(MinecraftServer of) {
        if (of != server) load(of);
        return BOOKS;
    }

    private static Entry entry(MinecraftServer of, UUID id, UUID owner) {
        Entry e = books(of).get(id);
        if (e == null || !e.owner.equals(owner)) {
            e = new Entry(id, owner);
            BOOKS.put(id, e);
        }
        return e;
    }

    /** A claimed book in the air: where it is and how it is now. */
    static void seen(BookEntity book) {
        // A dying book is removed partway through its tick (LivingEntity.tickDeath): seeing it after that would put it back.
        if (!(book.level() instanceof ServerLevel level) || book.ownerId() == null || book.isRemoved() || book.isDeadOrDying()) return;
        Entry e = entry(level.getServer(), book.bookId(), book.ownerId());
        e.entity = book.getUUID();
        e.nest = null;
        e.name = book.hasCustomName() ? book.getCustomName().getString() : null;
        e.ribbon = Math.max(0, book.ribbonColour());
        e.mode = book.mode();
        e.health = book.getHealth();
        e.maxHealth = book.getMaxHealth();
        e.dimension = level.dimension();
        e.pos = book.position();
        var ability = book.ability();
        e.ability = ability == null ? null : ability.unwrapKey().map(k -> k.identifier().toString()).orElse(null);
        e.abilityLevel = book.abilityLevel();
        dirty = true;
    }

    /**
     * A claimed book resting in the nest at pos, as its saved data there. A book stored before the ledger
     * existed gets its book id now: true if the tag changed (the nest must be saved).
     */
    static boolean nested(ServerLevel level, BlockPos pos, CompoundTag tag) {
        UUID owner = BookEntity.ownerOf(tag);
        if (owner == null) return false;
        UUID id = BookEntity.idOf(tag);
        boolean added = id == null;
        if (added) {
            id = UUID.randomUUID();
            Tags.store(tag, "book_id", UUIDUtil.CODEC, id);
        }
        Entry e = entry(level.getServer(), id, owner);
        e.entity = null;
        e.nest = pos.immutable();
        //? if >=1.21.5 {
        e.name = Tags.read(tag, "CustomName", ComponentSerialization.CODEC).map(Component::getString).orElse(null);
        //?} else {
        /*// Saved as JSON text before 1.21.5.
        //? if >1.20.1 {
        Component name = Tags.string(tag, "CustomName").map(json -> Component.Serializer.fromJson(json, level.registryAccess())).orElse(null);
        //?} else
        //Component name = Tags.string(tag, "CustomName").map(Component.Serializer::fromJson).orElse(null);
        e.name = name == null ? null : name.getString();
        *///?}
        e.ribbon = BookEntity.ribbonOf(tag).getId();
        e.mode = BookEntity.modeOf(tag);
        e.health = Tags.floatOr(tag, "Health", e.maxHealth);
        e.dimension = level.dimension();
        e.pos = Vec3.atCenterOf(pos);
        e.ability = BookEntity.abilityOf(tag);
        e.abilityLevel = Tags.intOr(tag, "ability_level", 0);
        dirty = true;
        return added;
    }

    /** A claimed book is gone for good (killed, or removed): unless it only went into a nest, which keeps it. */
    static void gone(BookEntity book) {
        if (!(book.level() instanceof ServerLevel level) || book.ownerId() == null) return;
        Entry e = books(level.getServer()).get(book.bookId());
        if (e != null && book.getUUID().equals(e.entity)) {
            BOOKS.remove(e.id);
            dirty = true;
        }
    }

    /** A player's books, in the order they were claimed. */
    static List<Entry> of(MinecraftServer of, UUID owner) {
        List<Entry> list = new ArrayList<>();
        for (Entry e : books(of).values()) if (e.owner.equals(owner)) list.add(e);
        return list;
    }

    /** How many books a player has claimed (see BookEntity.MAX_PER_PLAYER). */
    static int count(MinecraftServer of, UUID owner) {
        int n = 0;
        for (Entry e : books(of).values()) if (e.owner.equals(owner)) n++;
        return n;
    }

    /** The book in the air, if its chunk is loaded (and it is that book); null otherwise. */
    static BookEntity flying(MinecraftServer of, Entry e) {
        if (e.entity == null) return null;
        ServerLevel level = of.getLevel(e.dimension);
        return level != null && level.getEntity(e.entity) instanceof BookEntity book && book.isAlive()
            && e.id.equals(book.bookId()) ? book : null;
    }

    /** The nest the book rests in, if its chunk is loaded and the book is still in it; null otherwise. */
    static BookNestBlockEntity nest(MinecraftServer of, Entry e) {
        if (e.nest == null) return null;
        ServerLevel level = of.getLevel(e.dimension);
        return level != null && level.isLoaded(e.nest) && level.getBlockEntity(e.nest) instanceof BookNestBlockEntity nest
            && nest.has(e.id) ? nest : null;
    }

    /** Tells a book a mode from the menu: only a book in loaded chunks hears it. True if it changed (false: out of reach, or in that mode already). */
    static boolean setMode(MinecraftServer of, Entry e, BookEntity.Mode to) {
        BookEntity book = flying(of, e);
        if (book != null) {
            if (book.mode() == to) return false;
            book.setMode(to);
            BookStaffItem.changed((ServerLevel) book.level(), book.position());
            return true;
        }
        BookNestBlockEntity nest = nest(of, e);
        if (nest == null || e.mode == to) return false;
        nest.setMode((ServerLevel) nest.getLevel(), e.id, to);
        BookStaffItem.changed((ServerLevel) nest.getLevel(), Vec3.atCenterOf(nest.getBlockPos()));
        return true;
    }

    private static void load(MinecraftServer of) {
        server = of;
        file = of.getWorldPath(LevelResource.ROOT).resolve("bookrooms-books.json");
        BOOKS.clear();
        dirty = false;
        if (!Files.exists(file)) return;
        try {
            for (var element : GSON.fromJson(Files.readString(file), JsonArray.class)) {
                JsonObject o = element.getAsJsonObject();
                Entry e = new Entry(UUID.fromString(o.get("id").getAsString()), UUID.fromString(o.get("owner").getAsString()));
                if (o.has("entity")) e.entity = UUID.fromString(o.get("entity").getAsString());
                if (o.has("name")) e.name = o.get("name").getAsString();
                e.ribbon = o.get("ribbon").getAsInt();
                e.mode = BookEntity.Mode.of(o.get("mode").getAsString());
                e.health = o.get("health").getAsFloat();
                e.maxHealth = o.get("max_health").getAsFloat();
                e.dimension = ResourceKey.create(Registries.DIMENSION, Compat.id(o.get("dimension").getAsString()));
                e.pos = new Vec3(o.get("x").getAsDouble(), o.get("y").getAsDouble(), o.get("z").getAsDouble());
                if (o.has("nest")) e.nest = BlockPos.of(o.get("nest").getAsLong());
                if (o.has("ability")) {
                    e.ability = o.get("ability").getAsString();
                    e.abilityLevel = o.get("ability_level").getAsInt();
                }
                // Dead books the first menu (0.18) put back by mistake.
                if (e.health > 0) BOOKS.put(e.id, e);
                else dirty = true;
            }
        } catch (IOException | RuntimeException ex) {
            Bookrooms.LOG.warn("Couldn't read {}: the book staff's menu starts again from the books it sees", file, ex);
        }
    }

    /** With the world (from MinecraftServerMixin): written only when something changed. */
    public static void save(MinecraftServer of) {
        if (of != server || !dirty) return;
        JsonArray list = new JsonArray();
        for (Entry e : BOOKS.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", e.id.toString());
            o.addProperty("owner", e.owner.toString());
            if (e.entity != null) o.addProperty("entity", e.entity.toString());
            if (e.name != null) o.addProperty("name", e.name);
            o.addProperty("ribbon", e.ribbon);
            o.addProperty("mode", e.mode.name());
            o.addProperty("health", e.health);
            o.addProperty("max_health", e.maxHealth);
            o.addProperty("dimension", e.dimension.identifier().toString());
            o.addProperty("x", e.pos.x);
            o.addProperty("y", e.pos.y);
            o.addProperty("z", e.pos.z);
            if (e.nest != null) o.addProperty("nest", e.nest.asLong());
            if (e.ability != null) {
                o.addProperty("ability", e.ability);
                o.addProperty("ability_level", e.abilityLevel);
            }
            list.add(o);
        }
        try {
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(list));
            Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            dirty = false;
        } catch (IOException ex) {
            Bookrooms.LOG.warn("Couldn't save {}", file, ex);
        }
    }
}
