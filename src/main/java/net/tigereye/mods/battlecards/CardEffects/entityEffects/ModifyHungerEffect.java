package net.tigereye.mods.battlecards.CardEffects.entityEffects;

import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import com.google.gson.JsonElement;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.HungerManager;
import net.minecraft.entity.player.PlayerEntity;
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

public class ModifyHungerEffect implements CardEffect, CardTooltipNester {

    CardScalar hunger;
    CardScalar saturation;
    boolean modifyElseSet;

    @Override
    public void apply(PersistentCardEffectContext pContext, CardEffectContext context) {
        Entity target;
        if(context.target != null){
            target = context.target;
        }
        else {
            target = pContext.user;
        }
        if(target instanceof PlayerEntity pEntity){
            HungerManager manager = pEntity.getHungerManager();
            manager.setFoodLevel((modifyElseSet ? manager.getFoodLevel() : 0)+((int)hunger.getValue(pContext, context)));
            manager.setSaturationLevel((modifyElseSet ? manager.getSaturationLevel() : 0)+saturation.getValue(pContext, context));
        }
    }

    public void appendNestedTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType, int depth) {
        if(modifyElseSet) {
            tooltip.add(Text.literal(" ".repeat(depth)).append(
                    Text.translatable("card.battlecards.tooltip.modify_hunger",
                            hunger.appendInlineTooltip(context, tooltip, tooltipType).getString(),
                            saturation.appendInlineTooltip(context, tooltip, tooltipType).getString())));
        }
        else{
            tooltip.add(Text.literal(" ".repeat(depth)).append(
                    Text.translatable("card.battlecards.tooltip.modify_hunger.set",
                            hunger.appendInlineTooltip(context, tooltip, tooltipType).getString(),
                            saturation.appendInlineTooltip(context, tooltip, tooltipType).getString())));
        }
    }

    public static class Serializer implements CardEffectSerializer {
        @Override
        public CardEffect readFromJson(Identifier id, JsonElement entry) {
            ModifyHungerEffect output = new ModifyHungerEffect();
            output.hunger = CardSerializer.readOrDefaultScalar(id, "hunger",entry,0);
            output.saturation = CardSerializer.readOrDefaultScalar(id, "saturation",entry,0);
            output.modifyElseSet = CardSerializer.readOrDefaultBoolean(id,"modifyElseSet",entry,true);
            return output;
        }
    }
}
