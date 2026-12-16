package net.tigereye.mods.battlecards.CardEffects.scalar;

import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import com.google.gson.JsonElement;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.Registries;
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

public class StatusLevelScalarEffect implements CardEffect, CardScalar, CardTooltipNester {

    List<CardEffect> effects = new ArrayList<>();
    RegistryEntry<StatusEffect> type = null;
    boolean userElseTarget = true;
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
        if(type != null) {
            Entity scalarEntity = userElseTarget ? pContext.user : context.target;
            if (scalarEntity instanceof LivingEntity livingEntity) {
                int scalar = livingEntity.hasStatusEffect(type) ? livingEntity.getStatusEffect(type).getAmplifier()+1 : 0;
                return replaceElseAdd ? scalar : scalar + context.scalar;
            }
        }
        return replaceElseAdd ? 0 : context.scalar;
    }

    public void addCardEffect(CardEffect effect){
        effects.add(effect);
    }

    public void appendNestedTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType, int depth) {
        if(!effects.isEmpty()){
            tooltip.add(Text.literal(" ".repeat(depth)).append(
                    Text.translatable("card.battlecards.tooltip.status_magnitude_scalar",
                            replaceElseAdd ? "" : "X + ",
                            userElseTarget ? "User's" : "Target's",
                            type != null ? type.value().getName() : "MISSING STATUS EFFECT")));
            for(CardEffect effect : effects){
                if(effect instanceof CardTooltipNester nester){
                    nester.appendNestedTooltip(context, tooltip, tooltipType, depth+1);
                }
            }
        }
    }

    public Text appendInlineTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType) {
        return Text.translatable("card.battlecards.tooltip.status_magnitude_scalar.inline",
                userElseTarget ? "User's" : "Target's",
                type != null ? type.value().getName() : "MISSING STATUS EFFECT");
    }

    public static class Serializer implements CardEffectSerializer {
        @Override
        public StatusLevelScalarEffect readFromJson(Identifier id, JsonElement entry) {
            StatusLevelScalarEffect output = new StatusLevelScalarEffect();
            output.effects = CardSerializer.readCardEffects(id, "effects",entry);

            Identifier statusEffectID = Identifier.of(CardSerializer.readOrDefaultString(id,"type",entry,""));
            output.type = Registries.STATUS_EFFECT.getEntry(statusEffectID).orElse(null);
            if(output.type == null) {
                Battlecards.LOGGER.error("Could not find status effect {}!", statusEffectID);
            }

            output.userElseTarget = CardSerializer.readOrDefaultBoolean(id,"userElseTarget",entry,true);
            output.replaceElseAdd = CardSerializer.readOrDefaultBoolean(id,"replaceElseAdd",entry,true);
            return output;
        }
    }
}
