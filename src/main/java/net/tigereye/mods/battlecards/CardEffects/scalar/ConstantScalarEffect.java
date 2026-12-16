package net.tigereye.mods.battlecards.CardEffects.scalar;

import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import com.google.gson.JsonElement;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.CardEffects.context.CardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardEffect;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardTooltipNester;
import net.tigereye.mods.battlecards.CardEffects.json.CardEffectSerializer;
import net.tigereye.mods.battlecards.Cards.Json.CardSerializer;

import java.util.ArrayList;
import java.util.List;

public class ConstantScalarEffect implements CardEffect, CardScalar, CardTooltipNester {

    public static final ConstantScalarEffect ZERO = new ConstantScalarEffect(0);
    List<CardEffect> effects = new ArrayList<>();
    float amount = 0;

    public ConstantScalarEffect(){}

    public ConstantScalarEffect(float amount){this.amount = amount;}

    @Override
    public void apply(PersistentCardEffectContext pContext, CardEffectContext context) {
        CardEffectContext newContext = context.clone();
        newContext.scalar = amount;
        for(CardEffect effect : effects){
            effect.apply(pContext, newContext);
        }
    }

    @Override
    public float getValue(PersistentCardEffectContext pContext, CardEffectContext context) {
        return amount;
    }

    public void addCardEffect(CardEffect effect){
        effects.add(effect);
    }

    public void appendNestedTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType, int depth) {
        if(!effects.isEmpty()){
            tooltip.add(Text.literal(" ".repeat(depth)).append(
                    Text.translatable("card.battlecards.tooltip.constant_scalar",
                            amount)));
            for(CardEffect effect : effects){
                if(effect instanceof CardTooltipNester nester){
                    nester.appendNestedTooltip(context, tooltip, tooltipType, depth+1);
                }
            }
        }
    }

    public Text appendInlineTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType) {
        return Text.translatable("card.battlecards.tooltip.constant_scalar.inline",
                amount == Float.MAX_VALUE ? "∞" : amount == Float.MIN_VALUE ? "-∞" : amount);
    }

    @Override
    public boolean equals(Object obj){
        if(obj instanceof ConstantScalarEffect cse){
            return this.amount == cse.amount;
        }
        return false;
    }

    public static class Serializer implements CardEffectSerializer {
        @Override
        public ConstantScalarEffect readFromJson(Identifier id, JsonElement entry) {
            ConstantScalarEffect output = new ConstantScalarEffect();
            output.effects = CardSerializer.readCardEffects(id, "effects",entry);
            output.amount = CardSerializer.readOrDefaultFloat(id,"amount",entry,0);
            return output;
        }
    }
}
