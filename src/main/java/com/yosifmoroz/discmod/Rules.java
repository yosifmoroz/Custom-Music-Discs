package com.yosifmoroz.discmod;

import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * Game rules for the mod. Change them in-game, per world:
 *   /gamerule discmodCraftDiscs true   -> taking a disc costs 1 Blank Disc (survival mode)
 *   /gamerule discmodCraftDiscs false  -> discs are free (default)
 */
@EventBusSubscriber(modid = Config.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class Rules {
    public static GameRules.Key<GameRules.BooleanValue> CRAFT_DISCS;

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent e) {
        e.enqueueWork(() -> CRAFT_DISCS = GameRules.register(
                "discmodCraftDiscs", GameRules.Category.MISC, GameRules.BooleanValue.create(false)));
    }

    private Rules() {}
}
