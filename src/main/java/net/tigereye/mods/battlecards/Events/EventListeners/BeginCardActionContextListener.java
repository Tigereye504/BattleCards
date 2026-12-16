package net.tigereye.mods.battlecards.Events.EventListeners;

import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;
import net.tigereye.mods.battlecards.Items.interfaces.BattleCardItem;
import net.tigereye.mods.battlecards.CardSleeves.CardSleeve;
import net.tigereye.mods.battlecards.StatusEffects.BCStatusEffect;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class BeginCardActionContextListener {
    public static void applyStatusEffects(PersistentCardEffectContext pContext, Entity user, boolean quickElseCharge) {
        if(user instanceof LivingEntity lEntity){
            List<RegistryEntry<StatusEffect>> effectsToRemove = new ArrayList<>();
            for(StatusEffectInstance instance : lEntity.getStatusEffects()){
                if(instance.getEffectType().value() instanceof BCStatusEffect bcEffect){
                    bcEffect.preparePersistentContext(pContext,user,instance,quickElseCharge,effectsToRemove);
                }
            }
            for(RegistryEntry<StatusEffect> effect : effectsToRemove){
                lEntity.removeStatusEffect(effect);
            }
        }
    }

    public static void applySleeve(PersistentCardEffectContext pContext, Entity user, boolean quickElseCharge) {
        if(pContext.cardItem.getItem() instanceof BattleCardItem bci){
            ItemStack sleeveStack = BattleCardItem.getSleeve(pContext.cardItem);
            if(sleeveStack.getItem() instanceof CardSleeve sleeve){
                sleeve.onBeginCardAction(pContext,user,sleeveStack,quickElseCharge);
            }
        }
    }

    public static void applyAttackDamageAttribute(PersistentCardEffectContext pContext, Entity user, boolean quickElseCharge) {
        Collection<String> keywords = quickElseCharge ? pContext.card.getQuickKeywords() : pContext.card.getChargeKeywords();
        if(user instanceof LivingEntity lEntity && keywords.contains("Attack")){
            pContext.modifyDamageCallbacks.add((pContext2, target2, context, amount)
                    -> (float) (amount + lEntity.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE)));
        }
    }
}
