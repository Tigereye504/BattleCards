package net.tigereye.mods.battlecards.client.Mixin;

import net.minecraft.client.network.ClientPlayerEntity;
import net.tigereye.mods.battlecards.Util.HotbarLock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The client removes a dropped item before the server confirms, so the drop must also be blocked here to avoid a flicker. */
@Mixin(ClientPlayerEntity.class)
public class ClientPlayerEntityMixin {
    @Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
    private void battlecards$lockDrop(boolean entireStack, CallbackInfoReturnable<Boolean> cir){
        if(HotbarLock.isHotbarLocked((ClientPlayerEntity)(Object)this)){
            cir.setReturnValue(false);
        }
    }
}
