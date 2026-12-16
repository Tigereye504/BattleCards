package net.tigereye.mods.battlecards.Mixin;

import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.tigereye.mods.battlecards.Items.BattlecardsDeckItem;
import net.tigereye.mods.battlecards.Util.HotbarLock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerEntity.class)
public class ServerPlayerEntityMixin {
    /** Blocks the drop key (Q / Ctrl+Q) while the hotbar is locked. */
    @Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
    private void battlecards$lockDrop(boolean entireStack, CallbackInfoReturnable<Boolean> cir){
        if(HotbarLock.isHotbarLocked((ServerPlayerEntity)(Object)this)){
            cir.setReturnValue(false);
        }
    }

    /**
     * Deactivates any active deck before the inventory is dropped (or kept, with keepInventory),
     * so temporary cards and duds vanish and the stashed hotbar items are restored.
     */
    @Inject(method = "onDeath", at = @At("HEAD"))
    private void battlecards$deactivateDecksOnDeath(DamageSource damageSource, CallbackInfo ci){
        BattlecardsDeckItem.deactivateActiveDecks((ServerPlayerEntity)(Object)this);
    }
}
