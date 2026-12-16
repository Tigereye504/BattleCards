package net.tigereye.mods.battlecards.StatusEffects;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.tigereye.mods.battlecards.registration.BCStatusEffects;

import java.util.List;

public class Evading extends BCStatusEffect{

    public Evading(){
        super(StatusEffectCategory.BENEFICIAL, 0xAAAAAA);
    }

    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return false;
    }

    @Override
    public boolean applyUpdateEffect(LivingEntity entity, int amplifier) {
        return true;
    }

    @Override
    public void onAppliedToEntity(LivingEntity entity, StatusEffectInstance instance) {
        entity.setInvulnerable(true);
    }

    @Override
    public void onRemovedFromEntity(LivingEntity entity, StatusEffectInstance instance) {
        entity.setInvulnerable(false);
    }
}
