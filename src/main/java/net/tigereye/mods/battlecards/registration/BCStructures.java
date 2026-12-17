package net.tigereye.mods.battlecards.registration;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.util.Identifier;
import net.tigereye.mods.battlecards.Battlecards;

/**
 * Adds Battlecards buildings to vanilla village generation.
 */
public class BCStructures {
    public static final Identifier CARD_SHOP = Identifier.of(Battlecards.MODID, "village/card_shop");
    private static final int CARD_SHOP_WEIGHT = 2;
    private static final String[] VILLAGE_TYPES = {"plains", "desert", "savanna", "snowy", "taiga"};

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(BCStructures::addVillageBuildings);
    }

    private static void addVillageBuildings(MinecraftServer server) {
        Registry<StructurePool> pools = server.getRegistryManager().get(RegistryKeys.TEMPLATE_POOL);
        for (String type : VILLAGE_TYPES) {
            addToPool(pools, Identifier.ofVanilla("village/" + type + "/houses"), CARD_SHOP, CARD_SHOP_WEIGHT);
        }
    }

    private static void addToPool(Registry<StructurePool> pools, Identifier poolID, Identifier structureID, int weight) {
        StructurePool pool = pools.get(poolID);
        if (pool == null) {
            Battlecards.LOGGER.warn("Could not add {} to missing template pool {}", structureID, poolID);
            return;
        }
        StructurePoolElement element = StructurePoolElement.ofLegacySingle(structureID.toString())
                .apply(StructurePool.Projection.RIGID);
        // the generator picks from this list uniformly, so weight is expressed as repeat entries
        for (int i = 0; i < weight; i++) {
            pool.elements.add(element);
        }
    }
}
