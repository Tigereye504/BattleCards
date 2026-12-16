package net.tigereye.mods.battlecards.CardEffects.scalar;

import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.CardEffects.context.CardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;

import java.util.List;

public interface CardScalar {
    float getValue(PersistentCardEffectContext pContext, CardEffectContext context);
    default Text appendInlineTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType){return Text.literal("<missing>");}
}
