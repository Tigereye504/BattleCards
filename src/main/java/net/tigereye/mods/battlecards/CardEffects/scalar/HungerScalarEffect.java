package net.tigereye.mods.battlecards.CardEffects.scalar;

import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import com.google.gson.JsonElement;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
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

public class HungerScalarEffect implements CardEffect, CardScalar, CardTooltipNester {

    List<CardEffect> effects = new ArrayList<>();
    CardScalar nonPlayerHungerPerEffectLevel = new ConstantScalarEffect(3);
    boolean userElseTarget = true;
    boolean missingElseCurrent = true;
    boolean replaceElseAdd = true;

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
        Entity scalarEntity = userElseTarget ? pContext.user : context.target;
        int hungerlevel = 20;
        if(scalarEntity instanceof PlayerEntity playerEntity){
            hungerlevel = playerEntity.getHungerManager().getFoodLevel();
        }
        else if(scalarEntity instanceof LivingEntity livingEntity){
            hungerlevel = (int)Math.max(0,
                    20 - (nonPlayerHungerPerEffectLevel.getValue(pContext, context)*(livingEntity.getStatusEffect(StatusEffects.HUNGER).getAmplifier()+1)));
        }
        return (replaceElseAdd ? 0 : context.scalar) +
                (missingElseCurrent ? 20 - hungerlevel : hungerlevel);
    }

    public void addCardEffect(CardEffect effect){
        effects.add(effect);
    }

    public void appendNestedTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType, int depth) {
        if(!effects.isEmpty()){
            tooltip.add(Text.literal(" ".repeat(depth)).append(
                    Text.translatable("card.battlecards.tooltip.hunger_scalar",
                            replaceElseAdd ? "" : "X + ",
                            userElseTarget ? "User's" : "Target's",
                            missingElseCurrent ? "Missing" : "Current")));
            for(CardEffect effect : effects){
                if(effect instanceof CardTooltipNester nester){
                    nester.appendNestedTooltip(context, tooltip, tooltipType, depth+1);
                }
            }
        }
    }

    public Text appendInlineTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType) {
        return Text.translatable("card.battlecards.tooltip.hunger_scalar.inline",
                replaceElseAdd ? "" : "X + ",
                userElseTarget ? "User's" : "Target's",
                missingElseCurrent ? "Missing" : "Current");
    }

    public static class Serializer implements CardEffectSerializer {
        @Override
        public HungerScalarEffect readFromJson(Identifier id, JsonElement entry) {
            HungerScalarEffect output = new HungerScalarEffect();
            output.effects = CardSerializer.readCardEffects(id, "effects",entry);
            output.nonPlayerHungerPerEffectLevel = CardSerializer.readOrDefaultScalar(id,"nonPlayerHungerPerEffectLevel",entry,3);
            output.userElseTarget = CardSerializer.readOrDefaultBoolean(id,"userElseTarget",entry,true);
            output.missingElseCurrent = CardSerializer.readOrDefaultBoolean(id,"missingElseCurrent",entry,true);
            output.replaceElseAdd = CardSerializer.readOrDefaultBoolean(id,"replaceElseAdd",entry,true);
            return output;
        }
    }
}
