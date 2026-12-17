package net.tigereye.mods.battlecards.CardEffects.entityEffects;

import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import com.google.gson.JsonElement;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.tigereye.mods.battlecards.CardEffects.context.CardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardEffect;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardTooltipNester;
import net.tigereye.mods.battlecards.CardEffects.scalar.CardScalar;
import net.tigereye.mods.battlecards.CardEffects.json.CardEffectSerializer;
import net.tigereye.mods.battlecards.Cards.Json.CardSerializer;
import net.tigereye.mods.battlecards.Mixin.LivingEntityInvoker;

import java.util.List;

public class ModifyAbsorptionEffect implements CardEffect, CardTooltipNester {

    CardScalar amount;
    CardScalar scalingAmount;
    boolean modifyElseSet = true;

    @Override
    public void apply(PersistentCardEffectContext pContext, CardEffectContext context) {
        Entity target;
        if(context.target != null){
            target = context.target;
        }
        else {
            target = pContext.user;
        }
        if(target instanceof LivingEntity livingEntity) {
            float totalAmount = amount.getValue(pContext, context) + (scalingAmount.getValue(pContext, context)*context.scalar);
            float newAmount = modifyElseSet ? livingEntity.getAbsorptionAmount() + totalAmount : totalAmount;
            //vanilla setAbsorptionAmount clamps to GENERIC_MAX_ABSORPTION (0 without the absorption status), so bypass it
            ((LivingEntityInvoker) livingEntity).battlecards$setAbsorptionAmountUnclamped(Math.max(0, newAmount));
        }
    }

    public void appendNestedTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType, int depth) {
        if(modifyElseSet) {
            tooltip.add(Text.literal(" ".repeat(depth)).append(
                    Text.translatable("card.battlecards.tooltip.modify_absorption",
                            amount.appendInlineTooltip(context, tooltip, tooltipType).getString(),
                            scalingAmount.appendInlineTooltip(context, tooltip, tooltipType).getString() + "X")));
        }
        else{
            tooltip.add(Text.literal(" ".repeat(depth)).append(
                    Text.translatable("card.battlecards.tooltip.modify_absorption.set",
                            amount.appendInlineTooltip(context, tooltip, tooltipType).getString(),
                            scalingAmount.appendInlineTooltip(context, tooltip, tooltipType).getString() + "X")));
        }
    }

    public static class Serializer implements CardEffectSerializer {
        @Override
        public CardEffect readFromJson(Identifier id, JsonElement entry) {
            ModifyAbsorptionEffect output = new ModifyAbsorptionEffect();
            output.amount = CardSerializer.readOrDefaultScalar(id, "amount",entry,0);
            output.scalingAmount = CardSerializer.readOrDefaultScalar(id, "scalingAmount",entry,0);
            output.modifyElseSet = CardSerializer.readOrDefaultBoolean(id,"modifyElseSet",entry,true);
            return output;
        }
    }
}
