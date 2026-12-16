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
import net.tigereye.mods.battlecards.Events.StatusEffectCardEffectCallback;

import java.util.List;

public class ApplyStatusEffect implements CardEffect, CardTooltipNester {

    RegistryEntry<StatusEffect> type = null;
    CardScalar duration = new ConstantScalarEffect(1);
    CardScalar magnitude = new ConstantScalarEffect(0);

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
        if(type != null && target instanceof LivingEntity livingEntity){
            StatusEffectInstance instance = new StatusEffectInstance(type,(int)duration.getValue(pContext,context),(int)magnitude.getValue(pContext, context));
            instance = StatusEffectCardEffectCallback.EVENT.invoker()
                    .modifyStatusEffect(pContext,target,context,instance);
            livingEntity.addStatusEffect(instance);
        }
    }

    public void appendNestedTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType, int depth) {
        if(type == null){
            tooltip.add(Text.literal(" ".repeat(depth)+"Malformed Apply Status Card Effect"));
            return;
        }
        tooltip.add(Text.literal(" ".repeat(depth)).append(
                Text.translatable("card.battlecards.tooltip.status",type.value().getName(),
                        magnitude.appendInlineTooltip(context, tooltip, tooltipType).getString(),
                        duration.appendInlineTooltip(context, tooltip, tooltipType).getString())));
    }

    public static class Serializer implements CardEffectSerializer {
        @Override
        public ApplyStatusEffect readFromJson(Identifier id, JsonElement entry) {
            ApplyStatusEffect output = new ApplyStatusEffect();

            Identifier statusEffectID = Identifier.of(CardSerializer.readOrDefaultString(id,"type",entry,""));
            output.type = Registries.STATUS_EFFECT.getEntry(statusEffectID).orElse(null);
            if(output.type == null) {
                Battlecards.LOGGER.error("Could not find status effect {} in apply_status in {}!", statusEffectID,id.toString());
            }

            output.duration = CardSerializer.readOrDefaultScalar(id,"duration",entry,1);
            output.magnitude = CardSerializer.readOrDefaultScalar(id,"magnitude",entry,0);

            return output;
        }
    }
}
