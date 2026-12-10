package com.yosifmoroz.discmod;

import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = Config.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class Keys {
    public static final KeyMapping OPEN = new KeyMapping("Open Song Downloader",
            GLFW.GLFW_KEY_J, "Disc Mod");

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent e) {
        e.register(OPEN);
    }
}
