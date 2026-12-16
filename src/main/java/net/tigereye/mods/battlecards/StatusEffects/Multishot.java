package net.tigereye.mods.battlecards.StatusEffects;

import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;

import java.util.Collection;
import java.util.List;

public class Multishot extends BCStatusEffect{

    private static final float EXTRA_SHOTS_PER_LEVEL = 1;

    public Multishot(){
        super(StatusEffectCategory.BENEFICIAL, 0xBBBBBB);
    }

    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return false;
    }

    @Override
    public boolean applyUpdateEffect(LivingEntity entity, int amplifier) {
        return true;
    }

    public void preparePersistentContext(PersistentCardEffectContext pContext, Entity entity, StatusEffectInstance instance, boolean quickElseCharge, List<RegistryEntry<StatusEffect>> effectsToRemove) {
        Collection<String> keywords = quickElseCharge ? pContext.card.getQuickKeywords() : pContext.card.getChargeKeywords();
        if(keywords.contains("Projectile")){
            pContext.throwCardCallbacks.add((pContext2, target2, context, params) -> {
                params.copies *= (int) (EXTRA_SHOTS_PER_LEVEL*(instance.getAmplifier()+2));
                if(params.copyDelay == 0){
                    params.copyDelay = 5;
                }
            });
            effectsToRemove.add(instance.getEffectType());
        }
    }
}
