package me.rekis.cogworks.recipe;

import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class RecipeEngineTest {

    @Test
    void loadsMillingPressingCrushingAndMixingRecipesWithO1Lookup() {
        RecipeEngine engine = new RecipeEngine();

        try (InputStream mIn = getClass().getResourceAsStream("/recipes/milling.json");
             InputStream pIn = getClass().getResourceAsStream("/recipes/pressing.json");
             InputStream cIn = getClass().getResourceAsStream("/recipes/crushing.json");
             InputStream xIn = getClass().getResourceAsStream("/recipes/mixing.json")) {
            assertNotNull(mIn, "milling.json missing");
            assertNotNull(pIn, "pressing.json missing");
            assertNotNull(cIn, "crushing.json missing");
            assertNotNull(xIn, "mixing.json missing");
            assertTrue(engine.loadFromJson(RecipeEngine.Category.MILLING, new InputStreamReader(mIn, StandardCharsets.UTF_8)) >= 15);
            assertTrue(engine.loadFromJson(RecipeEngine.Category.PRESSING, new InputStreamReader(pIn, StandardCharsets.UTF_8)) >= 5);
            assertTrue(engine.loadFromJson(RecipeEngine.Category.CRUSHING, new InputStreamReader(cIn, StandardCharsets.UTF_8)) >= 8);
            assertTrue(engine.loadFromJson(RecipeEngine.Category.MIXING, new InputStreamReader(xIn, StandardCharsets.UTF_8)) >= 4);
        } catch (Exception e) {
            fail(e);
        }

        var ironOre = engine.find(RecipeEngine.Category.MILLING, "minecraft:iron_ore");
        assertTrue(ironOre.isPresent());
        assertEquals("cogworks:crushed_raw_iron", ironOre.get().outputId());
        assertEquals(2, ironOre.get().outputCount());

        var goldPress = engine.find(RecipeEngine.Category.PRESSING, "minecraft:gold_ingot");
        assertTrue(goldPress.isPresent());
        assertEquals("cogworks:golden_sheet", goldPress.get().outputId());
        assertEquals(1, goldPress.get().outputCount());

        var obsidianCrush = engine.find(RecipeEngine.Category.CRUSHING, "minecraft:obsidian");
        assertTrue(obsidianCrush.isPresent());
        assertEquals("cogworks:powdered_obsidian", obsidianCrush.get().outputId());

        var flourMix = engine.find(RecipeEngine.Category.MIXING, "cogworks:wheat_flour");
        assertTrue(flourMix.isPresent());
        assertEquals("cogworks:dough", flourMix.get().outputId());
    }
}
