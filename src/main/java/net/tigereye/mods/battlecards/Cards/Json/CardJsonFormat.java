package net.tigereye.mods.battlecards.Cards.Json;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

public class CardJsonFormat {
    String id;
    int cost;
    JsonArray variants;
    JsonArray quickKeywords;
    JsonArray chargeKeywords;
    JsonArray quickEffects;
    JsonArray chargeEffects;
    JsonObject scrapValue;
    boolean replace = true;
}
