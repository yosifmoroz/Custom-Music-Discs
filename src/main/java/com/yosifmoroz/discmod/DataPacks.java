package com.yosifmoroz.discmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 1.20.1 jukeboxes only accept items in the minecraft:music_discs tag.
 * This built-in data pack adds all 30 song discs to that tag (works on dedicated servers too).
 */
@Mod.EventBusSubscriber(modid = Config.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DataPacks {
    private static final Path PACK = FMLPaths.GAMEDIR.get().resolve("discmod_cache").resolve("datapack");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Logger LOG = LogUtils.getLogger();

    @SubscribeEvent
    public static void addPack(AddPackFindersEvent e) {
        if (e.getPackType() != PackType.SERVER_DATA) return;
        try {
            write();
        } catch (IOException ex) {
            LOG.error("[discmod] Could not write the disc data pack", ex);
            return;
        }
        Pack pack = Pack.readMetaAndCreate("discmod_data", Component.literal("Custom Music Disks"), true,
                name -> new PathPackResources(name, PACK, true),
                PackType.SERVER_DATA, Pack.Position.TOP, PackSource.BUILT_IN);
        if (pack != null) e.addRepositorySource(consumer -> consumer.accept(pack));
    }

    private static void write() throws IOException {
        Files.createDirectories(PACK);
        Files.writeString(PACK.resolve("pack.mcmeta"),
                "{\"pack\":{\"pack_format\":15,\"description\":\"Custom Music Disks\"}}");

        JsonArray values = new JsonArray();
        for (int i = 1; i <= Discs.COUNT; i++) values.add(Config.MODID + ":song_disc_" + i);
        JsonObject tag = new JsonObject();
        tag.addProperty("replace", false);
        tag.add("values", values);

        Path tagDir = PACK.resolve("data").resolve("minecraft").resolve("tags").resolve("items");
        Files.createDirectories(tagDir);
        Files.writeString(tagDir.resolve("music_discs.json"), GSON.toJson(tag));
    }

    private DataPacks() {}
}