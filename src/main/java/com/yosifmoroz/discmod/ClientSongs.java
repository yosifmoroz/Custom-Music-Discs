package com.yosifmoroz.discmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Client side: keeps a cache of song audio received from servers, and a resource pack whose
 * sounds.json maps slot_1..slot_30 to whatever songs the current server has.
 */
public final class ClientSongs {
    public static final Path PACK = FMLPaths.GAMEDIR.get().resolve("discmod_cache").resolve("pack");
    private static final Path ASSETS = PACK.resolve("assets").resolve(Config.MODID);
    private static final Path AUDIO = ASSETS.resolve("sounds").resolve("custom");
    private static final Path SOUNDS_JSON = ASSETS.resolve("sounds.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Logger LOG = LogUtils.getLogger();
    private static final Component LOADING = Component.literal("Loading new songs...");

    private static List<Messages.SongInfo> songs = List.of();
    private static final Set<String> waiting = new HashSet<>();
    private static final Map<String, byte[][]> partial = new HashMap<>();
    private static Component status = Component.empty();

    public static List<Messages.SongInfo> songs() { return songs; }
    public static Component status() { return status; }

    /**
     * Called once at startup. Writes the pack folders plus the disc models and names,
     * since 1.20.1 needs one model per disc item.
     */
    public static void ensurePack() throws IOException {
        Files.createDirectories(AUDIO);
        Files.writeString(PACK.resolve("pack.mcmeta"),
                "{\"pack\":{\"pack_format\":15,\"description\":\"Custom songs\"}}");
        if (!Files.exists(SOUNDS_JSON)) Files.writeString(SOUNDS_JSON, "{}");

        Path models = ASSETS.resolve("models").resolve("item");
        Files.createDirectories(models);
        JsonObject lang = new JsonObject();
        for (int i = 1; i <= Discs.COUNT; i++) {
            JsonObject textures = new JsonObject();
            textures.addProperty("layer0", Config.DISC_TEXTURE);
            JsonObject model = new JsonObject();
            model.addProperty("parent", "minecraft:item/generated");
            model.add("textures", textures);
            Files.writeString(models.resolve("song_disc_" + i + ".json"), GSON.toJson(model));
            lang.addProperty("item." + Config.MODID + ".song_disc_" + i, "Song Disc " + i);
        }
        Path langDir = ASSETS.resolve("lang");
        Files.createDirectories(langDir);
        Files.writeString(langDir.resolve("en_us.json"), GSON.toJson(lang));
    }

    // ---------- packet handlers (main thread) ----------

    public static void onList(Messages.SongList p) {
        songs = List.copyOf(p.songs());
        SongDiscItem.TITLES = ClientSongs::titleFor;
        waiting.clear();
        partial.clear();
        for (Messages.SongInfo s : songs) {
            if (!Messages.ID.matcher(s.id()).matches()) continue;
            if (!Files.exists(ogg(s.id()))) {
                waiting.add(s.id());
                Net.toServer(new Messages.RequestSong(s.id()));
            }
        }
        if (waiting.isEmpty()) applySounds();
        else status = Component.literal("Getting " + waiting.size() + " song(s) from the server...");
        refreshScreen();
    }

    public static void onChunk(Messages.SongChunk c) {
        if (!waiting.contains(c.id())) return;
        if (c.total() <= 0 || c.total() > 100 || c.index() < 0 || c.index() >= c.total()) return;

        byte[][] parts = partial.computeIfAbsent(c.id(), k -> new byte[c.total()][]);
        if (parts.length != c.total()) return;
        parts[c.index()] = c.data();
        for (byte[] b : parts) if (b == null) return; // still waiting for pieces

        try {
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            for (byte[] b : parts) all.write(b);
            Path tmp = AUDIO.resolve(c.id() + ".part");
            Files.write(tmp, all.toByteArray());
            Files.move(tmp, ogg(c.id()), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            LOG.error("[discmod] Could not save song {}", c.id(), ex);
            status = Component.literal("Couldn't save a song: " + ex.getMessage());
        }
        partial.remove(c.id());
        waiting.remove(c.id());
        if (waiting.isEmpty()) applySounds();
    }

    public static void onStatus(Messages.Status p) {
        status = Component.literal(p.message());
    }

    // ---------- helpers ----------

    private static String titleFor(int slot) {
        for (Messages.SongInfo s : songs) if (s.slot() == slot) return s.title();
        return "Empty Song Disc";
    }

    /** Rewrites sounds.json for the current server's slots and reloads sounds (not the whole resource pack list). */
    private static void applySounds() {
        JsonObject root = new JsonObject();
        for (Messages.SongInfo s : songs) {
            if (!Messages.ID.matcher(s.id()).matches()) continue;
            JsonObject snd = new JsonObject();
            snd.addProperty("name", Config.MODID + ":custom/" + s.id());
            snd.addProperty("stream", true);
            JsonArray arr = new JsonArray();
            arr.add(snd);
            JsonObject ev = new JsonObject();
            ev.add("sounds", arr);
            root.add("custom/slot_" + s.slot(), ev);
        }
        String json = GSON.toJson(root);

        try {
            String old = Files.exists(SOUNDS_JSON) ? Files.readString(SOUNDS_JSON) : "";
            if (json.equals(old)) return; // nothing changed, no reload needed
            Files.writeString(SOUNDS_JSON, json);
        } catch (IOException ex) {
            LOG.error("[discmod] Could not write sounds.json", ex);
            return;
        }

        status = LOADING;
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager()
                .reload(CompletableFuture::completedFuture, mc.getResourceManager(),
                        InactiveProfiler.INSTANCE, InactiveProfiler.INSTANCE, Util.backgroundExecutor(), mc)
                .whenComplete((v, err) -> mc.execute(() -> {
                    if (err != null) {
                        LOG.error("[discmod] Sound reload failed", err);
                        status = Component.literal("Sound reload failed: " + err.getMessage());
                    } else if (status == LOADING) {
                        status = Component.literal("Songs ready");
                    }
                }));
    }

    private static void refreshScreen() {
        if (Minecraft.getInstance().screen instanceof SongScreen s) s.refresh();
    }

    private static Path ogg(String id) {
        return AUDIO.resolve(id + ".ogg");
    }

    private ClientSongs() {}
}
