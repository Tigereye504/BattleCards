package net.tigereye.mods.battlecards.StatusEffects;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.registry.tag.TagKey;
import net.tigereye.mods.battlecards.registration.BCStatusEffects;

import java.util.Set;

/**
 * Undeath makes an entity count as undead:
 * <ul>
 *     <li>healing and harming are inverted (LivingEntityMixin#hasInvertedHealingAndHarm),</li>
 *     <li>it is immune to poison and regeneration,</li>
 *     <li>it counts as #undead, #sensitive_to_smite and #wither_friends where vanilla checks those tags against an
 *     entity (Smite, Wither targeting, armadillos),</li>
 *     <li>hostile undead mobs ignore it unless it attacks them.</li>
 * </ul>
 */
public class Undeath extends BCStatusEffect {
    public static final Set<TagKey<EntityType<?>>> GRANTED_TAGS = Set.of(
            EntityTypeTags.UNDEAD, EntityTypeTags.SENSITIVE_TO_SMITE, EntityTypeTags.WITHER_FRIENDS);

    public Undeath() {
        super(StatusEffectCategory.BENEFICIAL, 0xAAAAAA);
    }

    /** Clears poison and regeneration the entity already had, since it is now immune to them. */
    @Override
    public void onAppliedToEntity(LivingEntity entity, StatusEffectInstance instance) {
        entity.removeStatusEffect(StatusEffects.POISON);
        entity.removeStatusEffect(StatusEffects.REGENERATION);
        super.onAppliedToEntity(entity, instance);
    }

    public static boolean hasUndeath(Entity entity) {
        return entity instanceof LivingEntity living && living.hasStatusEffect(BCStatusEffects.UNDEATH);
    }

    /** True if the entity has Undeath and the tag is one Undeath makes it count as. */
    public static boolean grantsTag(Entity entity, TagKey<EntityType<?>> tag) {
        return GRANTED_TAGS.contains(tag) && hasUndeath(entity);
    }

    /** True for effects that entities with Undeath can't have. */
    public static boolean isImmuneTo(RegistryEntry<StatusEffect> effect) {
        return effect.equals(StatusEffects.POISON) || effect.equals(StatusEffects.REGENERATION);
    }

    /**
     * True if the mob is a hostile undead mob that should leave the target alone: the target has Undeath and isn't
     * the entity that provoked the mob.
     */
    public static boolean isIgnoredBy(LivingEntity mob, LivingEntity target, boolean provokedByTarget) {
        return mob instanceof MobEntity && mob instanceof Monster
                && mob.getType().isIn(EntityTypeTags.UNDEAD)
                && !provokedByTarget
                && hasUndeath(target);
    }
}
