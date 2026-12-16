package net.tigereye.mods.battlecards.Events.EventListeners;

import net.fabricmc.fabric.api.loot.v3.LootTableSource;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.tigereye.mods.battlecards.Loot.InjectedDropsLootEntry;

public class LootTableEventsListener {

    /**
     * Adds one pool holding an {@link InjectedDropsLootEntry} to every loot table. Which booster packs and prebuilt
     * decks a table drops is decided when loot is rolled, because the data packs defining them load after loot tables.
     */
    public static void injectDrops(RegistryKey<LootTable> key, LootTable.Builder tableBuilder, LootTableSource source, RegistryWrapper.WrapperLookup registries){
        tableBuilder.pool(LootPool.builder()
                .rolls(ConstantLootNumberProvider.create(1))
                .with(InjectedDropsLootEntry.builder(key.getValue())));
    }
}
