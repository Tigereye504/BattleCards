package net.tigereye.mods.battlecards.client.Models;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.minecraft.client.util.ModelIdentifier;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.tigereye.mods.battlecards.Battlecards;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Loads every model under assets/[namespace]/models/battlecard/ (card, booster pack and sleeve art), and swaps the
 * battlecard, booster pack and sleeve item models for baked models that pick the right art from the stack's components.
 */
public class BattlecardsGeneratedModelLoadingPlugin implements PreparableModelLoadingPlugin<List<Identifier>> {
    public static final ModelIdentifier GENERATED_BATTLECARD_MODEL = ModelIdentifier.ofInventoryVariant(Identifier.of(Battlecards.MODID,"battlecard"));
    public static final ModelIdentifier GENERATED_BOOSTER_PACK_MODEL = ModelIdentifier.ofInventoryVariant(Identifier.of(Battlecards.MODID,"booster_pack"));
    public static final ModelIdentifier GENERATED_SLEEVE_MODEL = ModelIdentifier.ofInventoryVariant(Identifier.of(Battlecards.MODID,"sleeve"));
    public static final String GENERATED_BATTLECARD_MODEL_LOCATION = "models/battlecard";

    public static void register() {
        PreparableModelLoadingPlugin.register(BattlecardsGeneratedModelLoadingPlugin::findGeneratedModels,
                new BattlecardsGeneratedModelLoadingPlugin());
    }

    /** Finds the art models to load, as model ids like battlecards:battlecard/zombie_pack/choke. */
    private static CompletableFuture<List<Identifier>> findGeneratedModels(ResourceManager resourceManager, Executor executor) {
        return CompletableFuture.supplyAsync(() -> resourceManager
                .findResources(GENERATED_BATTLECARD_MODEL_LOCATION, path -> path.getPath().endsWith(".json"))
                .keySet().stream()
                .map(id -> {
                    //strip the leading "models/" and the trailing ".json"
                    String trimmedPath = id.getPath().substring("models/".length(), id.getPath().length() - ".json".length());
                    return Identifier.of(id.getNamespace(), trimmedPath);
                })
                .toList(), executor);
    }

    @Override
    public void onInitializeModelLoader(List<Identifier> generatedModels, ModelLoadingPlugin.Context pluginContext) {
        pluginContext.addModels(generatedModels);
        pluginContext.modifyModelAfterBake().register((original, context) -> {
            ModelIdentifier topLevelId = context.topLevelId();
            if (GENERATED_BATTLECARD_MODEL.equals(topLevelId)) {
                return new GeneratedBattlecardBakedModel();
            }
            if (GENERATED_BOOSTER_PACK_MODEL.equals(topLevelId)) {
                return new GeneratedBoosterPackBakedModel();
            }
            if (GENERATED_SLEEVE_MODEL.equals(topLevelId)) {
                return new GeneratedSleeveBakedModel();
            }
            return original;
        });
    }
}
