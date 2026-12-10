package com.yosifmoroz.discmod;

import net.minecraft.world.item.Item;
import net.mcreator.custommusicdisks.CustomMusicDisksMod;
import net.mcreator.custommusicdisks.init.CustomMusicDisksModItems;

public final class Config {
    public static final String MODID = CustomMusicDisksMod.MODID;

    /** The item that becomes a song disc. */
    public static Item discItem() {
        return CustomMusicDisksModItems.RICKROLL.get();
    }

    /** What taking a disc costs when /gamerule discmodCraftDiscs is true. Make an item named BlankDisc in MCreator. */
    public static Item blankItem() {
        return CustomMusicDisksModItems.BLANKDISC.get();
    }

    private Config() {}
}
