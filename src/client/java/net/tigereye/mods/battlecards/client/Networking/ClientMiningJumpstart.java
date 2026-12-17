package net.tigereye.mods.battlecards.client.Networking;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.tigereye.mods.battlecards.Networking.MiningJumpstartPayload;
import net.tigereye.mods.battlecards.client.Mixin.ClientPlayerInteractionManagerAccessor;

/**
 * Adds the server's jumpstart (see VanillaMiningCompat) to the block the player is mining. If the player has already
 * stopped or moved on by the time it arrives, it is ignored.
 */
public class ClientMiningJumpstart {
    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(MiningJumpstartPayload.ID, (payload, context) -> {
            ClientPlayerInteractionManager interactionManager = context.client().interactionManager;
            if (interactionManager == null || !interactionManager.isBreakingBlock()) {
                return;
            }
            ClientPlayerInteractionManagerAccessor accessor = (ClientPlayerInteractionManagerAccessor) interactionManager;
            if (payload.pos().equals(accessor.battlecards$getCurrentBreakingPos())) {
                accessor.battlecards$setCurrentBreakingProgress(accessor.battlecards$getCurrentBreakingProgress() + payload.progress());
            }
        });
    }
}
