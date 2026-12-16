package net.tigereye.mods.battlecards.Mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.tigereye.mods.battlecards.Util.HotbarLock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Locked hotbar slots accept nothing and give nothing (covers shift-click, double-click collect, drag, bundles). */
@Mixin(Slot.class)
public class SlotMixin {
    @Inject(method = "canInsert", at = @At("HEAD"), cancellable = true)
    private void battlecards$lockInsert(ItemStack stack, CallbackInfoReturnable<Boolean> cir){
        if(HotbarLock.isSlotLocked((Slot)(Object)this)){
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canTakeItems", at = @At("HEAD"), cancellable = true)
    private void battlecards$lockTake(PlayerEntity player, CallbackInfoReturnable<Boolean> cir){
        if(HotbarLock.isSlotLocked((Slot)(Object)this)){
            cir.setReturnValue(false);
        }
    }
}
