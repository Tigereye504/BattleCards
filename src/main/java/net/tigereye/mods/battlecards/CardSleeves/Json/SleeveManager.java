package net.tigereye.mods.battlecards.CardSleeves.Json;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.item.ItemStack;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.Networking.SyncedJsonManager;
import net.tigereye.mods.battlecards.CardSleeves.CardSleeve;
import net.tigereye.mods.battlecards.CardSleeves.GeneratedCardSleeve;
import net.tigereye.mods.battlecards.registration.BCComponents;
import net.tigereye.mods.battlecards.registration.BCItems;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SleeveManager implements SimpleSynchronousResourceReloadListener, SyncedJsonManager {
    private static final GeneratedCardSleeve BLANK_CARD_SLEEVE = new GeneratedCardSleeve();
    private static final String RESOURCE_LOCATION = "battlecard_sleeve";
    public static SleeveManager INSTANCE = new SleeveManager();
    /** The json files the definitions below were built from, kept to send to clients. */
    private Map<Identifier, String> loadedJson = new LinkedHashMap<>();
    private final SleeveSerializer SERIALIZER = new SleeveSerializer();
    public static Map<Identifier, CardSleeve> GeneratedSleeves = new HashMap<>();
    //sleeves that villagers may offer, keyed by shop tier. Sleeves with a negative tier are never offered.
    public static Map<Integer, List<Identifier>> shopTiers = new HashMap<>();
    public static final Identifier DEFAULT_SHOP_SLEEVE = Identifier.of(Battlecards.MODID, "basic_sleeves/iron");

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
        GeneratedSleeves.clear();
        shopTiers.clear();
        Battlecards.LOGGER.info("Loading sleeves.");
        json.forEach((id, text) -> {
            try {
                SleeveSerializerOutput output = SERIALIZER.read(id,new Gson().fromJson(text, SleeveJsonFormat.class));
                GeneratedSleeves.put(output.id,output.sleeve);
                if(output.shopTier >= 0) {
                    shopTiers.computeIfAbsent(output.shopTier, k -> new ArrayList<>()).add(output.id);
                }
            } catch(Exception e) {
                Battlecards.LOGGER.error("Error occurred while loading resource json " + id.toString(), e);
            }
        });
        //sort so the same random roll picks the same sleeve regardless of load order
        shopTiers.values().forEach(list -> list.sort(Identifier::compareTo));
        Battlecards.LOGGER.info("Loaded "+ GeneratedSleeves.size()+" sleeves.");
    }

    /** Picks a random sleeve of the given shop tier, or the iron sleeve if there are none. */
    public static Identifier getRandomShopSleeve(int tier, Random random){
        List<Identifier> options = shopTiers.get(tier);
        if(options == null || options.isEmpty()){
            return DEFAULT_SHOP_SLEEVE;
        }
        return options.get(random.nextInt(options.size()));
    }

    public static boolean hasEntry(Identifier id){
        return GeneratedSleeves.containsKey(id);
    }

    public static CardSleeve getEntry(Identifier id){
        return GeneratedSleeves.getOrDefault(id,BLANK_CARD_SLEEVE);
    }

    /** Returns the sleeve id stored on a generated sleeve stack, or null if it has none. */
    public static Identifier getSleeveID(ItemStack itemStack) {
        return itemStack.get(BCComponents.SLEEVE_ID);
    }

    public static CardSleeve readSleeve(ItemStack itemStack) {
        Identifier sleeveID = getSleeveID(itemStack);
        if(sleeveID != null && hasEntry(sleeveID)) {
            return getEntry(sleeveID);
        }
        return BLANK_CARD_SLEEVE;
    }

    public static ItemStack generateSleeveItemstack(Identifier id){
        ItemStack stack = new ItemStack(BCItems.CARD_SLEEVE);
        if(id != null) {
            stack.set(BCComponents.SLEEVE_ID, id);
        }
        return stack;
    }

}
