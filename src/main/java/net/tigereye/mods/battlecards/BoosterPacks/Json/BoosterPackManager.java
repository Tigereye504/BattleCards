package net.tigereye.mods.battlecards.BoosterPacks.Json;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.Networking.SyncedJsonManager;
import net.tigereye.mods.battlecards.BoosterPacks.BoosterPackCardList;
import net.tigereye.mods.battlecards.BoosterPacks.DropRateData;
import net.tigereye.mods.battlecards.Cards.Json.CardManager;
import net.tigereye.mods.battlecards.registration.BCComponents;
import net.tigereye.mods.battlecards.registration.BCItems;
import net.tigereye.mods.battlecards.registration.BCStatusEffects;

import java.util.*;

public class BoosterPackManager implements SimpleSynchronousResourceReloadListener, SyncedJsonManager {

    private static final String RESOURCE_LOCATION = "battlecard_booster";
    public static BoosterPackManager INSTANCE = new BoosterPackManager();
    /** The json files the definitions below were built from, kept to send to clients. */
    private Map<Identifier, String> loadedJson = new LinkedHashMap<>();
    private final BoosterPackSerializer SERIALIZER = new BoosterPackSerializer();
    //the first String is the loot table that drops the booster pack, the list is the booster packs it can drop
    //The String would be an Identifier, but Maps don't properly compare them.
    public static Map<String, List<DropRateData>> lootTableInjections = new HashMap<>();
    //The String would be an Identifier, but Maps don't properly compare them.
    public static Map<String, BoosterPackCardList> boosterPackCardList = new HashMap<>();
    public static Map<String, ItemStack> boosterPackScrapValue = new HashMap<>();
    public static Set<Identifier> boosterPacks = new HashSet<>();
    //booster packs that villagers may offer, keyed by shop tier. Packs with a negative tier are never offered.
    public static Map<Integer, List<Identifier>> shopTiers = new HashMap<>();
    public static final Identifier DEFAULT_SHOP_PACK = Identifier.of(Battlecards.MODID, "zombie_pack/booster_pack");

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
        boosterPacks.clear();
        boosterPackCardList.clear();
        boosterPackScrapValue.clear();
        shopTiers.clear();
        Battlecards.LOGGER.info("Loading booster packs.");
        json.forEach((id, text) -> {
            try {
                BoosterPackData boosterPackData = SERIALIZER.read(id,new Gson().fromJson(text, BoosterPackJsonFormat.class));
                boosterPacks.add(boosterPackData.id);
                boosterPackData.sourceLootTables.forEach((sourceID, dropRates) -> {
                    List<DropRateData> boosterList = lootTableInjections.getOrDefault(sourceID, new ArrayList<>());
                    boosterList.add(dropRates);
                    lootTableInjections.put(sourceID, boosterList);
                });
                boosterPackCardList.put(boosterPackData.id.toString(),boosterPackData.getCardList());
                boosterPackScrapValue.put(boosterPackData.id.toString(),boosterPackData.scrapValue);
                if(boosterPackData.shopTier >= 0) {
                    shopTiers.computeIfAbsent(boosterPackData.shopTier, k -> new ArrayList<>()).add(boosterPackData.id);
                }

            } catch(Exception e) {
                Battlecards.LOGGER.error("Error occurred while loading resource json " + id.toString(), e);
            }
        });
        //sort so the same random roll picks the same pack regardless of load order
        shopTiers.values().forEach(list -> list.sort(Identifier::compareTo));
        Battlecards.LOGGER.info("Loaded "+ boosterPacks.size()+" booster packs.");
    }

    /** Picks a random booster pack of the given shop tier, or the zombie pack if there are none. */
    public static Identifier getRandomShopPack(int tier, Random random){
        List<Identifier> options = shopTiers.get(tier);
        if(options == null || options.isEmpty()){
            return DEFAULT_SHOP_PACK;
        }
        return options.get(random.nextInt(options.size()));
    }

    public static boolean hasEntry(Identifier id){
        return lootTableInjections.containsKey(id.toString());
    }

    public static List<DropRateData> getEntry(Identifier id){
        return lootTableInjections.getOrDefault(id.toString(),List.of());
    }

    public static ItemStack generateBoosterPackItemstack(Identifier id){
        ItemStack stack = new ItemStack(BCItems.BOOSTER_PACK);
        stack.set(BCComponents.BOOSTER_PACK, id);
        return stack;
    }

    public static List<ItemStack> generateBoosterPackContents(Identifier id, LivingEntity user){
        float luck = ((user instanceof PlayerEntity pEntity) ? pEntity.getLuck() : 0)
                + (user.hasStatusEffect(BCStatusEffects.CARDFETTI_SACRIFICE) ?
                    user.getStatusEffect(BCStatusEffects.CARDFETTI_SACRIFICE).getAmplifier()+1 : 0);
        user.removeStatusEffect(BCStatusEffects.CARDFETTI_SACRIFICE);
        return generateBoosterPackContents(id,luck,user.getRandom());
    }

    private static List<ItemStack> generateBoosterPackContents(Identifier id, float luck, Random random){
        List<ItemStack> chosenCards = new ArrayList<>();
        BoosterPackCardList cardList = boosterPackCardList.get(id.toString());
        if(cardList != null) {
            int upgrades = 0;
            for (int i = 0; i < cardList.commonCount; i++) {
                if(random.nextFloat() < (Battlecards.CONFIG.BOOSTER_PACK_BASE_UPGRADE_CHANCE +
                        (Battlecards.CONFIG.BOOSTER_PACK_LUCK_SCALING_UPGRADE_CHANCE *luck))/(upgrades+1)){
                    upgrades++;
                }
            }
            chosenCards.addAll(rollNCardsFromSet(cardList.commonCards,cardList.commonCount-upgrades,luck,random));
            chosenCards.addAll(rollNCardsFromSet(cardList.rareCards,cardList.rareCount+upgrades,luck,random));
        }
        return chosenCards;
    }

    private static List<ItemStack> rollNCardsFromSet(Set<Identifier> cardSet, int count, float luck, Random random){
        List<ItemStack> chosenCards = new ArrayList<>();
        int options = cardSet.size();
        List<Integer> picks = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            picks.add(random.nextInt(options));
        }
        picks.sort(Integer::compareTo);
        int i = 0;
        Iterator<Identifier> iter = cardSet.iterator();
        while(iter.hasNext() && !picks.isEmpty()){
            if (i == picks.getFirst()) {
                Identifier cardID = iter.next();
                do {
                    picks.removeFirst();
                    chosenCards.add(CardManager.generateCardItemstack(cardID,luck,random));
                } while (!picks.isEmpty() && i == picks.getFirst());
            }
            else{
                iter.next();
            }
            i++;
        }
        return chosenCards;
    }

}
