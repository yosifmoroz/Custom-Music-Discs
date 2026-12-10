package com.yosifmoroz.discmod;

import net.minecraft.world.level.GameRules;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * Game rules for the mod. Change them in-game, per world:
 *   /gamerule discmodCraftDiscs true   -> taking a disc costs 1 Blank Disc (survival mode)
 *   /gamerule discmodCraftDiscs false  -> discs are free (default)
 */
@Mod.EventBusSubscriber(modid = Config.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Rules {
    public static GameRules.Key<GameRules.BooleanValue> CRAFT_DISCS;

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent e) {
        e.enqueueWork(() -> CRAFT_DISCS = GameRules.register(
                "discmodCraftDiscs", GameRules.Category.MISC, GameRules.BooleanValue.create(false)));
    }

    private Rules() {}
}
