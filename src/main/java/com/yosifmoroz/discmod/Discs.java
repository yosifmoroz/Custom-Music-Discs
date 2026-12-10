package com.yosifmoroz.discmod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;

/** Registers the 30 slot sounds and the 30 song disc items. */
@Mod.EventBusSubscriber(modid = Config.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Discs {
    public static final int COUNT = 30;
    public static final SoundEvent[] SOUNDS = new SoundEvent[COUNT];
    public static final Item[] ITEMS = new Item[COUNT];

    static {
        for (int i = 0; i < COUNT; i++) {
            SOUNDS[i] = SoundEvent.createVariableRangeEvent(
                    new ResourceLocation(Config.MODID, "custom/slot_" + (i + 1)));
        }
    }

    @SubscribeEvent
    public static void register(RegisterEvent e) {
        e.register(Registries.SOUND_EVENT, helper -> {
            for (SoundEvent s : SOUNDS) helper.register(s.getLocation(), s);
        });
        e.register(Registries.ITEM, helper -> {
            for (int i = 0; i < COUNT; i++) {
                final int n = i;
                ITEMS[i] = new SongDiscItem(i + 1, () -> SOUNDS[n]);
                helper.register(new ResourceLocation(Config.MODID, "song_disc_" + (i + 1)), ITEMS[i]);
            }
        });
    }

    public static Item disc(int slot) {
        return ITEMS[slot - 1];
    }

    private Discs() {}
}
