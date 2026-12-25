package me.rekis.cogworks.recipe;

import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class RecipeEngineTest {

    @Test
    void loadsMillingAndPressingRecipesWithO1Lookup() {
        RecipeEngine engine = new RecipeEngine();

        try (InputStream mIn = getClass().getResourceAsStream("/recipes/milling.json");
             InputStream pIn = getClass().getResourceAsStream("/recipes/pressing.json")) {
            assertNotNull(mIn, "milling.json missing");
            assertNotNull(pIn, "pressing.json missing");
            assertTrue(engine.loadFromJson(RecipeEngine.Category.MILLING, new InputStreamReader(mIn, StandardCharsets.UTF_8)) >= 10);
            assertTrue(engine.loadFromJson(RecipeEngine.Category.PRESSING, new InputStreamReader(pIn, StandardCharsets.UTF_8)) >= 3);
        } catch (Exception e) {
            fail(e);
        }

        var ironOre = engine.find(RecipeEngine.Category.MILLING, "minecraft:iron_ore");
        assertTrue(ironOre.isPresent());
        assertEquals("cogworks:processed_iron", ironOre.get().outputId());
        assertEquals(2, ironOre.get().outputCount());

        var ironPress = engine.find(RecipeEngine.Category.PRESSING, "minecraft:iron_ingot");
        assertTrue(ironPress.isPresent());
        assertEquals("cogworks:iron_sheet", ironPress.get().outputId());
        assertEquals(1, ironPress.get().outputCount());
    }
}
