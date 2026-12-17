package net.tigereye.mods.battlecards.Networking;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.tigereye.mods.battlecards.Battlecards;

/**
 * Tells the client that the block it just started mining already had progress on it (see VanillaMiningCompat),
 * so it can add that to its own mining progress and stay in step with the server.
 *
 * @param pos      the block being mined
 * @param progress breaking progress to add, as a fraction of a full break (0-1)
 */
public record MiningJumpstartPayload(BlockPos pos, float progress) implements CustomPayload {
    public static final CustomPayload.Id<MiningJumpstartPayload> ID = new CustomPayload.Id<>(Identifier.of(Battlecards.MODID, "mining_jumpstart"));
    public static final PacketCodec<ByteBuf, MiningJumpstartPayload> CODEC = PacketCodec.tuple(
            BlockPos.PACKET_CODEC, MiningJumpstartPayload::pos,
            PacketCodecs.FLOAT, MiningJumpstartPayload::progress,
            MiningJumpstartPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
