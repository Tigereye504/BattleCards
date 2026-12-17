package net.tigereye.mods.battlecards.Mixin;

import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.tigereye.mods.battlecards.CardEffects.blockEffects.VanillaMiningCompat;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Links vanilla player mining with BlockMiningProgress (see VanillaMiningCompat).
 * <p>
 * The mining state is snapshotted when a block breaking action arrives and compared once vanilla has handled it,
 * so we only react to what vanilla actually did (it ignores actions that are out of reach, restricted, etc).
 */
@Mixin(ServerPlayerInteractionManager.class)
public abstract class ServerPlayerInteractionManagerMixin {
    @Shadow protected ServerWorld world;
    @Shadow @Final protected ServerPlayerEntity player;
    @Shadow private boolean mining;
    @Shadow private int startMiningTime;
    @Shadow private BlockPos miningPos;
    @Shadow private int tickCounter;

    @Unique private boolean battlecards$wasMining;
    @Unique private BlockPos battlecards$prevMiningPos;
    @Unique private int battlecards$prevStartMiningTime;

    @Inject(method = "processBlockBreakingAction", at = @At("HEAD"))
    private void battlecards$snapshotMining(BlockPos pos, PlayerActionC2SPacket.Action action, Direction direction,
                                            int worldHeight, int sequence, CallbackInfo ci) {
        battlecards$wasMining = mining;
        battlecards$prevMiningPos = miningPos;
        battlecards$prevStartMiningTime = startMiningTime;
    }

    @Inject(method = "processBlockBreakingAction", at = @At("RETURN"))
    private void battlecards$linkMiningProgress(BlockPos pos, PlayerActionC2SPacket.Action action, Direction direction,
                                                int worldHeight, int sequence, CallbackInfo ci) {
        // Stopped mining a block without finishing it: an abort, or starting on another block.
        // STOP_DESTROY_BLOCK is excluded: it either breaks the block or vanilla keeps mining it server-side (failedToMine).
        if (battlecards$wasMining && action != PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK
                && (!mining || !miningPos.equals(battlecards$prevMiningPos) || startMiningTime != battlecards$prevStartMiningTime)) {
            VanillaMiningCompat.retain(world, player, battlecards$prevMiningPos, tickCounter - battlecards$prevStartMiningTime);
        }

        // Just started mining this block: pick up any recorded progress by backdating the start time.
        if (action == PlayerActionC2SPacket.Action.START_DESTROY_BLOCK && mining
                && miningPos.equals(pos) && startMiningTime == tickCounter) {
            startMiningTime -= VanillaMiningCompat.jumpstart(world, player, pos);
        }
    }
}
