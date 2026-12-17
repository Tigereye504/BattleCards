package net.tigereye.mods.battlecards.CardEffects.blockEffects;

import com.google.gson.JsonElement;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.OperatorBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.network.packet.s2c.play.WorldEventS2CPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;
import net.minecraft.world.WorldEvents;
import net.tigereye.mods.battlecards.CardEffects.context.CardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardEffect;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardTooltipNester;
import net.tigereye.mods.battlecards.CardEffects.json.CardEffectSerializer;
import net.tigereye.mods.battlecards.CardEffects.scalar.CardScalar;
import net.tigereye.mods.battlecards.CardEffects.scalar.ConstantScalarEffect;
import net.tigereye.mods.battlecards.Cards.Json.CardSerializer;

import java.util.ArrayList;
import java.util.List;

/**
 * Attempts to break the block at context.blockPos as though mined by a tool that is always the correct
 * type for the block, then drops its items.
 * <p>
 * tier: 0 = wood/gold, 1 = stone, 2 = iron, 3+ = diamond/netherite (vanilla needs_*_tool tags).
 * If the tier is too low for a block that requires a tool, nothing drops and strength is reduced by 85%.
 * strength: added to the block's mining progress (see BlockMiningProgress); the block breaks once the total
 * reaches hardness * 30. The hit that finishes the block decides drops, tier and break credit.
 * Blocks with negative hardness (bedrock, barriers) never break.
 * <p>
 * Players go through vanilla's protection checks (spawn protection, adventure mode, operator blocks)
 * and Fabric's PlayerBlockBreakEvents; other users require the mobGriefing gamerule.
 */
public class MineBlockEffect implements CardEffect, CardTooltipNester {

    private static final float HARDNESS_MULTIPLIER = BlockMiningProgress.PROGRESS_PER_HARDNESS;
    private static final float UNSUITABLE_TOOL_MULTIPLIER = 0.3f;

    CardScalar tier = new ConstantScalarEffect(0);
    CardScalar strength = new ConstantScalarEffect(50);
    boolean silkTouch = false;
    CardScalar fortune = new ConstantScalarEffect(0);
    List<CardEffect> onBlockBreakEffects = new ArrayList<>();

    public void addEffectsOnBlockBreak(List<CardEffect> effects) {
        onBlockBreakEffects.addAll(effects);
    }

    @Override
    public void apply(PersistentCardEffectContext pContext, CardEffectContext context) {
        Entity user = pContext.user;
        BlockPos pos = context.blockPos;
        if (pos == null || user == null || !(user.getWorld() instanceof ServerWorld world)) {
            return;
        }
        BlockState state = world.getBlockState(pos);
        if (state.isAir()) {
            return;
        }
        float hardness = state.getHardness(world, pos);
        if (hardness < 0) {
            return;
        }

        boolean canHarvest = !state.isToolRequired() || isTierSufficient(state, (int) Math.floor(tier.getValue(pContext, context)));
        float effectiveStrength = strength.getValue(pContext, context) * (canHarvest ? 1 : UNSUITABLE_TOOL_MULTIPLIER);
        if (effectiveStrength <= 0 || !canModify(world, user, pos, state)) {
            return;
        }

        // Add to any progress left by earlier hits; if it still isn't enough, record it and wait for more.
        float required = hardness * HARDNESS_MULTIPLIER;
        float progress = BlockMiningProgress.getProgress(world, pos, state) + effectiveStrength;
        if (progress < required) {
            BlockMiningProgress.setProgress(world, pos, state, hardness, required, progress);
            return;
        }
        // The finishing hit decides drops and break credit. If the break is then cancelled, the progress is lost.
        BlockMiningProgress.clear(world, pos);

        ItemStack tool = createTool(world, (int) Math.floor(fortune.getValue(pContext, context)));
        boolean broken = user instanceof ServerPlayerEntity player
                ? breakAsPlayer(world, player, pos, state, canHarvest, tool)
                : breakAsNonPlayer(world, user, pos, state, canHarvest, tool);
        if (broken) {
            for (CardEffect effect : onBlockBreakEffects) {
                CardEffectContext newContext = context.clone();
                effect.apply(pContext, newContext);
            }
        }
    }

    private static boolean isTierSufficient(BlockState state, int tier) {
        if (state.isIn(BlockTags.NEEDS_DIAMOND_TOOL)) return tier >= 3;
        if (state.isIn(BlockTags.NEEDS_IRON_TOOL)) return tier >= 2;
        if (state.isIn(BlockTags.NEEDS_STONE_TOOL)) return tier >= 1;
        return true;
    }

    /** A stand-in tool used for loot table evaluation, carrying any Silk Touch/Fortune enchantments. */
    private ItemStack createTool(ServerWorld world, int fortuneLevel) {
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        if (silkTouch) {
            addEnchantment(world, tool, Enchantments.SILK_TOUCH, 1);
        }
        if (fortuneLevel > 0) {
            addEnchantment(world, tool, Enchantments.FORTUNE, fortuneLevel);
        }
        return tool;
    }

