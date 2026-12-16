package net.tigereye.mods.battlecards.Networking;

import com.google.common.io.CharStreams;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.tigereye.mods.battlecards.Battlecards;

import java.io.IOException;
import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A data manager whose definitions come from json files, and are sent to clients as those raw json files
 * so that the client can rebuild the same definitions with the same serializers.
 */
public interface SyncedJsonManager {
    /** The json files this manager last loaded, by file id, in load order. */
    Map<Identifier, String> getLoadedJson();

    /** Replaces this manager's definitions with those parsed from the given json files. */
    void apply(Map<Identifier, String> json);

    /** Reads every .json file under the given data folder, in the resource manager's (sorted) order. */
    static Map<Identifier, String> readJson(ResourceManager manager, String location) {
        Map<Identifier, String> json = new LinkedHashMap<>();
        Map<Identifier, Resource> resources = manager.findResources(location, path -> path.getPath().endsWith(".json"));
        resources.forEach((id, resource) -> {
            try (Reader reader = resource.getReader()) {
                json.put(id, CharStreams.toString(reader));
            } catch (IOException e) {
                Battlecards.LOGGER.error("Error occurred while reading resource json " + id.toString(), e);
            }
        });
        return json;
    }
}
