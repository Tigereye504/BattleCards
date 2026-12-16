package net.tigereye.mods.battlecards.Advancements;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancement.criterion.AbstractCriterion;
import net.minecraft.item.ItemStack;
import net.minecraft.predicate.entity.EntityPredicate;
import net.minecraft.predicate.entity.LootContextPredicate;
import net.minecraft.predicate.item.ItemPredicate;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Optional;

/**
 * Triggered (as battlecards:use_sleeve) when a player puts a sleeve on a card.
 * The optional "sleeve" predicate tests the sleeve that was applied, and "card" tests the card it was applied to.
 */
public class UseSleeveCriterion extends AbstractCriterion<UseSleeveCriterion.Conditions> {
    @Override
    public Codec<Conditions> getConditionsCodec() {
        return Conditions.CODEC;
    }

    public void trigger(ServerPlayerEntity player, ItemStack sleeve, ItemStack card) {
        this.trigger(player, conditions -> conditions.matches(sleeve, card));
    }

    public record Conditions(Optional<LootContextPredicate> player, Optional<ItemPredicate> sleeve,
                             Optional<ItemPredicate> card) implements AbstractCriterion.Conditions {
        public static final Codec<Conditions> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                EntityPredicate.LOOT_CONTEXT_PREDICATE_CODEC.optionalFieldOf("player").forGetter(Conditions::player),
                ItemPredicate.CODEC.optionalFieldOf("sleeve").forGetter(Conditions::sleeve),
                ItemPredicate.CODEC.optionalFieldOf("card").forGetter(Conditions::card)
        ).apply(instance, Conditions::new));

        public boolean matches(ItemStack sleeveStack, ItemStack cardStack) {
            return sleeve.map(predicate -> predicate.test(sleeveStack)).orElse(true)
                    && card.map(predicate -> predicate.test(cardStack)).orElse(true);
        }
    }
}
