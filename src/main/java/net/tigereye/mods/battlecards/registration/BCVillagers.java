package net.tigereye.mods.battlecards.registration;

import com.google.common.collect.ImmutableSet;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.predicate.ComponentPredicate;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOffers;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.poi.PointOfInterestType;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.BoosterPacks.Json.BoosterPackManager;
import net.tigereye.mods.battlecards.CardSleeves.Json.SleeveManager;

import java.util.List;

/**
 * The Decker villager profession. Its job site is the Block of Cardfetti.
 * <p>
 * Trades that involve booster packs or sleeves pick a random one of the required shop tier
 * when the trade is generated (see {@link BoosterPackManager#getRandomShopPack} and
 * {@link SleeveManager#getRandomShopSleeve}).
 */
public class BCVillagers {
    public static final Identifier DECKER_ID = Identifier.of(Battlecards.MODID, "decker");
    public static final RegistryKey<PointOfInterestType> DECKER_POI_KEY = RegistryKey.of(RegistryKeys.POINT_OF_INTEREST_TYPE, DECKER_ID);

    public static VillagerProfession DECKER;

    private static final int MAX_USES = 12;
    private static final float PRICE_MULTIPLIER = 0.05f;
    // Merchant xp per trade, indexed by villager level (1-5), roughly matching vanilla.
    private static final int[] BUY_XP = {0, 2, 10, 20, 30, 30};  // villager buys from the player
    private static final int[] SELL_XP = {0, 1, 5, 10, 15, 30};  // villager sells to the player

    public static void register() {
        // must run after the cardfetti block is registered
        PointOfInterestHelper.register(DECKER_ID, 1, 1, BCItems.CARDFETTI_BLOCK);

        DECKER = Registry.register(Registries.VILLAGER_PROFESSION, DECKER_ID, new VillagerProfession(
                DECKER_ID.toString(),
                entry -> entry.matchesKey(DECKER_POI_KEY),
                entry -> entry.matchesKey(DECKER_POI_KEY),
                ImmutableSet.of(),
                ImmutableSet.of(),
                SoundEvents.ENTITY_VILLAGER_WORK_CARTOGRAPHER));

        registerTrades();
    }

    private static void registerTrades() {
        // Novice
        TradeOfferHelper.registerVillagerOffers(DECKER, 1, factories -> {
            factories.add(cardfettiForPack(21, 0, 1));
            factories.add((entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 1), new ItemStack(BCItems.DECK),
                    MAX_USES, SELL_XP[1], PRICE_MULTIPLIER));
        });
        // Apprentice
        TradeOfferHelper.registerVillagerOffers(DECKER, 2, factories ->
                addTierTrades(factories, 2, 0, 21, 4, 3, 8));
        // Journeyman and Expert share the same pool
        TradeOfferHelper.registerVillagerOffers(DECKER, 3, factories ->
                addTierTrades(factories, 3, 1, 32, 6, 2, 6));
        TradeOfferHelper.registerVillagerOffers(DECKER, 4, factories ->
                addTierTrades(factories, 4, 1, 32, 6, 2, 6));
        // Master
        TradeOfferHelper.registerVillagerOffers(DECKER, 5, factories ->
                addTierTrades(factories, 5, 2, 45, 7, 1, 3));
    }

    /**
     * Adds the four standard trades for a shop tier:
     * cardfetti -> pack, emeralds -> pack, packs -> emerald, emerald -> sleeves.
     */
    private static void addTierTrades(List<TradeOffers.Factory> factories, int level, int shopTier,
                                      int cardfettiPerPack, int emeraldsPerPack, int packsPerEmerald, int sleevesPerEmerald) {
        factories.add(cardfettiForPack(cardfettiPerPack, shopTier, level));
        factories.add((entity, random) -> new TradeOffer(
                new TradedItem(Items.EMERALD, emeraldsPerPack),
                BoosterPackManager.generateBoosterPackItemstack(BoosterPackManager.getRandomShopPack(shopTier, random)),
                MAX_USES, SELL_XP[level], PRICE_MULTIPLIER));
        factories.add((entity, random) -> {
            Identifier packID = BoosterPackManager.getRandomShopPack(shopTier, random);
            TradedItem packs = new TradedItem(Registries.ITEM.getEntry(BCItems.BOOSTER_PACK), packsPerEmerald,
                    ComponentPredicate.builder().add(BCComponents.BOOSTER_PACK, packID).build());
            return new TradeOffer(packs, new ItemStack(Items.EMERALD), MAX_USES, BUY_XP[level], PRICE_MULTIPLIER);
        });
        factories.add((entity, random) -> {
            ItemStack sleeves = SleeveManager.generateSleeveItemstack(SleeveManager.getRandomShopSleeve(shopTier, random));
            sleeves.setCount(sleevesPerEmerald);
            return new TradeOffer(new TradedItem(Items.EMERALD, 1), sleeves, MAX_USES, SELL_XP[level], PRICE_MULTIPLIER);
        });
    }

    private static TradeOffers.Factory cardfettiForPack(int cardfetti, int shopTier, int level) {
        return (entity, random) -> new TradeOffer(
                new TradedItem(BCItems.CARDFETTI, cardfetti),
                BoosterPackManager.generateBoosterPackItemstack(BoosterPackManager.getRandomShopPack(shopTier, random)),
                MAX_USES, SELL_XP[level], PRICE_MULTIPLIER);
    }
}
