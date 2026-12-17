package net.tigereye.mods.battlecards.CardEffects.delivery;

import com.google.gson.JsonElement;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.tigereye.mods.battlecards.CardEffects.RetainCardEffect;
import net.tigereye.mods.battlecards.CardEffects.context.CardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardEffect;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardTooltipNester;
import net.tigereye.mods.battlecards.CardEffects.json.CardEffectSerializer;
import net.tigereye.mods.battlecards.CardEffects.scalar.CardScalar;
import net.tigereye.mods.battlecards.Cards.Json.CardSerializer;

import java.util.ArrayList;
import java.util.List;

/**
 * Applies effects to the block under the user's crosshair, mirroring vanilla's
 * GameRenderer.findCrosshairTarget: an outline raycast against blocks (and fluids, if canTargetFluids),
 * which by default is blocked by any hittable entity standing in front of the block.
 */
public class TargetBlockEffect implements CardEffect, CardTooltipNester {

    private static final double DEFAULT_REACH = 3.0;

    List<CardEffect> onBlockHitEffects = new ArrayList<>();
    /** null = use the user's default reach (see getDefaultReach). */
    CardScalar reach = null;
    boolean targetBlockBehindEntity = false;
    boolean retainOnMiss = false;
    boolean canTargetFluids = false;

    public void addEffectsOnBlockHit(List<CardEffect> effects) {
        onBlockHitEffects.addAll(effects);
    }

    @Override
    public void apply(PersistentCardEffectContext pContext, CardEffectContext context) {
        Entity user = pContext.user;
        double reach = this.reach != null ? this.reach.getValue(pContext, context) : getDefaultReach(user);

        BlockHitResult blockHit = findTargetBlock(user, reach, targetBlockBehindEntity, canTargetFluids);
        if (blockHit != null) {
            CardEffectContext onHitContext = new CardEffectContext();
            onHitContext.blockPos = blockHit.getBlockPos();
            onHitContext.hitResult = blockHit;
            for (CardEffect effect : onBlockHitEffects) {
                effect.apply(pContext, onHitContext);
            }
        }
        else if (retainOnMiss) {
            new RetainCardEffect().apply(pContext, context);
        }
    }

    /** Players use their block interaction range attribute (4.5 survival base), everything else uses 3.0. */
    private static double getDefaultReach(Entity user) {
        if (user instanceof PlayerEntity player) {
            return player.getBlockInteractionRange();
        }
        return DEFAULT_REACH;
    }

    /**
     * @return the targeted block, or null if nothing is in reach or (unless ignoreEntities) an entity is in the way.
     */
    private static BlockHitResult findTargetBlock(Entity user, double reach, boolean ignoreEntities, boolean includeFluids) {
        HitResult hit = user.raycast(reach, 1.0f, includeFluids);
        if (hit.getType() != HitResult.Type.BLOCK || !(hit instanceof BlockHitResult blockHit)) {
            return null;
        }
        if (ignoreEntities) {
            return blockHit;
        }

        // Same entity check vanilla uses for the crosshair: anything hittable closer than the block wins.
        Vec3d eye = user.getEyePos();
        Vec3d look = user.getRotationVec(1.0f);
        double blockDistanceSq = blockHit.getPos().squaredDistanceTo(eye);
        double blockDistance = Math.sqrt(blockDistanceSq);
        Box searchBox = user.getBoundingBox().stretch(look.multiply(blockDistance)).expand(1.0);
        EntityHitResult entityHit = ProjectileUtil.raycast(user, eye, eye.add(look.multiply(blockDistance)), searchBox,
                entity -> !entity.isSpectator() && entity.canHit(), blockDistanceSq);
        if (entityHit != null && entityHit.getPos().squaredDistanceTo(eye) < blockDistanceSq) {
            return null;
        }
        return blockHit;
    }

    @Override
    public void appendNestedTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType, int depth) {
        tooltip.add(Text.literal(" ".repeat(depth)).append(
                Text.translatable("card.battlecards.tooltip.target_block")));
        for (CardEffect effect : onBlockHitEffects) {
            if (effect instanceof CardTooltipNester nester) {
                nester.appendNestedTooltip(context, tooltip, tooltipType, depth + 1);
            }
        }
    }

    public static class Serializer implements CardEffectSerializer {
        @Override
        public TargetBlockEffect readFromJson(Identifier id, JsonElement entry) {
            TargetBlockEffect output = new TargetBlockEffect();
            output.reach = CardSerializer.readOrDefaultScalar(id, "reach", entry, null);
            output.targetBlockBehindEntity = CardSerializer.readOrDefaultBoolean(id, "targetBlockBehindEntity", entry, false);
            output.retainOnMiss = CardSerializer.readOrDefaultBoolean(id, "retainOnMiss", entry, false);
            output.canTargetFluids = CardSerializer.readOrDefaultBoolean(id, "canTargetFluids", entry, false);
            output.addEffectsOnBlockHit(CardSerializer.readCardEffects(id, "onBlockHit", entry));
            return output;
        }
    }
}
