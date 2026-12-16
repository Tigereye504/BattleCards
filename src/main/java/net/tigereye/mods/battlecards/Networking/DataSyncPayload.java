package net.tigereye.mods.battlecards.Networking;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.tigereye.mods.battlecards.Battlecards;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One chunk of the server's card, sleeve, booster pack and prebuilt deck json.
 *
 * @param manager index into {@link DataSync#MANAGERS} of the manager these files belong to
 * @param entries json files by file id
 * @param last    true on the final chunk of a sync, telling the client to apply everything it received
 */
public record DataSyncPayload(int manager, Map<Identifier, String> entries, boolean last) implements CustomPayload {
    public static final CustomPayload.Id<DataSyncPayload> ID = new CustomPayload.Id<>(Identifier.of(Battlecards.MODID, "data_sync"));
    public static final PacketCodec<ByteBuf, DataSyncPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, DataSyncPayload::manager,
            PacketCodecs.<ByteBuf, Identifier, String, Map<Identifier, String>>map(
                    LinkedHashMap::new, Identifier.PACKET_CODEC, PacketCodecs.string(DataSync.MAX_FILE_LENGTH)),
            DataSyncPayload::entries,
            PacketCodecs.BOOL, DataSyncPayload::last,
            DataSyncPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
