package com.yosifmoroz.discmod;

import net.mcreator.custommusicdisks.CustomMusicDisksMod;
import net.mcreator.custommusicdisks.init.CustomMusicDisksModItems;
import net.minecraft.world.item.Item;

public final class Config {
    public static final String MODID = CustomMusicDisksMod.MODID;

    /**
     * Texture the song discs use. Default is the vanilla "13" disc.
     * To use your own: look in src/main/resources/assets/custom_music_disks/textures/item/
     * and put the PNG's name here without ".png", e.g. "custom_music_disks:item/rickroll".
     */
    public static final String DISC_TEXTURE = "minecraft:item/music_disc_13";

    /** What taking a disc costs when /gamerule discmodCraftDiscs is true. */
    public static Item blankItem() {
        return CustomMusicDisksModItems.BLANKDISC.get();
    }

    private Config() {}
}
