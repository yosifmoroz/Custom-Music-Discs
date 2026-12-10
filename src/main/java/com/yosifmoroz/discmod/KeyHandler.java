package com.yosifmoroz.discmod;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Config.MODID, value = Dist.CLIENT)
public class KeyHandler {
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        while (Keys.OPEN.consumeClick()) {
            Minecraft.getInstance().setScreen(new SongScreen());
        }
    }
}
