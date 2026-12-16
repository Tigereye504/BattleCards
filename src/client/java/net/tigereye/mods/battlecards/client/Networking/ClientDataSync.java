package net.tigereye.mods.battlecards.client.Networking;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemGroups;
import net.minecraft.util.Identifier;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.Networking.DataSync;
import net.tigereye.mods.battlecards.Networking.DataSyncPayload;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Receives the server's card, sleeve, booster pack and prebuilt deck json (see DataSync) and rebuilds the
 * definitions from it once the last chunk arrives.
 */
public class ClientDataSync {
    /** Json received so far in the current sync, one map per manager in DataSync.MANAGERS. */
    private static final List<Map<Identifier, String>> received = new ArrayList<>();

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(DataSyncPayload.ID, (payload, context) -> receive(payload, context.client()));
        // drop a partial sync if the connection ends mid-way, so it can't mix into the next server's data
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(received::clear));
    }

    private static void receive(DataSyncPayload payload, MinecraftClient client) {
        if (payload.manager() < 0 || payload.manager() >= DataSync.MANAGERS.size()) {
            Battlecards.LOGGER.error("Received battlecards data for unknown manager {}", payload.manager());
            return;
        }
        while (received.size() < DataSync.MANAGERS.size()) {
            received.add(new LinkedHashMap<>());
        }
        received.get(payload.manager()).putAll(payload.entries());
        if (!payload.last()) {
            return;
        }

        // In singleplayer (and when hosting over LAN) the client shares the integrated server's managers,
        // which already hold this data; rebuilding them here would race the server thread.
        if (!client.isIntegratedServerRunning()) {
            for (int i = 0; i < DataSync.MANAGERS.size(); i++) {
                DataSync.MANAGERS.get(i).apply(received.get(i));
            }
        }
        received.clear();
        // The creative tab lists every card, sleeve, booster pack and deck; make it rebuild next time it opens.
        ItemGroups.displayContext = null;
    }
}
