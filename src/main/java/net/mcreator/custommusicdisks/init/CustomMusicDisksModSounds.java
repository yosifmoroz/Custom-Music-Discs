/*
 *    MCreator note: This file will be REGENERATED on each build.
 */
package net.mcreator.custommusicdisks.init;

import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.DeferredRegister;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;

import net.mcreator.custommusicdisks.CustomMusicDisksMod;

public class CustomMusicDisksModSounds {
	public static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, CustomMusicDisksMod.MODID);
	public static final RegistryObject<SoundEvent> RICKROLL = REGISTRY.register("rickroll", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("custom_music_disks", "rickroll")));
	public static final RegistryObject<SoundEvent> RICKROLL1 = REGISTRY.register("rickroll1", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("custom_music_disks", "rickroll1")));
	public static final RegistryObject<SoundEvent> RICKROLLL = REGISTRY.register("rickrolll", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("custom_music_disks", "rickrolll")));
	public static final RegistryObject<SoundEvent> MYHEARTISCOLD = REGISTRY.register("myheartiscold", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("custom_music_disks", "myheartiscold")));
	public static final RegistryObject<SoundEvent> NAYNIGGANAYNAY = REGISTRY.register("naynigganaynay", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("custom_music_disks", "naynigganaynay")));
}