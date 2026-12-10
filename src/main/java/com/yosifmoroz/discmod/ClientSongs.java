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
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;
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

    private static List<Payloads.SongInfo> songs = List.of();
    private static final Set<String> waiting = new HashSet<>();
    private static final Map<String, byte[][]> partial = new HashMap<>();
    private static Component status = Component.empty();

    public static List<Payloads.SongInfo> songs() { return songs; }
    public static Component status() { return status; }

    /** Called once at startup. The folders must exist then, or Minecraft won't look in them later. */
    public static void ensurePack() throws IOException {
        Files.createDirectories(AUDIO);
        Files.writeString(PACK.resolve("pack.mcmeta"),
                "{\"pack\":{\"pack_format\":34,\"description\":\"Custom songs\"}}");
        if (!Files.exists(SOUNDS_JSON)) Files.writeString(SOUNDS_JSON, "{}");
    }

    // ---------- packet handlers (main thread) ----------

    public static void onList(Payloads.SongList p) {
        songs = List.copyOf(p.songs());
        waiting.clear();
        partial.clear();
        for (Payloads.SongInfo s : songs) {
            if (!Payloads.ID.matcher(s.id()).matches()) continue;
            if (!Files.exists(ogg(s.id()))) {
                waiting.add(s.id());
                PacketDistributor.sendToServer(new Payloads.RequestSong(s.id()));
            }
        }
        if (waiting.isEmpty()) applySounds();
        else status = Component.literal("Getting " + waiting.size() + " song(s) from the server...");
        refreshScreen();
    }

    public static void onChunk(Payloads.SongChunk c) {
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

    public static void onStatus(Payloads.Status p) {
        status = Component.literal(p.message());
    }

    // ---------- helpers ----------

    /** Rewrites sounds.json for the current server's slots and reloads sounds (not the whole resource pack list). */
    private static void applySounds() {
        JsonObject root = new JsonObject();
        for (Payloads.SongInfo s : songs) {
            if (!Payloads.ID.matcher(s.id()).matches()) continue;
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