package net.tigereye.mods.battlecards.CardEffects.blockEffects;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.tigereye.mods.battlecards.Battlecards;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Tracks partial mining progress from mine_block effects, so several hits can break a block too hard for any one.
 * <p>
 * Progress is kept in memory only (lost on restart, like vanilla mining). It is held for
 * MINING_PROGRESS_RETENTION_TICKS after the last hit, then fades by
 * MINING_PROGRESS_DECAY_PER_HARDNESS_PER_TICK * hardness each tick. If the block at the position changes in any way,
 * its progress resets. Partially mined blocks show vanilla's crack overlay in proportion to their progress.
 */
public class BlockMiningProgress {

    /** Mining progress needed per point of hardness; matches the strength scale of mine_block. */
    public static final float PROGRESS_PER_HARDNESS = 30;
    /** The client drops crack overlays that haven't been updated in 400 ticks, so refresh well before that. */
    private static final int CRACK_REFRESH_TICKS = 200;
    private static final int NO_CRACK = -1;

    private static final Map<ServerWorld, Map<BlockPos, Entry>> PROGRESS = new HashMap<>();
    /** Crack overlays are keyed by a "breaker" entity id; count up from MIN_VALUE so we never collide with real entities. */
    private static int nextCrackId = Integer.MIN_VALUE;

    private static class Entry {
        final BlockState state;
        final float required;
        final float decayPerTick;
        final int crackId = nextCrackId++;
        float progress;
        long lastHitTick;
        int crackStage = NO_CRACK;
        long lastCrackSendTick;

        Entry(BlockState state, float hardness, float required) {
            this.state = state;
            this.required = required;
            this.decayPerTick = hardness * Battlecards.CONFIG.MINING_PROGRESS_DECAY_PER_HARDNESS_PER_TICK;
        }
    }

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(BlockMiningProgress::tick);
        ServerWorldEvents.UNLOAD.register((server, world) -> PROGRESS.remove(world));
    }

    /** @return the stored progress at pos, or 0 if there is none or the block has changed since. */
    public static float getProgress(ServerWorld world, BlockPos pos, BlockState state) {
        Map<BlockPos, Entry> worldProgress = PROGRESS.get(world);
        if (worldProgress == null) {
            return 0;
        }
        Entry entry = worldProgress.get(pos);
        if (entry == null) {
            return 0;
        }
        if (entry.state != state) {
            worldProgress.remove(pos);
            clearCrack(world, pos, entry);
            return 0;
        }
        return entry.progress;
    }

    /**
     * Records progress towards breaking the block at pos, refreshing its retention timer.
     * @param required the total progress needed to break the block (hardness * 30)
     */
    public static void setProgress(ServerWorld world, BlockPos pos, BlockState state, float hardness, float required, float progress) {
        Map<BlockPos, Entry> worldProgress = PROGRESS.computeIfAbsent(world, w -> new HashMap<>());
        BlockPos key = pos.toImmutable();
        Entry entry = worldProgress.get(key);
        if (entry == null || entry.state != state) {
            if (entry != null) {
                clearCrack(world, key, entry);
            }
            entry = new Entry(state, hardness, required);
            worldProgress.put(key, entry);
        }
        entry.progress = progress;
        entry.lastHitTick = world.getTime();
        updateCrack(world, key, entry);
    }

    /** Removes any progress (and crack overlay) at pos. */
    public static void clear(ServerWorld world, BlockPos pos) {
        Map<BlockPos, Entry> worldProgress = PROGRESS.get(world);
        if (worldProgress == null) {
            return;
        }
        Entry entry = worldProgress.remove(pos);
        if (entry != null) {
            clearCrack(world, pos, entry);
        }
    }

    private static void tick(ServerWorld world) {
        Map<BlockPos, Entry> worldProgress = PROGRESS.get(world);
        if (worldProgress == null || worldProgress.isEmpty()) {
            return;
        }
        long now = world.getTime();
        int retention = Battlecards.CONFIG.MINING_PROGRESS_RETENTION_TICKS;
        Iterator<Map.Entry<BlockPos, Entry>> iterator = worldProgress.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<BlockPos, Entry> mapEntry = iterator.next();
            BlockPos pos = mapEntry.getKey();
            Entry entry = mapEntry.getValue();

            // don't load chunks just to check on cracks; unloaded progress is simply forgotten
            if (!world.isChunkLoaded(pos) || world.getBlockState(pos) != entry.state) {
                iterator.remove();
                clearCrack(world, pos, entry);
                continue;
            }
            if (now - entry.lastHitTick > retention) {
                entry.progress -= entry.decayPerTick;
                if (entry.progress <= 0) {
                    iterator.remove();
                    clearCrack(world, pos, entry);
                    continue;
                }
            }
            updateCrack(world, pos, entry);
        }
    }

    /** Sends the crack overlay if its stage changed, or if the client would soon forget it. */
    private static void updateCrack(ServerWorld world, BlockPos pos, Entry entry) {
        int stage = entry.required <= 0 ? 9 : Math.clamp((int) (entry.progress / entry.required * 10), 0, 9);
        long now = world.getTime();
        if (stage != entry.crackStage || now - entry.lastCrackSendTick >= CRACK_REFRESH_TICKS) {
            world.setBlockBreakingInfo(entry.crackId, pos, stage);
            entry.crackStage = stage;
            entry.lastCrackSendTick = now;
        }
    }

    private static void clearCrack(ServerWorld world, BlockPos pos, Entry entry) {
        if (entry.crackStage != NO_CRACK) {
            world.setBlockBreakingInfo(entry.crackId, pos, NO_CRACK);
            entry.crackStage = NO_CRACK;
        }
    }
}
