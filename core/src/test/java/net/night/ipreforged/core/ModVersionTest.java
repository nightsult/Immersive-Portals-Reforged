package net.night.ipreforged.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModVersionTest {

    @Test
    void ordersReleases() {
        List<String> order = List.of("0.1.0-alpha.1", "0.2.0-alpha.2", "0.2.0-alpha.3", "0.3.0-alpha", "0.3.0-alpha.1",
            "0.3.0-alpha.2", "0.3.0-alpha.10", "0.3.0-beta.1", "0.3.0", "0.3.1", "0.10.0", "1.0.0");
        for (int i = 0; i < order.size(); i++) {
            for (int j = 0; j < order.size(); j++) {
                assertEquals(Integer.compare(i, j), Integer.signum(ModVersion.compare(order.get(i), order.get(j))),
                    order.get(i) + " and " + order.get(j));
            }
        }
    }

    @Test
    void ignoresTheMinecraftVersionAndMissingZeros() {
        assertEquals(0, ModVersion.compare("0.3.0-alpha.1+1.21.1", "0.3.0-alpha.1"));
        assertEquals(0, ModVersion.compare("1.0", "1.0.0"));
    }

    @Test
    void refusesWhatIsNotAVersion() {
        assertThrows(IllegalArgumentException.class, () -> ModVersion.compare("0.3.0", "latest"));
        assertThrows(IllegalArgumentException.class, () -> ModVersion.compare("0.3.0", ""));
    }
}
