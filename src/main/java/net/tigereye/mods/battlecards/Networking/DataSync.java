package net.tigereye.mods.battlecards.Networking;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.BoosterPacks.Json.BoosterPackManager;
import net.tigereye.mods.battlecards.CardSleeves.Json.SleeveManager;
import net.tigereye.mods.battlecards.Cards.Json.CardManager;
import net.tigereye.mods.battlecards.PrebuiltDecks.PrebuiltDeckManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sends card, sleeve, booster pack and prebuilt deck definitions to clients, on join and after /reload.
 * The client rebuilds them from the json (see ClientDataSync), so dedicated server clients can show
 * card names, tooltips, models and mana costs, and fill the creative tab.
 */
public class DataSync {
    /** The synced managers, in the order the client applies them. Payloads refer to them by index. */
    public static final List<SyncedJsonManager> MANAGERS = List.of(
            CardManager.INSTANCE, SleeveManager.INSTANCE, BoosterPackManager.INSTANCE, PrebuiltDeckManager.INSTANCE);
    /** Longest json file that can be synced, in characters. */
    public static final int MAX_FILE_LENGTH = 262144;
    /**
     * Characters of json per payload. A character is at most 3 bytes of UTF-8, so a full chunk stays well under the
     * 1 MiB limit on custom payloads, even with one maximum-length file in it.
     */
    private static final int CHUNK_LENGTH = 65536;

    public static void register() {
        PayloadTypeRegistry.playS2C().register(DataSyncPayload.ID, DataSyncPayload.CODEC);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendTo(handler.getPlayer()));
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
            if (success) {
                List<DataSyncPayload> payloads = buildPayloads();
                server.getPlayerManager().getPlayerList().forEach(player -> send(player, payloads));
            }
        });
    }

    public static void sendTo(ServerPlayerEntity player) {
        send(player, buildPayloads());
    }

    private static void send(ServerPlayerEntity player, List<DataSyncPayload> payloads) {
        if (ServerPlayNetworking.canSend(player, DataSyncPayload.ID)) {
            payloads.forEach(payload -> ServerPlayNetworking.send(player, payload));
        }
    }

    /**
     * Splits every manager's json into payloads of about CHUNK_LENGTH characters. Every manager gets at least one
     * payload, so the client also learns when a manager is now empty. Only the final payload is marked last.
     */
    private static List<DataSyncPayload> buildPayloads() {
        List<DataSyncPayload> payloads = new ArrayList<>();
        for (int i = 0; i < MANAGERS.size(); i++) {
            Map<Identifier, String> chunk = new LinkedHashMap<>();
            int chunkLength = 0;
            for (Map.Entry<Identifier, String> file : MANAGERS.get(i).getLoadedJson().entrySet()) {
                int length = file.getValue().length();
                if (length > MAX_FILE_LENGTH) {
                    Battlecards.LOGGER.error("{} is too long to send to clients ({} characters, max {})",
                            file.getKey(), length, MAX_FILE_LENGTH);
                    continue;
                }
                if (!chunk.isEmpty() && chunkLength + length > CHUNK_LENGTH) {
                    payloads.add(new DataSyncPayload(i, chunk, false));
                    chunk = new LinkedHashMap<>();
                    chunkLength = 0;
                }
                chunk.put(file.getKey(), file.getValue());
                chunkLength += length;
            }
            payloads.add(new DataSyncPayload(i, chunk, false));
        }
        DataSyncPayload finalPayload = payloads.remove(payloads.size() - 1);
        payloads.add(new DataSyncPayload(finalPayload.manager(), finalPayload.entries(), true));
        return payloads;
    }
}
