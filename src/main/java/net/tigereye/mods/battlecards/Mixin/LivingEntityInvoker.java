package net.tigereye.mods.battlecards.Mixin;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface LivingEntityInvoker {
    //bypasses the clamp to GENERIC_MAX_ABSORPTION applied by setAbsorptionAmount
    @Invoker("setAbsorptionAmountUnclamped")
    void battlecards$setAbsorptionAmountUnclamped(float absorptionAmount);
}
