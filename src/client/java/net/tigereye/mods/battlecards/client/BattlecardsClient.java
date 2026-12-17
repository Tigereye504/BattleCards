package net.tigereye.mods.battlecards.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.util.Identifier;
import net.tigereye.mods.battlecards.client.Networking.ClientDataSync;
import net.tigereye.mods.battlecards.client.Networking.ClientMiningJumpstart;
import net.tigereye.mods.battlecards.client.Models.BattlecardsGeneratedModelLoadingPlugin;
import net.tigereye.mods.battlecards.client.Projectiles.CardProjectileRenderer;
import net.tigereye.mods.battlecards.client.Render.BCGUI;
import net.tigereye.mods.battlecards.registration.BCComponents;
import net.tigereye.mods.battlecards.registration.BCEntities;
import net.tigereye.mods.battlecards.registration.BCItems;

public class BattlecardsClient implements ClientModInitializer {

    //public static ClientCardManager CLIENT_CARD_MANAGER = new ClientCardManager();

    @Override
    public void onInitializeClient() {
        BattlecardsGeneratedModelLoadingPlugin.register();
        ClientDataSync.register();
        ClientMiningJumpstart.register();
        EntityRendererRegistry.register(BCEntities.CardProjectileEntityType, CardProjectileRenderer::new);
        BCGUI.register();
        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> {
            //item tints are ARGB; a zero alpha would render the layer invisible
            if(tintIndex == 0) {
                return DyedColorComponent.getColor(stack, 0xFFFFFFFF);
            }
            return 0xFFFFFFFF;
        }, BCItems.DECK);
        ModelPredicateProviderRegistry.register(BCItems.DECK, Identifier.of("battlecards","deck_state"), (itemStack, clientWorld, livingEntity, seed) -> {
            if (itemStack.contains(BCComponents.HOTBAR_STORAGE)) {
                return 0.1F; //active
            }
            if (itemStack.contains(BCComponents.DRAW_PILE)) {
                return 0.2F; //paused
            }
            return 0.0F; //inactive
        });
    }
}
