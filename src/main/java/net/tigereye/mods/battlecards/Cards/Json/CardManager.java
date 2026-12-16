package net.tigereye.mods.battlecards.Cards.Json;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.item.ItemStack;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.Cards.BattleCard;
import net.tigereye.mods.battlecards.Cards.BlankBattleCard;
import net.tigereye.mods.battlecards.Components.CardData;
import net.tigereye.mods.battlecards.registration.BCComponents;
import net.tigereye.mods.battlecards.registration.BCItems;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class CardManager implements SimpleSynchronousResourceReloadListener {
    private static final String RESOURCE_LOCATION = "battlecard";
    public static CardManager INSTANCE = new CardManager();
    private final CardSerializer SERIALIZER = new CardSerializer();
    public static Map<Identifier, BattleCard> GeneratedCards = new HashMap<>();

    @Override
    public Identifier getFabricId() {
        return Identifier.of(Battlecards.MODID, RESOURCE_LOCATION);
    }

    @Override
    public void reload(ResourceManager manager) {
        GeneratedCards.clear();
        Battlecards.LOGGER.info("Loading cards.");
        manager.findResources(RESOURCE_LOCATION, path -> path.getPath().endsWith(".json")).forEach((id,resource) -> {
            try(InputStream stream = resource.getInputStream()) {
                Reader reader = new InputStreamReader(stream);
                CardSerializerOutput output = SERIALIZER.read(id,new Gson().fromJson(reader,CardJsonFormat.class));
                if (!GeneratedCards.containsKey(output.id)) {
                    GeneratedCards.put(output.id,output.battleCard);
                }
                else {
                    BattleCard oldCard = GeneratedCards.get(output.id);
                    if(output.replace){
                        for(Identifier variant : oldCard.getVariants()) {
                            output.battleCard.addVariant(variant);
                        }
                        GeneratedCards.put(output.id,output.battleCard);
                    }
                    else{
                        for(Identifier variant : output.battleCard.getVariants()) {
                            oldCard.addVariant(variant);
                        }
                        GeneratedCards.put(output.id,oldCard);
                    }
                }
            } catch(Exception e) {
                Battlecards.LOGGER.error("Error occurred while loading resource json " + id.toString(), e);
            }
        });
        Battlecards.LOGGER.info("Loaded "+ GeneratedCards.size()+" cards.");
    }

    public static boolean hasEntry(Identifier id){
        return GeneratedCards.containsKey(id);
    }

    public static BattleCard getEntry(Identifier id){
        return GeneratedCards.getOrDefault(id,new BlankBattleCard());
    }

    /** Returns the card id stored on a stack, or null if it has none. */
    public static Identifier getCardID(ItemStack itemStack) {
        CardData data = itemStack.get(BCComponents.CARD);
        return data != null ? data.id() : null;
    }

    public static BattleCard readBattleCard(ItemStack itemStack) {
        Identifier cardID = getCardID(itemStack);
        if(cardID != null && hasEntry(cardID)) {
            return getEntry(cardID);
        }
        return new BlankBattleCard();
    }

    public static ItemStack generateCardItemstack(Identifier id, float luck, Random random){
        BattleCard card = GeneratedCards.get(id);
        Identifier varID = null;
        if(card != null){
            List<Identifier> variantList = card.getVariants();
            if(!(card.getVariants().isEmpty()) && random.nextFloat() <
                    Battlecards.CONFIG.VARIANT_ART_BASE_CHANCE+(Battlecards.CONFIG.VARIANT_ART_BASE_CHANCE_PER_LUCK*luck)){
                varID = variantList.get(random.nextInt(card.getVariants().size()));
            }
        }
        return generateCardItemstack(id, varID);
    }

    public static ItemStack generateCardItemstack(Identifier id){
        return generateCardItemstack(id, null);
    }
    public static ItemStack generateCardItemstack(Identifier id, Identifier varID){
        ItemStack stack = new ItemStack(BCItems.BATTLECARD);
        if(id != null) {
            stack.set(BCComponents.CARD, new CardData(id, Optional.ofNullable(varID)));
        }
        return stack;
    }

}
