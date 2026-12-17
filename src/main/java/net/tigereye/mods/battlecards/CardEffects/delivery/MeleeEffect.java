package net.tigereye.mods.battlecards.CardEffects.delivery;

import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import com.google.gson.JsonElement;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.RaycastContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.CardEffects.context.CardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.RetainCardEffect;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardEffect;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardTooltipNester;
import net.tigereye.mods.battlecards.CardEffects.scalar.ConstantScalarEffect;
import net.tigereye.mods.battlecards.CardEffects.scalar.CardScalar;
import net.tigereye.mods.battlecards.CardEffects.json.CardEffectSerializer;
import net.tigereye.mods.battlecards.Cards.Json.CardSerializer;

import java.util.ArrayList;
import java.util.List;

public class MeleeEffect implements CardEffect, CardTooltipNester {

    List<CardEffect> onEntityHitEffects = new ArrayList<>();
    List<CardEffect> onMissEffects = new ArrayList<>();
    private static final double DEFAULT_REACH = 3.0;
    private static final float DEFAULT_MAX_ANGLE = 15;

    /** null = use the user's default reach (see getDefaultReach). */
    CardScalar reach = null;
    CardScalar maxAngle = new ConstantScalarEffect(DEFAULT_MAX_ANGLE);
    boolean isSweep = true;
    boolean retainOnMiss = false;

    public void addEffectOnEntityHit(CardEffect effect){
        onEntityHitEffects.add(effect);
    }
    public void addEffectsOnEntityHit(List<CardEffect> effects){
        onEntityHitEffects.addAll(effects);
    }
    public void addEffectsOnMiss(List<CardEffect> effects){
        onMissEffects.addAll(effects);
    }

    @Override
    public void apply(PersistentCardEffectContext pContext, CardEffectContext context) {
        Entity user = pContext.user;
        double reach = this.reach != null ? this.reach.getValue(pContext, context) : getDefaultReach(user);
        double maxAngle = this.maxAngle.getValue(pContext, context);
        if (user instanceof PlayerEntity pEntity) {
            pEntity.swingHand(pEntity.getActiveHand());
        }

        List<Entity> targets = new ArrayList<>();
        Entity primary = findPrimaryTarget(user, reach, maxAngle);
        if (primary != null) {
            targets.add(primary);
            if (isSweep) {
                targets.addAll(findSweepTargets(user, primary, reach));
            }
        }

        if (!targets.isEmpty()) {
            for (Entity target : targets) {
                CardEffectContext onHitContext = new CardEffectContext();
                onHitContext.target = target;
                for (CardEffect effect : onEntityHitEffects) {
                    effect.apply(pContext, onHitContext);
                }
            }
        }
        else {
            if (retainOnMiss) {
                new RetainCardEffect().apply(pContext, context);
            }
            if (!onMissEffects.isEmpty()) {
                CardEffectContext onMissContext = new CardEffectContext();
                onMissContext.target = user;
                for (CardEffect effect : onMissEffects) {
                    effect.apply(pContext, onMissContext);
                }
            }
        }
    }

    /** Players use their entity interaction range attribute (3.0 base), everything else uses vanilla's 3.0. */
    private static double getDefaultReach(Entity user) {
        if (user instanceof PlayerEntity player) {
            return player.getEntityInteractionRange();
        }
        return DEFAULT_REACH;
    }

    /** Mirrors the target filters of GameRenderer.findCrosshairTarget and ServerPlayNetworkHandler.onPlayerInteractEntity. */
    private static boolean isMeleeTargetable(Entity user, Entity entity) {
        return entity != user
                && entity.isAlive()
                && !entity.isSpectator()
                && entity.canHit()
                && entity.isAttackable()
                && !(entity instanceof ItemEntity)
                && !(entity instanceof ExperienceOrbEntity)
                && !(entity instanceof PersistentProjectileEntity projectile && !projectile.isAttackable());
    }

