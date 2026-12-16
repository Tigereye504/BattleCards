package net.tigereye.mods.battlecards.Mixin;

import net.minecraft.server.network.ServerPlayerEntity;
import net.tigereye.mods.battlecards.Util.HotbarLock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Blocks the drop key (Q / Ctrl+Q) while the hotbar is locked. */
@Mixin(ServerPlayerEntity.class)
public class ServerPlayerEntityMixin {
    @Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
    private void battlecards$lockDrop(boolean entireStack, CallbackInfoReturnable<Boolean> cir){
        if(HotbarLock.isHotbarLocked((ServerPlayerEntity)(Object)this)){
            cir.setReturnValue(false);
        }
    }
}
