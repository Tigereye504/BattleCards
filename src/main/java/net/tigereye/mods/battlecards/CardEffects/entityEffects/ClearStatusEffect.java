package net.tigereye.mods.battlecards.CardEffects.entityEffects;

import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import com.google.gson.JsonElement;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.CardEffects.context.CardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardEffect;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardTooltipNester;
import net.tigereye.mods.battlecards.CardEffects.scalar.ConstantScalarEffect;
import net.tigereye.mods.battlecards.CardEffects.scalar.CardScalar;
import net.tigereye.mods.battlecards.CardEffects.json.CardEffectSerializer;
import net.tigereye.mods.battlecards.Cards.Json.CardSerializer;

import java.util.ArrayList;
import java.util.List;

public class ClearStatusEffect implements CardEffect, CardTooltipNester {

    RegistryEntry<StatusEffect> type = null;
    CardScalar count = new ConstantScalarEffect(-1);
    boolean targetPositive = true;
    boolean targetNegative = true;

    @Override
    public void apply(PersistentCardEffectContext pContext, CardEffectContext context) {
        if(context.target != null){
            apply(pContext,context.target, context);
        }
        else {
            apply(pContext, pContext.user, context);
        }
    }

    private void apply(PersistentCardEffectContext pContext, Entity target, CardEffectContext context) {
        int count = (int) Math.floor(this.count.getValue(pContext,context));
        if(target instanceof LivingEntity livingEntity) {
            if (type != null){
                livingEntity.removeStatusEffect(type);
            }
            else {
                int amountToClear = 0;
                List<RegistryEntry<StatusEffect>> toClear = new ArrayList<>();
                for(StatusEffectInstance instance : livingEntity.getStatusEffects()){
                    if(count >= 0 && amountToClear >= count){
                        break;
                    }
                    if((instance.getEffectType().value().isBeneficial() && targetPositive)
                            || (!instance.getEffectType().value().isBeneficial() && targetNegative)){
                        toClear.add(instance.getEffectType());
                        amountToClear++;
                    }
                }
                for(RegistryEntry<StatusEffect> effect : toClear){
                    livingEntity.removeStatusEffect(effect);
                }
            }
        }
    }

    public void appendNestedTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType, int depth) {
        if(type != null){
            tooltip.add(Text.literal(" ".repeat(depth)).append(
                    Text.translatable("card.battlecards.tooltip.clear_status", type.value().getName())));
        }
        else {
            tooltip.add(Text.literal(" ".repeat(depth)).append(
                    Text.translatable("card.battlecards.tooltip.clear_status_count", count.appendInlineTooltip(context, tooltip, tooltipType).getString())));
        }
    }

    public static class Serializer implements CardEffectSerializer {
        @Override
        public ClearStatusEffect readFromJson(Identifier id, JsonElement entry) {
            ClearStatusEffect output = new ClearStatusEffect();

            String statusEffect = CardSerializer.readOrDefaultString(id,"type",entry,"");
            if(!statusEffect.isEmpty()) {
                Identifier statusEffectID = Identifier.of(statusEffect);
                output.type = Registries.STATUS_EFFECT.getEntry(statusEffectID).orElse(null);
                if (output.type == null) {
                    Battlecards.LOGGER.error("Could not find status effect {} in clear_status in {}!", statusEffectID,id.toString());
                }
            }

            output.count = CardSerializer.readOrDefaultScalar(id,"count",entry,-1);
            output.targetPositive = CardSerializer.readOrDefaultBoolean(id,"targetPositive",entry,true);
            output.targetNegative = CardSerializer.readOrDefaultBoolean(id,"targetNegative",entry,true);

            return output;
        }
    }
}
