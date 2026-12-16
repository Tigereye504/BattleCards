package net.tigereye.mods.battlecards.CardEffects.scalar;

import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import com.google.gson.JsonElement;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.CardEffects.context.CardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardEffect;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardTooltipNester;
import net.tigereye.mods.battlecards.CardEffects.json.CardEffectSerializer;
import net.tigereye.mods.battlecards.Cards.Json.CardSerializer;

import java.util.ArrayList;
import java.util.List;

public class BoundingScalarEffect implements CardEffect, CardScalar, CardTooltipNester {

    private static final CardScalar DEFAULT_MINIMUM = new ConstantScalarEffect(Float.MIN_VALUE);
    private static final CardScalar DEFAULT_MAXIMUM = new ConstantScalarEffect(Float.MAX_VALUE);

    List<CardEffect> effects = new ArrayList<>();
    CardScalar low;
    CardScalar value;
    CardScalar high;


    public BoundingScalarEffect(){}

    @Override
    public void apply(PersistentCardEffectContext pContext, CardEffectContext context) {
        CardEffectContext newContext = context.clone();
        newContext.scalar = getValue(pContext,context);
        for(CardEffect effect : effects){
            effect.apply(pContext, newContext);
        }
    }

    @Override
    public float getValue(PersistentCardEffectContext pContext, CardEffectContext context) {
        return Math.min(Math.max(value.getValue(pContext, context), low.getValue(pContext,context)), high.getValue(pContext, context));
    }

    public void addCardEffect(CardEffect effect){
        effects.add(effect);
    }

    public void appendNestedTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType, int depth) {
        if(!effects.isEmpty()){
            tooltip.add(Text.literal(" ".repeat(depth)).append(
                    Text.translatable("card.battlecards.tooltip.bounding_scalar",
                            value.appendInlineTooltip(context, tooltip, tooltipType),
                            low.appendInlineTooltip(context, tooltip, tooltipType),
                            high.appendInlineTooltip(context, tooltip, tooltipType))));
            for(CardEffect effect : effects){
                if(effect instanceof CardTooltipNester nester){
                    nester.appendNestedTooltip(context, tooltip, tooltipType, depth+1);
                }
            }
        }
    }

    public Text appendInlineTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType) {
        return Text.translatable("card.battlecards.tooltip.bounding_scalar.inline"
                ,value.appendInlineTooltip(context, tooltip, tooltipType)
                ,low.appendInlineTooltip(context, tooltip, tooltipType)
                ,high.appendInlineTooltip(context, tooltip, tooltipType));
    }

    public static class Serializer implements CardEffectSerializer {
        @Override
        public BoundingScalarEffect readFromJson(Identifier id, JsonElement entry) {
            BoundingScalarEffect output = new BoundingScalarEffect();
            output.effects = CardSerializer.readCardEffects(id, "effects",entry);
            output.low = CardSerializer.readOrDefaultScalar(id,"low",entry,DEFAULT_MINIMUM);
            output.high = CardSerializer.readOrDefaultScalar(id,"high",entry,DEFAULT_MAXIMUM);
            if(output.low == DEFAULT_MINIMUM && output.high == DEFAULT_MAXIMUM){
                Battlecards.LOGGER.warn("Bounded Scalar in {} applies no bounds!", id.toString());
            }
            output.value = CardSerializer.readOrDefaultScalar(id,"value",entry,new XScalarEffect());
            return output;
        }
    }
}
