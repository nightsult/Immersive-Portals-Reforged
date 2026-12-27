package net.night.ipreforged.client.dev;

import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.ReforgedApi;
import net.night.ipreforged.api.event.PortalEvents;
import net.night.ipreforged.api.event.TeleportEvents;
import net.night.ipreforged.bridge.Convert;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Listens to the API the way another mod does, during every scenario. */
final class ApiTest {

    private static final List<String> SEEN = new CopyOnWriteArrayList<>();
    private static boolean listening;

    private ApiTest() {
    }

    static void listen() {
        if (listening) {
            return;
        }
        listening = true;
        PortalEvents.CREATED.register((level, group, members) -> SEEN.add("created"));
        PortalEvents.REMOVED.register((level, group, cause) -> SEEN.add("removed " + cause));
        TeleportEvents.BEFORE.register(pending -> SEEN.add("before " + Convert.dimensionId(pending.destinationLevel())));
        TeleportEvents.AFTER.register((entity, portal, from, to) -> SEEN.add("after " + Convert.dimensionId(to)));
    }

    /** @param expected the events this scenario has to cause, in order */
    static void finish(List<String> expected) {
        ReforgedApi api = ReforgedApi.get();
        String version = api.version();
        if (!version.equals(ReforgedApi.VERSION) || !api.isAtLeast(version) || api.isAtLeast("999.0.0")) {
            log("FAILED: api: version " + version + ", compiled against " + ReforgedApi.VERSION);
            return;
        }
        int found = 0;
        for (String event : SEEN) {
            if (found < expected.size() && event.equals(expected.get(found))) {
                found++;
            }
        }
        if (found < expected.size()) {
            log("FAILED: api: expected " + expected + ", listeners heard " + SEEN);
        } else {
            log("api: version " + version + ", listeners heard " + SEEN);
        }
    }

    private static void log(String message) {
        Reforged.LOG.info("[devtest] {}", message);
    }
}
