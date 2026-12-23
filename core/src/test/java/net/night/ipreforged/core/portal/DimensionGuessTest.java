package net.night.ipreforged.core.portal;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DimensionGuessTest {

    private static final List<String> LEVELS = List.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end",
        "twilightforest:twilight_forest", "aether:the_aether", "undergarden:undergarden", "eternal_starlight:starlight",
        "divinerpg:eden", "divinerpg:wildwood", "divinerpg:iceika");

    @Test
    void findsTheDimensionOfTheSameMod() {
        assertEquals("aether:the_aether", DimensionGuess.of("aether:aether_portal", LEVELS));
        assertEquals("twilightforest:twilight_forest", DimensionGuess.of("twilightforest:twilight_portal", LEVELS));
        assertEquals("undergarden:undergarden", DimensionGuess.of("undergarden:undergarden_portal", LEVELS));
        assertEquals("divinerpg:wildwood", DimensionGuess.of("divinerpg:wildwood_portal", LEVELS));
    }

    @Test
    void takesTheOnlyDimensionWhenNamesDiffer() {
        assertEquals("eternal_starlight:starlight", DimensionGuess.of("eternal_starlight:odd_portal", LEVELS));
        assertNull(DimensionGuess.of("divinerpg:odd_portal", LEVELS));
    }

    @Test
    void findsAnotherModsDimensionByName() {
        assertEquals("twilightforest:twilight_forest", DimensionGuess.of("customportals:twilight_portal_horizontal", LEVELS));
        assertEquals("aether:the_aether", DimensionGuess.of("customportals:aether_portal_horizontal", LEVELS));
        assertEquals("eternal_starlight:starlight",
            DimensionGuess.of("customportals:eternal_starlight_portal_horizontal", LEVELS));
        assertNull(DimensionGuess.of("somemod:portal", LEVELS));
        assertNull(DimensionGuess.of("somemod:end_portal", LEVELS));
    }
}
