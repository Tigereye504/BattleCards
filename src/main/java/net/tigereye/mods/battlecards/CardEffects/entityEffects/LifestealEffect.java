package net.tigereye.mods.battlecards.CardEffects.entityEffects;

import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import com.google.gson.JsonElement;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.CardEffects.context.CardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardEffect;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardTooltipNester;
import net.tigereye.mods.battlecards.CardEffects.scalar.CardScalar;
import net.tigereye.mods.battlecards.CardEffects.json.CardEffectSerializer;
import net.tigereye.mods.battlecards.Cards.Json.CardSerializer;

import java.util.List;

public class LifestealEffect implements CardEffect, CardTooltipNester {

    CardScalar ratio;

    @Override
    public void apply(PersistentCardEffectContext pContext, CardEffectContext context) {
        if(pContext.user instanceof LivingEntity livingEntity) {
            livingEntity.heal(context.scalar*ratio.getValue(pContext,context));
        }
    }

    public void appendNestedTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType, int depth) {
        tooltip.add(Text.literal(" ".repeat(depth)).append(
                Text.translatable("card.battlecards.tooltip.lifesteal",ratio.appendInlineTooltip(context, tooltip, tooltipType).getString())));
    }

    public static class Serializer implements CardEffectSerializer {
        @Override
        public CardEffect readFromJson(Identifier id, JsonElement entry) {
            LifestealEffect output = new LifestealEffect();
            output.ratio = CardSerializer.readOrDefaultScalar(id, "amount",entry,1);
            return output;
        }
    }
}
