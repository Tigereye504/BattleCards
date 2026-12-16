package net.tigereye.mods.battlecards.Mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.predicate.entity.EntityPredicate;
import net.minecraft.predicate.entity.EntityTypePredicate;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.tigereye.mods.battlecards.StatusEffects.Undeath;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityPredicate.class)
public abstract class EntityPredicateMixin {
    /** Undeath: entity predicates on #undead or #sensitive_to_smite (e.g. Smite's bonus damage) match. */
    @WrapOperation(method = "test(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/entity/Entity;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/predicate/entity/EntityTypePredicate;matches(Lnet/minecraft/entity/EntityType;)Z"))
    private boolean battlecards$undeathMatchesUndeadTypes(EntityTypePredicate predicate, EntityType<?> type, Operation<Boolean> original,
                                                         ServerWorld world, @Nullable Vec3d pos, @Nullable Entity entity) {
        if (original.call(predicate, type)) {
            return true;
        }
        return predicate.types().getTagKey().map(tag -> Undeath.grantsTag(entity, tag)).orElse(false);
    }
}
