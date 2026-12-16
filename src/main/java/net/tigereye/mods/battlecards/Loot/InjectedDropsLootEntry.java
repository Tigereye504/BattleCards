package net.tigereye.mods.battlecards.Loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.condition.LootCondition;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.entry.LeafEntry;
import net.minecraft.loot.entry.LootPoolEntryType;
import net.minecraft.loot.function.LootFunction;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.tigereye.mods.battlecards.BoosterPacks.DropRateData;
import net.tigereye.mods.battlecards.BoosterPacks.Json.BoosterPackManager;
import net.tigereye.mods.battlecards.PrebuiltDecks.PrebuiltDeckManager;
import net.tigereye.mods.battlecards.registration.BCLoot;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Drops the booster packs and prebuilt decks that data packs register against a loot table.
 * <p>
 * One of these is added to every loot table when it loads (see LootTableEventsListener). The drop list is looked up
 * when loot is rolled rather than when tables load, because since 1.21 loot tables load before the booster pack and
 * prebuilt deck reload listeners run. Looking up at roll time also keeps drops current after /reload.
 */
public class InjectedDropsLootEntry extends LeafEntry {
    public static final MapCodec<InjectedDropsLootEntry> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(Identifier.CODEC.fieldOf("table").forGetter(entry -> entry.table))
                    .and(addLeafFields(instance))
                    .apply(instance, InjectedDropsLootEntry::new)
    );

    /** The loot table this entry was injected into; the key into the managers' lootTableInjections maps. */
    private final Identifier table;

    private InjectedDropsLootEntry(Identifier table, int weight, int quality, List<LootCondition> conditions, List<LootFunction> functions) {
        super(weight, quality, conditions, functions);
        this.table = table;
    }

    public static LeafEntry.Builder<?> builder(Identifier table) {
        return builder((weight, quality, conditions, functions) -> new InjectedDropsLootEntry(table, weight, quality, conditions, functions));
    }

    @Override
    public LootPoolEntryType getType() {
        return BCLoot.INJECTED_DROPS;
    }

    @Override
    protected void generateLoot(Consumer<ItemStack> lootConsumer, LootContext context) {
        String tableId = table.toString();
        List<DropRateData> boosterDrops = BoosterPackManager.lootTableInjections.get(tableId);
        List<DropRateData> deckDrops = PrebuiltDeckManager.lootTableInjections.get(tableId);
        if (boosterDrops == null && deckDrops == null) {
            return;
        }
        int looting = getLootingLevel(context);
        Random random = context.getRandom();

        if (boosterDrops != null) {
            for (DropRateData data : boosterDrops) {
                Identifier boosterId = Identifier.tryParse(data.id);
                if (boosterId == null) {
                    continue;
                }
                rollDrops(data, looting, random, () -> BoosterPackManager.generateBoosterPackItemstack(boosterId), lootConsumer);
            }
        }
        if (deckDrops != null) {
            for (DropRateData data : deckDrops) {
                ItemStack deck = PrebuiltDeckManager.prebuiltDecks.get(data.id);
                if (deck == null) {
                    continue;
                }
                rollDrops(data, looting, random, deck::copy, lootConsumer);
            }
        }
    }

    /** Each roll independently drops one item with chance rate + (looting * lootingRate). */
    private static void rollDrops(DropRateData data, int looting, Random random,
                                  Supplier<ItemStack> drop, Consumer<ItemStack> lootConsumer) {
        float chance = data.rate + (looting * data.lootingRate);
        for (int i = 0; i < data.rolls; i++) {
            if (random.nextFloat() < chance) {
                lootConsumer.accept(drop.get());
            }
        }
    }

    /** Looting level of the killer, as vanilla's random_chance_with_enchanted_bonus condition reads it. 0 for chests etc. */
    private static int getLootingLevel(LootContext context) {
        Entity attacker = context.get(LootContextParameters.ATTACKING_ENTITY);
        if (!(attacker instanceof LivingEntity livingAttacker)) {
            return 0;
        }
        Optional<RegistryEntry.Reference<Enchantment>> looting = context.getWorld().getRegistryManager()
                .get(RegistryKeys.ENCHANTMENT).getEntry(Enchantments.LOOTING);
        return looting.map(entry -> EnchantmentHelper.getEquipmentLevel(entry, livingAttacker)).orElse(0);
    }
}
