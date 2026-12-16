package net.tigereye.mods.battlecards.CardSleeves;

import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.CardEffects.context.CardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public interface CardSleeve {

    /***********************
     * modifyDamage changes how much a card's charged effect costs to use.
     * @param pContext
     * the persistent context of the card, which lasts the life of the card.
     * @param target
     * The entity to receive the status effect after all modifiers are applied.
     * @param context
     * the non-persistent context of the card effect, which only lasts for the current card effect and is copied to its children.
     * @param amount
     * The amount of damage to be applied before sleeve modification
     * @param sleeve
     * The sleeve of the used card. Should be a CardSleeve, but beware of shenanigans. Passed as a ItemStack to preserve NBT
     * @return
     * Returns the damage after the sleeve's modification.
     */
    default float modifyDamage(PersistentCardEffectContext pContext, Entity target, CardEffectContext context, float amount, ItemStack sleeve){
        return amount;
    }

    /***********************
     * modifyStatusEffect changes how much a card's charged effect costs to use.
     * @param pContext
     * the persistent context of the card, which lasts the life of the card.
     * @param target
     * The entity to receive the status effect after all modifiers are applied.
     * @param context
     * the non-persistent context of the card effect, which only lasts for the current card effect and is copied to its children.
     * @param instance
     * The status effect instance to be applied before sleeve modification
     * @param sleeve
     * The sleeve of the used card. Should be a CardSleeve, but beware of shenanigans. Passed as a ItemStack to preserve NBT
     * @return
     * Returns the status effect instance after the sleeve's modification.
     */
    default StatusEffectInstance modifyStatusEffect(PersistentCardEffectContext pContext, Entity target, CardEffectContext context, StatusEffectInstance instance, ItemStack sleeve){
        return instance;
    }

    /***********************
     * modifyDamage changes how much a card's charged effect costs to use.
     * @param pContext
     * the persistent context of the card, which lasts the life of the card.
     * @param target
     * The entity to receive the status effect after all modifiers are applied.
     * @param context
     * the non-persistent context of the card effect, which only lasts for the current card effect and is copied to its children.
     * @param amount
     * The amount of mana to be gained before sleeve modification
     * @param sleeve
     * The sleeve of the used card. Should be a CardSleeve, but beware of shenanigans. Passed as a ItemStack to preserve NBT
     * @return
     * Returns the mana gain after the sleeve's modification.
     */
    default int modifyManaGain(PersistentCardEffectContext pContext, Entity target, CardEffectContext context, int amount, ItemStack sleeve){
        return amount;
    }

    /***********************
     * modifyManaCost changes how much a card's charged effect costs to use.
     * @param user
     * user is the entity using the card.
     * @param item
     * The itemStack used. Should be a stack of the card being used (a BattleCardItem), but shenanigans are possible.
     * @param cost
     * The card's mana cost.
     * @param forDisplay
     * If true, the method is being invoked 'cosmetically' to inform a tooltip or similar.
     * Implementing sleeves should not make any changes to the world.
     * Note that both the unmodified and modified costs of cards will be shown in the tooltip.
     * If false, the sleeve is being invoked 'for real' and should apply changes.
     * For example, Batet Sleeves could allow the user to substitute missing mana for blood debt.
     * When forDisplay is true, the mana cost is lowered to the user's current available mana. No blood debt is incurred.
     * When forDisplay is false, the mana cost is lowered to the user's current available mana and the rest taken in blood.
     * @return
     * Returns the mana cost after the sleeve's modification.
     */
    default int modifyManaCost(Entity user, ItemStack item, int cost, boolean forDisplay){return cost;}

    //TODO: make event and hook for afterDamage
    default void afterDamage(PersistentCardEffectContext pContext, Entity target, CardEffectContext context, float amountApplied, float amountTaken, ItemStack sleeve){}

    default void onQuickAction(PersistentCardEffectContext pContext, ItemStack sleeve){}

    default void onChargeAction(PersistentCardEffectContext pContext, ItemStack sleeve){}

    void preparePersistentContext(PersistentCardEffectContext pContext, Entity user, ItemStack sleeve, boolean quickElseCharge);

    default void onBeginCardAction(PersistentCardEffectContext pContext, Entity user, ItemStack sleeve, boolean quickElseCharge){
        preparePersistentContext(pContext, user, sleeve, quickElseCharge);
        if(quickElseCharge){
            onQuickAction(pContext,sleeve);
        }
        else{
            onChargeAction(pContext,sleeve);
        }
    }

    default void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType){}
}
