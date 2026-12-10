/*
 *    MCreator note: This file will be REGENERATED on each build.
 */
package net.mcreator.custommusicdisks.init;

import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredItem;

import net.minecraft.world.item.Item;

import net.mcreator.custommusicdisks.item.RickrollItem;
import net.mcreator.custommusicdisks.item.PutinItem;
import net.mcreator.custommusicdisks.item.NiggaItem;
import net.mcreator.custommusicdisks.item.BlankdiskItem;
import net.mcreator.custommusicdisks.CustomMusicDisksMod;

public class CustomMusicDisksModItems {
	public static final DeferredRegister.Items REGISTRY = DeferredRegister.createItems(CustomMusicDisksMod.MODID);
	public static final DeferredItem<Item> RICKROLL;
	public static final DeferredItem<Item> PUTIN;
	public static final DeferredItem<Item> NIGGA;
	public static final DeferredItem<Item> BLANKDISC;
	static {
		RICKROLL = REGISTRY.register("rickroll", RickrollItem::new);
		PUTIN = REGISTRY.register("putin", PutinItem::new);
		NIGGA = REGISTRY.register("nigga", NiggaItem::new);
		BLANKDISC = REGISTRY.register("blankdisc", BlankdiskItem::new);
	}
	// Start of user code block custom items
	// End of user code block custom items
}