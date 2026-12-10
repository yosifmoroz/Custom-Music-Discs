/*
 *    MCreator note: This file will be REGENERATED on each build.
 */
package net.mcreator.custommusicdisks.init;

import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;

import net.mcreator.custommusicdisks.CustomMusicDisksMod;

public class CustomMusicDisksModSounds {
	public static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(Registries.SOUND_EVENT, CustomMusicDisksMod.MODID);
	public static final DeferredHolder<SoundEvent, SoundEvent> RICKROLL = REGISTRY.register("rickroll", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("custom_music_disks", "rickroll")));
	public static final DeferredHolder<SoundEvent, SoundEvent> RICKROLL1 = REGISTRY.register("rickroll1", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("custom_music_disks", "rickroll1")));
	public static final DeferredHolder<SoundEvent, SoundEvent> RICKROLLL = REGISTRY.register("rickrolll", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("custom_music_disks", "rickrolll")));
	public static final DeferredHolder<SoundEvent, SoundEvent> MYHEARTISCOLD = REGISTRY.register("myheartiscold", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("custom_music_disks", "myheartiscold")));
	public static final DeferredHolder<SoundEvent, SoundEvent> NAYNIGGANAYNAY = REGISTRY.register("naynigganaynay", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("custom_music_disks", "naynigganaynay")));
}