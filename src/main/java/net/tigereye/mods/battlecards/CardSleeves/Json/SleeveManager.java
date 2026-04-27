package net.tigereye.mods.battlecards.CardSleeves.Json;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.CardSleeves.CardSleeve;
import net.tigereye.mods.battlecards.CardSleeves.GeneratedCardSleeve;
import net.tigereye.mods.battlecards.registration.BCItems;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

public class SleeveManager implements SimpleSynchronousResourceReloadListener {
    private static final GeneratedCardSleeve BLANK_CARD_SLEEVE = new GeneratedCardSleeve();
    private static final String RESOURCE_LOCATION = "battlecard_sleeve";
    public static final String ID_KEY = "battlecard_sleeve";
    public static SleeveManager INSTANCE = new SleeveManager();
    private final SleeveSerializer SERIALIZER = new SleeveSerializer();
    public static Map<Identifier, CardSleeve> GeneratedSleeves = new HashMap<>();

    @Override
    public Identifier getFabricId() {
        return new Identifier(Battlecards.MODID, RESOURCE_LOCATION);
    }

    @Override
    public void reload(ResourceManager manager) {
        GeneratedSleeves.clear();
        Battlecards.LOGGER.info("Loading sleeves.");
        manager.findResources(RESOURCE_LOCATION, path -> path.getPath().endsWith(".json")).forEach((id,resource) -> {
            try(InputStream stream = resource.getInputStream()) {
                Reader reader = new InputStreamReader(stream);
                SleeveSerializerOutput output = SERIALIZER.read(id,new Gson().fromJson(reader, SleeveJsonFormat.class));
                GeneratedSleeves.put(output.id,output.sleeve);
            } catch(Exception e) {
                Battlecards.LOGGER.error("Error occurred while loading resource json " + id.toString(), e);
            }
        });
        Battlecards.LOGGER.info("Loaded "+ GeneratedSleeves.size()+" sleeves.");
    }

    public static boolean hasEntry(Identifier id){
        return GeneratedSleeves.containsKey(id);
    }

    public static CardSleeve getEntry(Identifier id){
        return GeneratedSleeves.getOrDefault(id,BLANK_CARD_SLEEVE);
    }

    public static CardSleeve readNBTSleeve(ItemStack itemStack) {
        return readNBTSleeve(itemStack.getNbt());
    }

    public static CardSleeve readNBTSleeve(NbtCompound nbt) {
        if(nbt != null) {
            Identifier sleeveID = new Identifier(nbt.getString(ID_KEY));
            if(hasEntry(sleeveID)) {
                return getEntry(sleeveID);
            }
        }
        return BLANK_CARD_SLEEVE;
    }

    public static ItemStack generateSleeveItemstack(Identifier id){
        ItemStack stack = new ItemStack(BCItems.CARD_SLEEVE);
        if(id != null) {
            NbtCompound nbt = stack.getOrCreateNbt();
            nbt.putString(ID_KEY, id.toString());
        }
        return stack;
    }

}
