package net.tigereye.mods.battlecards.Mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.collection.DefaultedList;
import net.tigereye.mods.battlecards.Items.BattlecardsDeckItem;
import net.tigereye.mods.battlecards.Util.HotbarLock;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ignores any click on a locked slot (which also stops item-specific click handling, such as adding cards to
 * the active deck), and number-key / offhand swaps that would write directly into a locked hotbar or offhand slot.
 * Runs identically on client and server, so the client's prediction matches.
 */
@Mixin(ScreenHandler.class)
public abstract class ScreenHandlerMixin {
    @Shadow @Final public DefaultedList<Slot> slots;

    @Inject(method = "internalOnSlotClick", at = @At("HEAD"), cancellable = true)
    private void battlecards$lockHotbarClicks(int slotIndex, int button, SlotActionType actionType, PlayerEntity player, CallbackInfo ci){
        if(actionType == SlotActionType.QUICK_CRAFT){
            return; //drag-placing is filtered per slot by Slot.canInsert
        }
        if(slotIndex >= 0 && slotIndex < slots.size() && HotbarLock.isSlotLocked(slots.get(slotIndex))){
            ci.cancel();
            return;
        }
        if(actionType == SlotActionType.SWAP && HotbarLock.isHotbarLocked(player)){
            boolean hotbarTarget = button >= 0 && button < BattlecardsDeckItem.HOTBAR_SIZE;
            boolean offhandTarget = button == PlayerInventory.OFF_HAND_SLOT;
            if(hotbarTarget || offhandTarget){
                ci.cancel();
            }
        }
    }
}
