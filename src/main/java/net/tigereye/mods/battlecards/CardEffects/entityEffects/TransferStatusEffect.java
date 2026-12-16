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
import net.tigereye.mods.battlecards.CardEffects.scalar.CardScalar;
import net.tigereye.mods.battlecards.CardEffects.json.CardEffectSerializer;
import net.tigereye.mods.battlecards.Cards.Json.CardSerializer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class TransferStatusEffect implements CardEffect, CardTooltipNester {

    RegistryEntry<StatusEffect> type = null;
    CardScalar count;
    boolean targetPositive = true;
    boolean targetNegative = true;
    boolean userToTarget = true;

    @Override
    public void apply(PersistentCardEffectContext pContext, CardEffectContext context) {
        Entity target;
        if(context.target != null){
            target = context.target;
        }
        else {
            return;
        }
        Entity donor = userToTarget ? pContext.user : target;
        Entity receiver = userToTarget ? target : pContext.user;
        if(donor instanceof LivingEntity leDonor) {
            List<StatusEffectInstance> toMove = new ArrayList<>();
            if (type != null && leDonor.hasStatusEffect(type)){
                toMove.add(leDonor.getStatusEffect(type));
            }
            else {
                int amountToMove = 0;
                //strongest effects (highest amplifier, then longest duration) are transferred first
                List<StatusEffectInstance> effectInstances = new ArrayList<>(leDonor.getStatusEffects());
                effectInstances.sort(Comparator.comparingInt(StatusEffectInstance::getAmplifier)
                        .thenComparingInt((StatusEffectInstance instance) -> instance.isInfinite() ? Integer.MAX_VALUE : instance.getDuration())
                        .reversed());
                int count = (int)Math.floor(this.count.getValue(pContext, context));
                for(StatusEffectInstance instance : effectInstances){
                    if(amountToMove >= count){
                        break;
                    }
                    if((instance.getEffectType().value().isBeneficial() && targetPositive)
                            || (!instance.getEffectType().value().isBeneficial() && targetNegative)){
                        toMove.add(instance);
                        amountToMove++;
                    }
                }
            }
            for(StatusEffectInstance instance : toMove){
                leDonor.removeStatusEffect(instance.getEffectType());
                if(receiver instanceof LivingEntity leReciever){
                    leReciever.addStatusEffect(instance);
                }
            }
        }
    }

    public void appendNestedTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType, int depth) {
        if(type != null){
            tooltip.add(Text.literal(" ".repeat(depth)).append(
                    Text.translatable("card.battlecards.tooltip.transfer_status", type.value().getName())));
        }
        else {
            tooltip.add(Text.literal(" ".repeat(depth)).append(
                    Text.translatable("card.battlecards.tooltip.transfer_status_count", count.appendInlineTooltip(context, tooltip, tooltipType).getString())));
        }
    }

    public static class Serializer implements CardEffectSerializer {
        @Override
        public TransferStatusEffect readFromJson(Identifier id, JsonElement entry) {
            TransferStatusEffect output = new TransferStatusEffect();

            String statusEffect = CardSerializer.readOrDefaultString(id,"type",entry,"");
            if(!statusEffect.isEmpty()) {
                Identifier statusEffectID = Identifier.of(statusEffect);
                output.type = Registries.STATUS_EFFECT.getEntry(statusEffectID).orElse(null);
                if (output.type == null) {
                    Battlecards.LOGGER.error("Could not find status effect {} in transfer_status in {}!", statusEffectID,id.toString());
                }
            }

            output.count = CardSerializer.readOrDefaultScalar(id,"count",entry,0);
            output.targetPositive = CardSerializer.readOrDefaultBoolean(id,"targetPositive",entry,true);
            output.targetNegative = CardSerializer.readOrDefaultBoolean(id,"targetNegative",entry,true);
            output.userToTarget = CardSerializer.readOrDefaultBoolean(id,"userToTarget",entry,true);

            return output;
        }
    }
}
