package net.tigereye.mods.battlecards.registration;

import net.minecraft.loot.entry.LootPoolEntryType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.Loot.InjectedDropsLootEntry;

public class BCLoot {
    public static final LootPoolEntryType INJECTED_DROPS = Registry.register(Registries.LOOT_POOL_ENTRY_TYPE,
            Identifier.of(Battlecards.MODID, "injected_drops"), new LootPoolEntryType(InjectedDropsLootEntry.CODEC));

    /** Loads this class, registering the loot types above. */
    public static void register() {}
}
