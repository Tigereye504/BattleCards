package net.tigereye.mods.battlecards.Items.interfaces;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.CardSleeves.CardSleeve;
import net.tigereye.mods.battlecards.CardSleeves.Json.SleeveManager;
import net.tigereye.mods.battlecards.StatusEffects.BCStatusEffect;
import net.tigereye.mods.battlecards.registration.BCComponents;
import net.tigereye.mods.battlecards.registration.BCStatusEffects;

public interface BattleCardItem {

    int MAX_MANA = 10;

    boolean performQuickEffect(ItemStack stack, LivingEntity user, World world);
    boolean performChargeEffect(ItemStack stack, LivingEntity user, World world);

    /** Returns a copy of the sleeve on this card, or ItemStack.EMPTY. */
    static ItemStack getSleeve(ItemStack item){
        ItemStack sleeveStack = item.get(BCComponents.CARD_SLEEVE);
        if(sleeveStack != null && sleeveStack.getItem() instanceof CardSleeve){
            return sleeveStack.copy();
        }
        return ItemStack.EMPTY;
    }

    default void clearSleeve(ItemStack item){
        item.remove(BCComponents.CARD_SLEEVE);
    }

    default void setSleeve(ItemStack item, ItemStack sleeve){
        if(sleeve.isEmpty()){
            clearSleeve(item);
        }
        else {
            item.set(BCComponents.CARD_SLEEVE, sleeve.copyWithCount(1));
        }
    }

    /** Puts the data-driven sleeve with the given id (e.g. battlecards:basic_sleeves/iron) on this card. */
    default void setSleeve(ItemStack item, String sleeveId){
        Identifier id = Identifier.tryParse(sleeveId);
        if(id == null){
            clearSleeve(item);
            return;
        }
        setSleeve(item, SleeveManager.generateSleeveItemstack(id));
    }

    default void gainMana(Entity user, ItemStack item, int amount){
        if(user instanceof LivingEntity livingEntity){
            int curMana = getCurrentMana(user,item);
            livingEntity.removeStatusEffect(BCStatusEffects.MANA);
            livingEntity.addStatusEffect(BCStatusEffect.buildGradualFalloffStatusEffectInstance(BCStatusEffects.MANA, 600, 200, Math.min(MAX_MANA-1,curMana + amount - 1), false, false, false));
            //livingEntity.addStatusEffect(new StatusEffectInstance(BCStatusEffects.MANA,600,curMana+amount-1,false,false,false));
        }
    }

    default int getCurrentMana(Entity user, ItemStack item){
        if(user instanceof LivingEntity livingEntity) {
            return livingEntity.hasStatusEffect(BCStatusEffects.MANA) ?
                    livingEntity.getStatusEffect(BCStatusEffects.MANA).getAmplifier() + 1 : 0;
        }
        return 0;
    }

    int getChargeEffectCost(Entity user, ItemStack item, boolean forDisplay);

    default boolean payManaCost(Entity user, ItemStack item, int cost){
        if(user instanceof LivingEntity livingEntity){
            int curMana = getCurrentMana(user,item);
            if(curMana == cost){
                livingEntity.removeStatusEffect(BCStatusEffects.MANA);
                return true;
            }
            else if (curMana > cost){
                livingEntity.removeStatusEffect(BCStatusEffects.MANA);
                livingEntity.addStatusEffect(BCStatusEffect.buildGradualFalloffStatusEffectInstance(BCStatusEffects.MANA, 600, 200, curMana - cost - 1, false, false, false));
                //livingEntity.addStatusEffect(new StatusEffectInstance(BCStatusEffects.MANA,600,curMana-cost-1,false,false,false));
                return true;
            }
            return false;
        }
        return true;
    }
}
