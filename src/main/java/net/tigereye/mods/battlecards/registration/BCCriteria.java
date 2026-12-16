package net.tigereye.mods.battlecards.registration;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.tigereye.mods.battlecards.Advancements.UseSleeveCriterion;
import net.tigereye.mods.battlecards.Battlecards;

public class BCCriteria {
    public static final UseSleeveCriterion USE_SLEEVE = Registry.register(Registries.CRITERION,
            Identifier.of(Battlecards.MODID, "use_sleeve"), new UseSleeveCriterion());

    /** Loads this class, registering the criteria above. */
    public static void register() {}
}
