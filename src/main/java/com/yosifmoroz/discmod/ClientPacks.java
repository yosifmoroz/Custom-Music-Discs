package com.yosifmoroz.discmod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;

import java.io.IOException;
import java.util.Optional;

@EventBusSubscriber(modid = Config.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientPacks {
    @SubscribeEvent
    public static void addPack(AddPackFindersEvent e) {
        if (e.getPackType() != PackType.CLIENT_RESOURCES) return;
        try {
            ClientSongs.ensurePack();
        } catch (IOException ex) {
            return;
        }
        PackLocationInfo info = new PackLocationInfo("discmod_songs",
                Component.literal("Custom Songs"), PackSource.BUILT_IN, Optional.empty());
        Pack pack = Pack.readMetaAndCreate(info,
                new PathPackResources.PathResourcesSupplier(ClientSongs.PACK),
                PackType.CLIENT_RESOURCES,
                new PackSelectionConfig(true, Pack.Position.TOP, false));
        if (pack != null) e.addRepositorySource(consumer -> consumer.accept(pack));
    }
}