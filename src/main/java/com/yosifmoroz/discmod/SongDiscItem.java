package com.yosifmoroz.discmod;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * In 1.20.1 every music disc item has one fixed sound, so there are 30 of these
 * (song_disc_1 .. song_disc_30), one per slot.
 */
public class SongDiscItem extends RecordItem {
    /** Set by the client so "Now playing:" shows the real song title. */
    public static volatile IntFunction<String> TITLES = slot -> "Custom Disc " + slot;

    /** 12000 ticks = 10 minutes, the longest a song can be. */
    private static final int LENGTH_TICKS = 12000;

    private final int slot;

    public SongDiscItem(int slot, Supplier<SoundEvent> sound) {
        super(15, sound, new Item.Properties().stacksTo(1).rarity(Rarity.RARE), LENGTH_TICKS);
        this.slot = slot;
    }

    @Override
    public MutableComponent getDisplayName() {
        return Component.literal(TITLES.apply(slot));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        // The disc's own name already shows the song title.
    }
}
