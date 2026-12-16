package net.tigereye.mods.battlecards.Mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.tigereye.mods.battlecards.StatusEffects.BCStatusEffect;
import net.tigereye.mods.battlecards.StatusEffects.Undeath;
import net.tigereye.mods.battlecards.registration.BCStatusEffects;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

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

    /** The last entity that attacked this one; hostile undead mobs keep fighting entities with Undeath that provoked them. */
    @Unique
    private @Nullable UUID battlecards$provokedBy = null;

    @Inject(at = @At("HEAD"), method = "setAttacker")
    public void battlecards$rememberProvoker(@Nullable LivingEntity attacker, CallbackInfo ci) {
        if(attacker != null){
            battlecards$provokedBy = attacker.getUuid();
        }
    }

    /** Undeath: hostile undead mobs don't target the entity unless it attacked them. */
    @Inject(at = @At("HEAD"), method = "canTarget(Lnet/minecraft/entity/LivingEntity;)Z", cancellable = true)
    public void battlecards$undeadIgnoreUndeath(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        boolean provoked = target.getUuid().equals(battlecards$provokedBy);
        if(Undeath.isIgnoredBy((LivingEntity)(Object)this, target, provoked)){
            cir.setReturnValue(false);
        }
    }

    /** Undeath: immune to poison and regeneration. (Vanilla's own undead check here doesn't work in 1.21.1.) */
    @Inject(at = @At("HEAD"), method = "canHaveStatusEffect", cancellable = true)
    public void battlecards$undeathImmunities(StatusEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
        if(this.hasStatusEffect(BCStatusEffects.UNDEATH) && Undeath.isImmuneTo(effect.getEffectType())){
            cir.setReturnValue(false);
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
