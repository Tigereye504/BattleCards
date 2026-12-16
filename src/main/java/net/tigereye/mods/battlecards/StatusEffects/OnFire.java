package net.tigereye.mods.battlecards.StatusEffects;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.tigereye.mods.battlecards.registration.BCStatusEffects;

public class OnFire extends BCStatusEffect{

    public OnFire(){
        super(StatusEffectCategory.HARMFUL, 0xAAAAAA);
    }

    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyUpdateEffect(LivingEntity entity, int amplifier) {
        if(!entity.isOnFire()) {
            igniteEntity(entity, amplifier);
        }
        //level 1 only ignites once; returning false removes the effect
        return amplifier != 0;
    }

    private void igniteEntity(LivingEntity entity, int amplifier) {
        StatusEffectInstance instance = entity.getStatusEffect(BCStatusEffects.ON_FIRE);
        if (instance != null && entity.getFireTicks() <= instance.getDuration()) {
            entity.setFireTicks(instance.getDuration());
        }
    }
}

