package net.tigereye.mods.battlecards.PrebuiltDecks;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.item.ItemStack;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.Networking.SyncedJsonManager;
import net.tigereye.mods.battlecards.BoosterPacks.DropRateData;

import java.util.*;

public class PrebuiltDeckManager implements SimpleSynchronousResourceReloadListener, SyncedJsonManager {

    private static final String RESOURCE_LOCATION = "battlecard_prebuilt";
    public static PrebuiltDeckManager INSTANCE = new PrebuiltDeckManager();
    /** The json files the definitions below were built from, kept to send to clients. */
    private Map<Identifier, String> loadedJson = new LinkedHashMap<>();
    private final PrebuiltDeckSerializer SERIALIZER = new PrebuiltDeckSerializer();
    //the first String is the loot table that drops the booster pack, the list is the booster packs it can drop
    //The String would be an Identifier, but Maps don't properly compare them.
    public static Map<String, List<DropRateData>> lootTableInjections = new HashMap<>();
    //The String would be an Identifier, but Maps don't properly compare them.
    public static Map<String, ItemStack> prebuiltDecks = new HashMap<>();

    @Override
    public Identifier getFabricId() {
        return Identifier.of(Battlecards.MODID, RESOURCE_LOCATION);
    }

    @Override
    public void reload(ResourceManager manager) {
        apply(SyncedJsonManager.readJson(manager, RESOURCE_LOCATION));
    }

    @Override
    public Map<Identifier, String> getLoadedJson() {
        return loadedJson;
    }

    @Override
    public void apply(Map<Identifier, String> json) {
        loadedJson = json;
        lootTableInjections.clear();
        prebuiltDecks.clear();
        Battlecards.LOGGER.info("Loading decks.");
        json.forEach((id, text) -> {
            try {
                PrebuiltDeckData prebuiltDeckData = SERIALIZER.read(id,new Gson().fromJson(text, PrebuiltDeckJsonFormat.class));
                prebuiltDecks.put(prebuiltDeckData.id,prebuiltDeckData.deck);
                prebuiltDeckData.sourceLootTables.forEach((sourceID, dropRates) -> {
                    List<DropRateData> deckList = lootTableInjections.getOrDefault(sourceID, new ArrayList<>());
                    deckList.add(dropRates);
                    lootTableInjections.put(sourceID, deckList);
                });

            } catch(Exception e) {
                Battlecards.LOGGER.error("Error occurred while loading resource json " + id.toString(), e);
            }
        });
        Battlecards.LOGGER.info("Loaded "+ prebuiltDecks.size()+" prebuilt decks.");
    }

}
