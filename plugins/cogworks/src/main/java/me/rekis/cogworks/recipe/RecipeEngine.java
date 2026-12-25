package me.rekis.cogworks.recipe;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.Reader;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Data-driven JSON Recipe Engine with O(1) indexed lookup per machine category.
 */
public final class RecipeEngine {

    public enum Category {
        MILLING,
        PRESSING,
        CRUSHING,
        MIXING
    }

    public record MachineRecipe(
            Category category,
            String inputId,
            String outputId,
            int outputCount,
            int baseProcessingTicks
    ) {}

    private static final Gson GSON = new Gson();
    private final Map<Category, Map<String, MachineRecipe>> index = new EnumMap<>(Category.class);

    public RecipeEngine() {
        for (Category cat : Category.values()) {
            index.put(cat, new HashMap<>());
        }
    }

    public int loadFromJson(Category category, Reader reader) {
        JsonObject root = GSON.fromJson(reader, JsonObject.class);
        if (root == null || !root.has("recipes")) {
            return 0;
        }
        int loaded = 0;
        JsonArray arr = root.getAsJsonArray("recipes");
        Map<String, MachineRecipe> bucket = index.get(category);
        for (JsonElement elem : arr) {
            JsonObject obj = elem.getAsJsonObject();
            String input = obj.get("input").getAsString().toLowerCase();
            String output = obj.get("output").getAsString().toLowerCase();
            int count = obj.has("count") ? obj.get("count").getAsInt() : 1;
            int ticks = obj.has("ticks") ? obj.get("ticks").getAsInt() : 40;
            bucket.put(input, new MachineRecipe(category, input, output, Math.max(1, count), Math.max(1, ticks)));
            loaded++;
        }
        return loaded;
    }

    public Optional<MachineRecipe> find(Category category, String inputId) {
        if (inputId == null) return Optional.empty();
        return Optional.ofNullable(index.get(category).get(inputId.toLowerCase()));
    }

    public int count(Category category) {
        return index.get(category).size();
    }

    public void clear() {
        index.values().forEach(Map::clear);
    }
}