    private static void addEnchantment(ServerWorld world, ItemStack tool, RegistryKey<Enchantment> key, int level) {
        world.getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(key)
                .ifPresent(entry -> tool.addEnchantment(entry, level));
    }

    /**
     * Protection checks that apply before any progress is made: operator blocks, spawn protection and adventure mode
     * for players, the mobGriefing gamerule for everything else. Claim mods using PlayerBlockBreakEvents only get
     * their say when the block would actually break.
     */
    private static boolean canModify(ServerWorld world, Entity user, BlockPos pos, BlockState state) {
        if (user instanceof ServerPlayerEntity player) {
            if (state.getBlock() instanceof OperatorBlock && !player.isCreativeLevelTwoOp()) {
                return false;
            }
            return world.canPlayerModifyAt(player, pos)
                    && !player.isBlockBreakingRestricted(world, pos, player.interactionManager.getGameMode());
        }
        return world.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING);
    }

    /** Mirrors ServerPlayerInteractionManager.tryBreakBlock, using our stand-in tool instead of the held item.
       @return true if the block was removed. */
    private static boolean breakAsPlayer(ServerWorld world, ServerPlayerEntity player, BlockPos pos, BlockState state, boolean canHarvest, ItemStack tool) {
        Block block = state.getBlock();
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(world, player, pos, state, blockEntity)) {
            PlayerBlockBreakEvents.CANCELED.invoker().onBlockBreakCanceled(world, player, pos, state, blockEntity);
            return false;
        }

        // onBreak sends break particles/sound to everyone except the player, since vanilla assumes the client
        // already predicted them. The player didn't mine this themselves, so send it to them too.
        player.networkHandler.sendPacket(new WorldEventS2CPacket(WorldEvents.BLOCK_BROKEN, pos, Block.getRawIdFromState(state), false));
        BlockState brokenState = block.onBreak(world, pos, state, player);
        boolean removed = world.removeBlock(pos, false);
        if (!removed) {
            return false;
        }
        block.onBroken(world, pos, brokenState);
        if (!player.isCreative() && canHarvest) {
            block.afterBreak(world, player, pos, brokenState, blockEntity, tool);
        }
        PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(world, player, pos, state, blockEntity);
        return true;
    }

    /** @return true if the block was removed. */
    private static boolean breakAsNonPlayer(ServerWorld world, Entity user, BlockPos pos, BlockState state, boolean canHarvest, ItemStack tool) {
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (!world.breakBlock(pos, false, user)) {
            return false;
        }
        if (canHarvest) {
            Block.dropStacks(state, world, pos, blockEntity, user, tool);
        }
        return true;
    }

    @Override
    public void appendNestedTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType, int depth) {
        MutableText line = Text.literal(" ".repeat(depth)).append(
                Text.translatable("card.battlecards.tooltip.mine_block",
                        tier.appendInlineTooltip(context, tooltip, tooltipType).getString(),
                        strength.appendInlineTooltip(context, tooltip, tooltipType).getString()));
        if (silkTouch) {
            line.append(" ").append(Text.translatable("card.battlecards.tooltip.mine_block.silk_touch"));
        }
        if (!(fortune instanceof ConstantScalarEffect) || fortune.getValue(null, null) > 0) {
            line.append(" ").append(Text.translatable("card.battlecards.tooltip.mine_block.fortune",
                    fortune.appendInlineTooltip(context, tooltip, tooltipType).getString()));
        }
        tooltip.add(line);
        if (!onBlockBreakEffects.isEmpty()) {
            tooltip.add(Text.literal(" ".repeat(depth)).append(
                    Text.translatable("card.battlecards.tooltip.mine_block.on_break")));
            for (CardEffect effect : onBlockBreakEffects) {
                if (effect instanceof CardTooltipNester nester) {
                    nester.appendNestedTooltip(context, tooltip, tooltipType, depth + 1);
                }
            }
        }
    }

    public static class Serializer implements CardEffectSerializer {
        @Override
        public MineBlockEffect readFromJson(Identifier id, JsonElement entry) {
            MineBlockEffect output = new MineBlockEffect();
            output.tier = CardSerializer.readOrDefaultScalar(id, "tier", entry, 0);
            output.strength = CardSerializer.readOrDefaultScalar(id, "strength", entry, 50);
            output.silkTouch = CardSerializer.readOrDefaultBoolean(id, "silkTouch", entry, false);
            output.fortune = CardSerializer.readOrDefaultScalar(id, "fortune", entry, 0);
            output.addEffectsOnBlockBreak(CardSerializer.readCardEffects(id, "onBreak", entry));
            return output;
        }
    }
}
