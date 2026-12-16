package net.tigereye.mods.battlecards.CardSleeves.Json;

import com.google.gson.JsonArray;

public class SleeveJsonFormat {
    String id;
    String description;
    float damageMultiplier = 1;
    float statusEffectDurationMultiplier = 1;
    int statusEffectMagnitudeAdder = 0;
    int manaGainAdder = 0;
    float manaCostMultiplier = 1;
    JsonArray quickEffects;
    JsonArray chargeEffects;
    int shopTier = -1;
}
