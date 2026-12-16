package net.tigereye.mods.battlecards.Mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.ArmadilloEntity;
import net.minecraft.registry.tag.TagKey;
import net.tigereye.mods.battlecards.StatusEffects.Undeath;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ArmadilloEntity.class)
public abstract class ArmadilloEntityMixin {
    /** Undeath: armadillos roll up when the entity comes near, as they do for undead mobs. */
    @WrapOperation(method = "isEntityThreatening",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityType;isIn(Lnet/minecraft/registry/tag/TagKey;)Z"))
    private boolean battlecards$undeathIsThreatening(EntityType<?> type, TagKey<EntityType<?>> tag, Operation<Boolean> original,
                                                    LivingEntity entity) {
        return original.call(type, tag) || Undeath.grantsTag(entity, tag);
    }
}
