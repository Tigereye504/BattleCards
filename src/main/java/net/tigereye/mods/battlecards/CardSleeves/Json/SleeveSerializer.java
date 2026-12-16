package net.tigereye.mods.battlecards.CardSleeves.Json;

import net.minecraft.util.Identifier;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.CardSleeves.GeneratedCardSleeve;
import net.tigereye.mods.battlecards.Cards.Json.CardSerializer;

import java.util.Objects;

public class SleeveSerializer {

    public SleeveSerializerOutput read(Identifier id, SleeveJsonFormat sleeveJson) {
        SleeveSerializerOutput output = new SleeveSerializerOutput();
        output.sleeve = new GeneratedCardSleeve();

        //set internal id
        if (sleeveJson.id == null) {
            Battlecards.LOGGER.warn("Sleeve {} is missing an id! Defaulting to directory path.", id);
            output.id = id;
        }
        else {
            output.id = Identifier.of(sleeveJson.id);
        }
        //output.battleCard.setID(output.id);

        output.shopTier = sleeveJson.shopTier;

        //set modifiers
        output.sleeve.DamageMultiplier(sleeveJson.damageMultiplier)
                .StatusEffectModifiers(sleeveJson.statusEffectDurationMultiplier, sleeveJson.statusEffectMagnitudeAdder)
                .ManaCostMultiplier(sleeveJson.manaCostMultiplier)
                .ManaGainAdder(sleeveJson.manaGainAdder)
        //set effects
                .QuickEffects(CardSerializer.readCardEffects(id, sleeveJson.quickEffects))
                .ChargeEffects(CardSerializer.readCardEffects(id, sleeveJson.chargeEffects));

        //set description
        output.sleeve.Description(Objects.requireNonNullElse(sleeveJson.description, ""));
        return output;
    }
}