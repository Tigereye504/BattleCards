package net.tigereye.mods.battlecards.CardEffects.blockEffects;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.Networking.MiningJumpstartPayload;

/**
 * Converts between BlockMiningProgress and vanilla player mining (called from ServerPlayerInteractionManagerMixin).
 * <p>
 * Both are compared as a fraction of a full break: BlockMiningProgress stores progress out of hardness * 30,
 * vanilla stores ticks spent mining, each worth calcBlockBreakingDelta of a break.
 */
public class VanillaMiningCompat {

    /** Leftover progress from a player can't finish a block on its own; it always needs one more hit. */
    private static final float MAX_RETAINED_FRACTION = 0.99f;

    public static void register() {
        PayloadTypeRegistry.playS2C().register(MiningJumpstartPayload.ID, MiningJumpstartPayload.CODEC);
    }

    /**
     * A player just started mining pos. If the block has recorded progress, clear it and convert it into vanilla mining ticks.
     * @return how many ticks to move the player's mining start time back by (0 for none)
     */
    public static int jumpstart(ServerWorld world, ServerPlayerEntity player, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        float stored = BlockMiningProgress.getProgress(world, pos, state);
        float required = state.getHardness(world, pos) * BlockMiningProgress.PROGRESS_PER_HARDNESS;
        float delta = state.calcBlockBreakingDelta(player, world, pos);
        if (stored <= 0 || required <= 0 || delta <= 0) {
            return 0;
        }
        BlockMiningProgress.clear(world, pos);

        // Vanilla progress moves in whole ticks, so round to the nearest one and tell the client exactly what was credited.
        float fraction = Math.min(stored / required, 1);
        int ticks = Math.round(fraction / delta);
        if (ticks > 0 && ServerPlayNetworking.canSend(player, MiningJumpstartPayload.ID)) {
            ServerPlayNetworking.send(player, new MiningJumpstartPayload(pos, ticks * delta));
        }
        return ticks;
    }

    /**
     * A player stopped mining pos before it broke, after ticksMined ticks (vanilla's tickCounter - startMiningTime).
     * If RETAIN_VANILLA_MINING_PROGRESS is on, leave that progress behind for later hits.
     */
    public static void retain(ServerWorld world, ServerPlayerEntity player, BlockPos pos, int ticksMined) {
        if (!Battlecards.CONFIG.RETAIN_VANILLA_MINING_PROGRESS) {
            return;
        }
        BlockState state = world.getBlockState(pos);
        if (state.isAir()) {
            return;
        }
        float hardness = state.getHardness(world, pos);
        float required = hardness * BlockMiningProgress.PROGRESS_PER_HARDNESS;
        if (required <= 0) {
            return;
        }
        // same formula vanilla uses for the player's progress (ServerPlayerInteractionManager.continueMining)
        float fraction = state.calcBlockBreakingDelta(player, world, pos) * (ticksMined + 1);
        if (fraction <= 0) {
            return;
        }
        // add to anything card effects did to the block while the player was mining it
        float progress = BlockMiningProgress.getProgress(world, pos, state) + fraction * required;
        BlockMiningProgress.setProgress(world, pos, state, hardness, required, Math.min(progress, required * MAX_RETAINED_FRACTION));
    }
}
