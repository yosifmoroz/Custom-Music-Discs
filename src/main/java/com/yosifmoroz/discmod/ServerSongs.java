package com.yosifmoroz.discmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.logging.LogUtils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.slf4j.Logger;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The server owns the song list. It downloads songs (yt-dlp must be installed on the
 * machine running the server), stores them in the world folder, and sends them to players.
 * Works the same on singleplayer, Open to LAN, and dedicated servers.
 */
@EventBusSubscriber(modid = Config.MODID)
public final class ServerSongs {
    /** true = every player can add songs and take discs. false = only ops and the LAN host. */
    public static final boolean ANYONE_CAN_USE = true;
    public static final int MAX_SLOTS = 30;
    public static final int MAX_SECONDS = 600;
    public static final long MAX_BYTES = 16L * 1024 * 1024;

    private static final Set<String> YOUTUBE_HOSTS = Set.of(
            "youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com", "youtu.be");
    private static final Logger LOG = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "discmod-download");
        t.setDaemon(true);
        return t;
    });

    /** addedBy = UUID of the player who added it (null for songs added before this version). */
    record Song(String id, String title, int slot, String addedBy) {}

    // Only touched on the server thread.
    private static final List<Song> songs = new ArrayList<>();
    private static Path dir;
    private static boolean busy;

    // ---------- lifecycle ----------

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent e) {
        dir = e.getServer().getWorldPath(LevelResource.ROOT).resolve("discmod_songs");
        songs.clear();
        busy = false;
        Path index = dir.resolve("songs.json");
        if (!Files.exists(index)) return;
        try {
            Song[] arr = GSON.fromJson(Files.readString(index), Song[].class);
            if (arr != null) for (Song s : arr) {
                if (s != null && s.id() != null && Payloads.ID.matcher(s.id()).matches() && Files.exists(ogg(s.id())))
                    songs.add(s);
            }
        } catch (Exception ex) {
            LOG.error("[discmod] Could not read {}", index, ex);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) PacketDistributor.sendToPlayer(sp, listPayload());
    }

    // ---------- packet handlers ----------

    public static void onAddSong(Payloads.AddSong p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer sp = (ServerPlayer) ctx.player();
            MinecraftServer server = sp.server;
            String url = p.url().trim();

            if (!canUse(sp)) { status(sp, "You don't have permission to add songs."); return; }
            if (!isYoutubeLink(url)) { status(sp, "Only YouTube links (https://...) are allowed."); return; }
            if (songs.size() >= MAX_SLOTS) { status(sp, "All " + MAX_SLOTS + " song slots are full. Delete one first."); return; }
            if (busy) { status(sp, "Another song is downloading, try again in a moment."); return; }

            busy = true;
            status(sp, "Server is downloading...");
            UUID who = sp.getUUID();
            Path audioDir = dir;

            WORKER.submit(() -> {
                try {
                    Downloader.Result r = Downloader.download(url, audioDir, MAX_SECONDS, MAX_BYTES);
                    server.execute(() -> finishAdd(server, who, r));
                } catch (Exception ex) {
                    LOG.warn("[discmod] Download failed for {}", url, ex);
                    server.execute(() -> {
                        busy = false;
                        ServerPlayer pl = server.getPlayerList().getPlayer(who);
                        if (pl != null) status(pl, "Failed: " + ex.getMessage());
                    });
                }
            });
        });
    }

    public static void onGiveDisc(Payloads.GiveDisc p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer sp = (ServerPlayer) ctx.player();
            if (!canUse(sp)) { status(sp, "You don't have permission to take discs."); return; }
            find(p.slot()).ifPresent(s -> {
                if (takeDisc(sp, s)) status(sp, "Got disc: " + s.title());
            });
        });
    }

    public static void onDeleteSong(Payloads.DeleteSong p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer sp = (ServerPlayer) ctx.player();
            Optional<Song> found = find(p.slot());
            if (found.isEmpty()) return;
            Song s = found.get();

            if (!canDelete(sp, s)) {
                status(sp, "Only the player who added this song (or an op) can delete it.");
                return;
            }
            songs.remove(s);
            save();
            try {
                Files.deleteIfExists(ogg(s.id()));
            } catch (IOException ex) {
                LOG.warn("[discmod] Could not delete {}", ogg(s.id()), ex);
            }

            PacketDistributor.sendToAllPlayers(listPayload());
            sp.server.getPlayerList().broadcastSystemMessage(
                    Component.literal(sp.getGameProfile().getName() + " deleted a song: " + s.title()), false);
            status(sp, "Deleted: " + s.title());
        });
    }

    public static void onRequestSong(Payloads.RequestSong p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer sp = (ServerPlayer) ctx.player();
            boolean known = songs.stream().anyMatch(s -> s.id().equals(p.id()));
            if (known) sendAudio(sp, p.id());
        });
    }

    // ---------- helpers ----------

    private static void finishAdd(MinecraftServer server, UUID who, Downloader.Result r) {
        busy = false;
        ServerPlayer requester = server.getPlayerList().getPlayer(who);
        int slot = freeSlot();
        if (slot < 0) {
            if (requester != null) status(requester, "All " + MAX_SLOTS + " song slots are full. Delete one first.");
            return;
        }
        Song song = new Song(r.id(), r.title(), slot, who.toString());
        songs.add(song);
        save();

        PacketDistributor.sendToAllPlayers(listPayload()); // every client fetches the new audio
        String name = requester != null ? requester.getGameProfile().getName() : "Someone";
        server.getPlayerList().broadcastSystemMessage(
                Component.literal(name + " added a song: " + song.title()), false);

        if (requester != null && takeDisc(requester, song)) status(requester, "Added: " + song.title());
    }

    /** Gives the disc, charging 1 Blank Disc when the craft rule is on. Returns false if they couldn't pay. */
    private static boolean takeDisc(ServerPlayer sp, Song s) {
        boolean mustPay = Rules.CRAFT_DISCS != null
                && sp.serverLevel().getGameRules().getBoolean(Rules.CRAFT_DISCS)
                && !sp.isCreative();
        if (mustPay && !consumeBlank(sp)) {
            status(sp, "You need a Blank Disc to get \"" + s.title() + "\".");
            return false;
        }
        giveDisc(sp, s);
        return true;
    }

    private static boolean consumeBlank(ServerPlayer sp) {
        Inventory inv = sp.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(Config.blankItem())) {
                st.shrink(1);
                inv.setChanged();
                return true;
            }
        }
        return false;
    }

    private static void giveDisc(ServerPlayer sp, Song s) {
        CompoundTag root = new CompoundTag();
        root.putString("song", Config.MODID + ":slot_" + s.slot());

        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, sp.server.registryAccess());
        JukeboxPlayable playable = JukeboxPlayable.CODEC.parse(ops, root)
                .resultOrPartial(err -> LOG.error("[discmod] Disc codec error: {}", err))
                .orElse(null);
        if (playable == null) return;

        ItemStack disc = new ItemStack(Config.discItem());
        disc.set(DataComponents.JUKEBOX_PLAYABLE, playable);
        disc.set(DataComponents.CUSTOM_NAME, Component.literal(s.title()));
        if (!sp.getInventory().add(disc)) sp.drop(disc, false);
    }

    private static void sendAudio(ServerPlayer sp, String id) {
        byte[] all;
        try {
            all = Files.readAllBytes(ogg(id));
        } catch (IOException ex) {
            LOG.error("[discmod] Could not read song {}", id, ex);
            return;
        }
        int size = Payloads.CHUNK_SIZE;
        int total = Math.max(1, (all.length + size - 1) / size);
        for (int i = 0; i < total; i++) {
            int from = i * size, to = Math.min(all.length, from + size);
            PacketDistributor.sendToPlayer(sp,
                    new Payloads.SongChunk(id, i, total, Arrays.copyOfRange(all, from, to)));
        }
    }

    private static Optional<Song> find(int slot) {
        return songs.stream().filter(s -> s.slot() == slot).findFirst();
    }

    private static Payloads.SongList listPayload() {
        List<Payloads.SongInfo> list = new ArrayList<>();
        for (Song s : songs) list.add(new Payloads.SongInfo(s.id(), s.title(), s.slot()));
        return new Payloads.SongList(list);
    }

    private static int freeSlot() {
        for (int slot = 1; slot <= MAX_SLOTS; slot++) {
            if (find(slot).isEmpty()) return slot;
        }
        return -1;
    }

    private static void save() {
        try {
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("songs.json"), GSON.toJson(songs));
        } catch (IOException ex) {
            LOG.error("[discmod] Could not save song list", ex);
        }
    }

    private static boolean isAdmin(ServerPlayer sp) {
        return sp.hasPermissions(2) || sp.server.isSingleplayerOwner(sp.getGameProfile());
    }

    private static boolean canUse(ServerPlayer sp) {
        return ANYONE_CAN_USE || isAdmin(sp);
    }

    private static boolean canDelete(ServerPlayer sp, Song s) {
        return isAdmin(sp) || (canUse(sp) && sp.getUUID().toString().equals(s.addedBy()));
    }

    /** Only https YouTube links. Important: yt-dlp has options that run commands, so never pass it arbitrary text. */
    private static boolean isYoutubeLink(String url) {
        try {
            URI u = new URI(url);
            return "https".equalsIgnoreCase(u.getScheme()) && u.getHost() != null
                    && YOUTUBE_HOSTS.contains(u.getHost().toLowerCase());
        } catch (Exception e) {
            return false;
        }
    }

    private static void status(ServerPlayer sp, String msg) {
        PacketDistributor.sendToPlayer(sp, new Payloads.Status(msg));
    }

    static Path ogg(String id) {
        return dir.resolve(id + ".ogg");
    }

    private ServerSongs() {}
}
