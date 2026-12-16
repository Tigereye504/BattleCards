package net.tigereye.mods.battlecards.Util;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.tigereye.mods.battlecards.Items.BattlecardsDeckItem;
import net.tigereye.mods.battlecards.registration.BCComponents;

/**
 * While a deck is active (it has stashed the hotbar and offhand), both belong to the deck:
 * nothing may be moved into or out of it, and the active deck itself may not be moved.
 * Every check here works on both client and server, since the deck's components are synced.
 */
public final class HotbarLock {

    private HotbarLock() {}

    public static boolean isActiveDeck(ItemStack stack){
        return stack.getItem() instanceof BattlecardsDeckItem && stack.contains(BCComponents.HOTBAR_STORAGE);
    }

    public static boolean isHotbarLocked(PlayerEntity player){
        if(player == null || player.isSpectator()){
            return false;
        }
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            if(isActiveDeck(inv.getStack(i))){
                return true;
            }
        }
        return false;
    }

    /** True if the given slot is a hotbar or offhand slot (or holds the active deck) of a player whose hotbar is locked. */
    public static boolean isSlotLocked(Slot slot){
        if(!(slot.inventory instanceof PlayerInventory inv)){
            return false;
        }
        int index = slot.getIndex();
        boolean guarded = index < BattlecardsDeckItem.HOTBAR_SIZE || index == PlayerInventory.OFF_HAND_SLOT
                || isActiveDeck(slot.getStack());
        return guarded && isHotbarLocked(inv.player);
    }
}
