package net.tigereye.mods.battlecards.registration;

import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.StatusEffects.*;

/**
 * Status effects are registered when this class loads (triggered by {@link #register()}),
 * so every field is a registry entry, as 1.20.5+ status effect APIs require.
 */
public class BCStatusEffects {

    public static final RegistryEntry<StatusEffect> CARDFETTI_SACRIFICE = register("cardfetti_sacrifice",
            new BCStatusEffect(StatusEffectCategory.BENEFICIAL, 0x802000));
    public static final RegistryEntry<StatusEffect> MANA = register("mana",
            new BCStatusEffect(StatusEffectCategory.BENEFICIAL, 0x008080));

    // attribute modifier amounts are multiplied by (amplifier + 1)
    public static final RegistryEntry<StatusEffect> ARMORED = register("armored",
            new BCStatusEffect(StatusEffectCategory.BENEFICIAL, 3402751)
                    .addAttributeModifier(EntityAttributes.GENERIC_ARMOR, modifierId("effect.armored"),
                            2F, EntityAttributeModifier.Operation.ADD_VALUE));
    public static final RegistryEntry<StatusEffect> REINFORCED = register("reinforced",
            new BCStatusEffect(StatusEffectCategory.BENEFICIAL, 3402751)
                    .addAttributeModifier(EntityAttributes.GENERIC_ARMOR_TOUGHNESS, modifierId("effect.reinforced"),
                            1F, EntityAttributeModifier.Operation.ADD_VALUE));
    public static final RegistryEntry<StatusEffect> SUNDERED = register("sundered",
            new BCStatusEffect(StatusEffectCategory.HARMFUL, 3402751)
                    .addAttributeModifier(EntityAttributes.GENERIC_ARMOR, modifierId("effect.sundered"),
                            -2F, EntityAttributeModifier.Operation.ADD_VALUE));
    public static final RegistryEntry<StatusEffect> STABILITY = register("stability",
            new BCStatusEffect(StatusEffectCategory.BENEFICIAL, 0xEAE6CA)
                    .addAttributeModifier(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, modifierId("effect.stability"),
                            2, EntityAttributeModifier.Operation.ADD_VALUE));
    public static final RegistryEntry<StatusEffect> HIGHSTEP = register("highstep",
            new HighStep()
                    .addAttributeModifier(EntityAttributes.GENERIC_STEP_HEIGHT, modifierId("effect.highstep"),
                            0.5F, EntityAttributeModifier.Operation.ADD_VALUE));

    public static final RegistryEntry<StatusEffect> EVADING = register("evading", new Evading());
    public static final RegistryEntry<StatusEffect> MULTISHOT = register("multishot", new Multishot());
    public static final RegistryEntry<StatusEffect> ON_FIRE = register("on_fire", new OnFire());
    public static final RegistryEntry<StatusEffect> OVERDRAW = register("overdraw", new Overdraw());
    public static final RegistryEntry<StatusEffect> UNDEATH = register("undeath",
            new BCStatusEffect(StatusEffectCategory.BENEFICIAL, 0xAAAAAA));
    public static final RegistryEntry<StatusEffect> UNDYING = register("undying", new Undying());
    public static final RegistryEntry<StatusEffect> WEBWALKING = register("webwalking",
            new BCStatusEffect(StatusEffectCategory.BENEFICIAL, 0xDDDDDD));

    private static RegistryEntry<StatusEffect> register(String path, StatusEffect effect) {
        return Registry.registerReference(Registries.STATUS_EFFECT, Identifier.of(Battlecards.MODID, path), effect);
    }

    private static Identifier modifierId(String path) {
        return Identifier.of(Battlecards.MODID, path);
    }

    /** Loads this class, registering every effect above. */
    public static void register(){}
}
