package com.yosifmoroz.discmod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;

@Mod.EventBusSubscriber(modid = Config.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientPacks {
    @SubscribeEvent
    public static void addPack(AddPackFindersEvent e) {
        if (e.getPackType() != PackType.CLIENT_RESOURCES) return;
        try {
            ClientSongs.ensurePack();
        } catch (IOException ex) {
            return;
        }
        Pack pack = Pack.readMetaAndCreate("discmod_songs", Component.literal("Custom Songs"), true,
                name -> new PathPackResources(name, ClientSongs.PACK, true),
                PackType.CLIENT_RESOURCES, Pack.Position.TOP, PackSource.BUILT_IN);
        if (pack != null) e.addRepositorySource(consumer -> consumer.accept(pack));
    }
}
