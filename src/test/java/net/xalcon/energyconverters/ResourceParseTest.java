package net.xalcon.energyconverters;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.Tags;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The recipes and loot tables read with the game's own codecs, those whose mods are there (their neoforge:conditions met).
 */
final class ResourceParseTest {

    private static Path data(String folder) {
        return Path.of(System.getProperty("energyconverters.resources"), "data", "energyconverters", folder);
    }

    private static boolean conditionMet(JsonObject condition) {
        return switch (condition.get("type").getAsString()) {
            case "neoforge:mod_loaded" -> ModList.get().isLoaded(condition.get("modid").getAsString());
            case "neoforge:not" -> !conditionMet(condition.getAsJsonObject("value"));
            default -> throw new IllegalArgumentException("Unexpected condition " + condition);
        };
    }

    private static boolean conditionsMet(JsonObject json) {
        if (!json.has("neoforge:conditions")) {
            return true;
        }
        for (JsonElement condition : json.getAsJsonArray("neoforge:conditions")) {
            if (!conditionMet(condition.getAsJsonObject())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Tags are only bound once a world's data is loaded, so tag ingredients are read as an item here.
     */
    private static JsonElement withoutTags(JsonElement json) {
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString() && json.getAsString().startsWith("#")) {
            return new JsonPrimitive("minecraft:stone");
        }
        if (json.isJsonObject()) {
            JsonObject copy = new JsonObject();
            json.getAsJsonObject().entrySet().forEach(entry -> copy.add(entry.getKey(), withoutTags(entry.getValue())));
            return copy;
        }
        if (json.isJsonArray()) {
            JsonArray copy = new JsonArray();
            json.getAsJsonArray().forEach(element -> copy.add(withoutTags(element)));
            return copy;
        }
        return json;
    }

    private static <T> List<String> parseAll(Path folder, com.mojang.serialization.Codec<T> codec, int[] parsed) throws IOException {
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        List<String> errors = new ArrayList<>();
        try (Stream<Path> files = Files.walk(folder)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                JsonObject json;
                try (Reader reader = Files.newBufferedReader(file)) {
                    json = JsonParser.parseReader(reader).getAsJsonObject();
                }
                if (!conditionsMet(json)) {
                    continue;
                }
                json.remove("neoforge:conditions");
                DataResult<T> result = codec.parse(ops, withoutTags(json));
                if (result.isError()) {
                    errors.add(file.getFileName() + ": " + result.error().orElseThrow().message());
                }
                parsed[0]++;
            }
        }
        return errors;
    }

    @Test
    void recipesParse() throws Exception {
        int[] parsed = {0};
        List<String> errors = parseAll(data("recipe"), Recipe.DIRECT_CODEC, parsed);
        assertEquals(List.of(), errors);
        assertTrue(parsed[0] >= 11, "Only " + parsed[0] + " recipes read");
    }

    @Test
    void recipeTagsAreNeoForgesCommonTags() {
        // The tags the recipes use (neither Tech Reborn nor BuildCraft adds these): NeoForge's own
        assertEquals("c:stones", Tags.BlockItems.STONES.item().location().toString());
        assertEquals("c:ingots/iron", Tags.Items.INGOTS_IRON.location().toString());
        assertEquals("c:ingots/gold", Tags.Items.INGOTS_GOLD.location().toString());
        assertEquals("c:storage_blocks/iron", Tags.BlockItems.STORAGE_BLOCKS_IRON.item().location().toString());
        assertEquals("c:storage_blocks/redstone", Tags.BlockItems.STORAGE_BLOCKS_REDSTONE.item().location().toString());
    }

    @Test
    void lootTablesParse() throws Exception {
        int[] parsed = {0};
        List<String> errors = parseAll(data("loot_table"), LootTable.DIRECT_CODEC, parsed);
        assertEquals(List.of(), errors);
        assertEquals(5, parsed[0]);
    }
}
