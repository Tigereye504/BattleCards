package net.tigereye.mods.battlecards.Cards;

import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardEffect;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardTooltipNester;
import net.tigereye.mods.battlecards.Events.BeginCardActionCallback;
import net.tigereye.mods.battlecards.Items.interfaces.BattleCardItem;

import java.util.Collection;
import java.util.List;

public interface BattleCard {

    Identifier getID();
    int getChargeEffectCost();
    Text getName();
    Text getBasicDescription();
    Text getChargeDescription();
    List<Identifier> getVariants();
    void addVariant(Identifier id);
    Collection<String> getQuickKeywords();
    Collection<String> getChargeKeywords();
    List<CardEffect> getQuickEffects();
    List<CardEffect> getChargeEffects();
    default boolean performQuickEffect(LivingEntity user, ItemStack stack) {
        PersistentCardEffectContext pContext = new PersistentCardEffectContext(user,this,stack);
        BeginCardActionCallback.EVENT.invoker().beginCardAction(pContext,user,true);
        getQuickEffects().forEach((cardEffect -> cardEffect.apply(pContext)));
        return true;
    }
    default boolean performChargeEffect(LivingEntity user, ItemStack stack) {
        PersistentCardEffectContext pContext = new PersistentCardEffectContext(user,this,stack);
        BeginCardActionCallback.EVENT.invoker().beginCardAction(pContext,user,false);
        getChargeEffects().forEach((cardEffect -> cardEffect.apply(pContext)));
        return false;
    }
    ItemStack getScrapValue();
    default void appendTooltip(ItemStack itemStack, Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType) {
        if(tooltipType.isAdvanced()) {
            tooltip.add(Text.translatable("card.battlecards.tooltip.quick_header"));
            for (CardEffect effect : this.getQuickEffects()) {
                if (effect instanceof CardTooltipNester tooltipNester) {
                    tooltipNester.appendNestedTooltip(context, tooltip, tooltipType, 1);
                }
            }
            int cost = this.getChargeEffectCost();
            int modifiedCost = cost;
            if(itemStack.getItem() instanceof BattleCardItem bci){
                modifiedCost = bci.getChargeEffectCost(null,itemStack,true);
            }
            tooltip.add(Text.translatable("card.battlecards.tooltip.charge_header", this.getChargeEffectCost(),
                    cost != modifiedCost ? " ("+modifiedCost+")" : ""));
            for (CardEffect effect : this.getChargeEffects()) {
                if (effect instanceof CardTooltipNester tooltipNester) {
                    tooltipNester.appendNestedTooltip(context, tooltip, tooltipType, 1);
                }
            }
        }
        else{
            tooltip.add(Text.translatable("card.battlecards.tooltip.quick_header"));
            tooltip.add(getBasicDescription());
            int cost = this.getChargeEffectCost();
            int modifiedCost = cost;
            if(itemStack.getItem() instanceof BattleCardItem bci){
                modifiedCost = bci.getChargeEffectCost(null,itemStack,true);
            }
            tooltip.add(Text.translatable("card.battlecards.tooltip.charge_header", this.getChargeEffectCost(),
                    cost != modifiedCost ? " ("+modifiedCost+")" : ""));
            tooltip.add(getChargeDescription());
        }
    }
}
