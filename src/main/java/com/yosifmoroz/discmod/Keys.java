package com.yosifmoroz.discmod;

import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = Config.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class Keys {
    public static final KeyMapping OPEN = new KeyMapping("Open Song Downloader",
            GLFW.GLFW_KEY_J, "Disc Mod");

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent e) {
        e.register(OPEN);
    }
}