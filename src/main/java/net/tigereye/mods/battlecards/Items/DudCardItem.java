package net.tigereye.mods.battlecards.Items;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.Items.interfaces.CardOwningItem;

import java.util.List;

/**
 * A placeholder drawn by a deck once its draw pile is empty. It occupies a hotbar slot but cannot be played.
 * Duds are deliberately not BattleCardItems, so they never count as playable cards.
 */
public class DudCardItem extends Item {

    public DudCardItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        //a dud whose deck is gone has no reason to exist
        if(CardOwningItem.findOwningItemInvSlot(stack, user) == null){
            stack.setCount(0);
            return TypedActionResult.consume(stack);
        }
        return TypedActionResult.fail(stack);
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("item.battlecards.dud_card.tooltip").formatted(Formatting.GRAY));
    }
}
