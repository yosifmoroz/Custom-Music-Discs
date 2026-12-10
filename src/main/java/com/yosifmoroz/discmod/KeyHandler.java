package com.yosifmoroz.discmod;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = Config.MODID, value = Dist.CLIENT)
public class KeyHandler {
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        while (Keys.OPEN.consumeClick()) {
            Minecraft.getInstance().setScreen(new SongScreen());
        }
    }
}