package net.tigereye.mods.battlecards.Mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.tigereye.mods.battlecards.StatusEffects.BCStatusEffect;
import net.tigereye.mods.battlecards.registration.BCStatusEffects;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin{
    @Shadow public abstract boolean hasStatusEffect(RegistryEntry<StatusEffect> effect);

    /** Undeath: healing and harming effects are inverted, as for undead mobs. */
    @Inject(at = @At("HEAD"), method = "hasInvertedHealingAndHarm", cancellable = true)
    public void battlecards$undeathInvertsHealingAndHarm(CallbackInfoReturnable<Boolean> cir) {
        if(this.hasStatusEffect(BCStatusEffects.UNDEATH)){
            cir.setReturnValue(true);
        }
    }

    /** Server-side hook for BCStatusEffect#onAppliedToEntity. */
    @Inject(at = @At("TAIL"), method = "onStatusEffectApplied")
    public void battlecards$onStatusEffectApplied(StatusEffectInstance effect, @Nullable Entity source, CallbackInfo ci) {
        LivingEntity self = (LivingEntity)(Object)this;
        if(!self.getWorld().isClient && effect.getEffectType().value() instanceof BCStatusEffect bcEffect){
            bcEffect.onAppliedToEntity(self, effect);
        }
    }

    /** Server-side hook for BCStatusEffect#onRemovedFromEntity. */
    @Inject(at = @At("TAIL"), method = "onStatusEffectRemoved")
    public void battlecards$onStatusEffectRemoved(StatusEffectInstance effect, CallbackInfo ci) {
        LivingEntity self = (LivingEntity)(Object)this;
        if(!self.getWorld().isClient && effect.getEffectType().value() instanceof BCStatusEffect bcEffect){
            bcEffect.onRemovedFromEntity(self, effect);
        }
    }
}
