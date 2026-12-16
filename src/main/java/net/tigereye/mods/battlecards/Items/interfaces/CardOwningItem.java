package net.tigereye.mods.battlecards.Items.interfaces;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.registration.BCComponents;

import java.util.UUID;

public interface CardOwningItem {
    boolean isOwnerOfCard(ItemStack owner, ItemStack card);
    void afterOwnedCardPlayed(World world, PlayerEntity user, ItemStack cardOwningItem, ItemStack card);

    public static boolean isCardOwned(ItemStack card){
        return card.contains(BCComponents.CARD_OWNER);
    }

    /** Returns the owner id on a card or card-owning item, or null. */
    public static UUID getOwner(ItemStack stack){
        return stack.get(BCComponents.CARD_OWNER);
    }

    public static ItemStack findOwningItemInvSlot(ItemStack card, PlayerEntity entity){
        if(isCardOwned(card)){
            PlayerInventory inv = entity.getInventory();
            for (int i = 0; i < inv.size(); i++) {
                ItemStack invItem = inv.getStack(i);
                if(invItem.getItem() instanceof CardOwningItem coi && coi.isOwnerOfCard(invItem,card)){
                    return invItem;
                }
            }
        }
        return null;
    }
}