    /**
     * Vanilla crosshair targeting (GameRenderer.findCrosshairTarget): blocks cap the ray, then the nearest
     * entity hitbox (expanded by its targeting margin) along the look ray wins.
     * If the ray misses, fall back to a small aim-assist cone, choosing the entity closest to the crosshair.
     */
    private static Entity findPrimaryTarget(Entity user, double reach, double maxAngle) {
        World world = user.getWorld();
        Vec3d eye = user.getEyePos();
        Vec3d look = user.getRotationVec(1.0f);

        HitResult blockHit = user.raycast(reach, 1.0f, false);
        double maxDistance = blockHit.getType() == HitResult.Type.MISS
                ? reach
                : Math.sqrt(blockHit.getPos().squaredDistanceTo(eye));

        Vec3d rayEnd = eye.add(look.multiply(maxDistance));
        Box searchBox = user.getBoundingBox().stretch(look.multiply(maxDistance)).expand(1.0);
        EntityHitResult entityHit = ProjectileUtil.raycast(user, eye, rayEnd, searchBox,
                entity -> isMeleeTargetable(user, entity), maxDistance * maxDistance);
        if (entityHit != null) {
            return entityHit.getEntity();
        }

        if (maxAngle <= 0) {
            return null;
        }
        Entity best = null;
        double bestCos = Math.cos(Math.toRadians(maxAngle));
        double reachSq = reach * reach;
        for (Entity candidate : world.getOtherEntities(user, user.getBoundingBox().expand(reach),
                entity -> isMeleeTargetable(user, entity))) {
            Box hitbox = candidate.getBoundingBox().expand(candidate.getTargetingMargin());
            if (hitbox.squaredMagnitude(eye) > reachSq) {
                continue;
            }
            Vec3d aimPoint = closestPointOnBoxToRay(hitbox, eye, look);
            Vec3d toAim = aimPoint.subtract(eye);
            if (toAim.lengthSquared() < 1.0E-7) {
                return candidate; // eye is inside the hitbox
            }
            double cos = toAim.normalize().dotProduct(look);
            if (cos >= bestCos && hasLineOfSight(user, eye, aimPoint)) {
                bestCos = cos;
                best = candidate;
            }
        }
        return best;
    }

    /** Approximates the point of the box nearest the look ray: project the box center onto the ray, then clamp into the box. */
    private static Vec3d closestPointOnBoxToRay(Box box, Vec3d origin, Vec3d direction) {
        Vec3d center = box.getCenter();
        double t = Math.max(0, center.subtract(origin).dotProduct(direction));
        Vec3d onRay = origin.add(direction.multiply(t));
        return new Vec3d(
                MathHelper.clamp(onRay.x, box.minX, box.maxX),
                MathHelper.clamp(onRay.y, box.minY, box.maxY),
                MathHelper.clamp(onRay.z, box.minZ, box.maxZ));
    }

    private static boolean hasLineOfSight(Entity user, Vec3d from, Vec3d to) {
        return user.getWorld().raycast(new RaycastContext(from, to,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, user))
                .getType() == HitResult.Type.MISS;
    }

    /**
     * Vanilla sweep (PlayerEntity.attack): living entities within the primary target's box expanded by
     * (1, 0.25, 1), excluding teammates and marker armor stands, within 3 blocks of the attacker
     * (or the card's reach, if larger).
     */
    private static List<Entity> findSweepTargets(Entity user, Entity primary, double reach) {
        double radius = Math.max(DEFAULT_REACH, reach);
        double radiusSq = radius * radius;
        List<Entity> output = new ArrayList<>();
        for (LivingEntity entity : user.getWorld().getNonSpectatingEntities(LivingEntity.class,
                primary.getBoundingBox().expand(1.0, 0.25, 1.0))) {
            if (entity != user
                    && entity != primary
                    && !user.isTeammate(entity)
                    && !(entity instanceof ArmorStandEntity armorStand && armorStand.isMarker())
                    && user.squaredDistanceTo(entity) < radiusSq
                    && isMeleeTargetable(user, entity)) {
                output.add(entity);
            }
        }
        return output;
    }

    public void appendNestedTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType, int depth) {
        tooltip.add(Text.literal(" ".repeat(depth)).append(
                Text.translatable("card.battlecards.tooltip.melee")));
        if(!onEntityHitEffects.isEmpty()){
            tooltip.add(Text.literal(" ".repeat(depth)).append(
                    Text.translatable("card.battlecards.tooltip.on_hit")));
            for(CardEffect effect : onEntityHitEffects){
                if(effect instanceof CardTooltipNester nester){
                    nester.appendNestedTooltip(context, tooltip, tooltipType, depth+1);
                }
            }
        }
    }

    public static class Serializer implements CardEffectSerializer {
        @Override
        public MeleeEffect readFromJson(Identifier id, JsonElement entry) {
            MeleeEffect output = new MeleeEffect();
            output.reach = CardSerializer.readOrDefaultScalar(id,"reach",entry, null);
            output.maxAngle = CardSerializer.readOrDefaultScalar(id,"maxAngle",entry,DEFAULT_MAX_ANGLE);
            output.isSweep = CardSerializer.readOrDefaultBoolean(id,"isSweep",entry,true);
            output.retainOnMiss = CardSerializer.readOrDefaultBoolean(id,"retainOnMiss",entry,false);
            output.addEffectsOnEntityHit(CardSerializer.readCardEffects(id, "onHit",entry));
            output.addEffectsOnMiss(CardSerializer.readCardEffects(id, "onMiss",entry));
            return output;
        }
    }
}
