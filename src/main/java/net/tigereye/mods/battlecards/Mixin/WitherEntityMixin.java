package net.tigereye.mods.battlecards.Mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.registry.tag.TagKey;
import net.tigereye.mods.battlecards.StatusEffects.Undeath;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WitherEntity.class)
public abstract class WitherEntityMixin {
    /**
     * Undeath: the Wither doesn't target the entity, as it doesn't target undead mobs.
     * method_6873 is the CAN_ATTACK_PREDICATE lambda. The Wither's damage immunity to its friends is left alone,
     * so entities with Undeath can still hurt it.
     */
    @WrapOperation(method = "method_6873",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityType;isIn(Lnet/minecraft/registry/tag/TagKey;)Z"))
    private static boolean battlecards$undeathIsWitherFriend(EntityType<?> type, TagKey<EntityType<?>> tag, Operation<Boolean> original,
                                                            LivingEntity entity) {
        return original.call(type, tag) || Undeath.grantsTag(entity, tag);
    }
}
