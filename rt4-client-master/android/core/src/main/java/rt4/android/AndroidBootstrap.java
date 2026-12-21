package rt4.android;

import rt4.GlobalConfig;

/**
 * 2009Lite Android entry point for the shared client core.
 *
 * <p>Phase 0 only reports that the shared client source tree compiles for Android
 * and exposes a client constant. Phase 1 replaces this with the call that starts
 * the RT4 client and hands it the game surface and touch input.</p>
 */
public final class AndroidBootstrap {
    private AndroidBootstrap() {
    }

    /** Returns a one-line status for the placeholder screen and logcat. */
    public static String probe() {
        return "Shared client core: GlobalConfig.TILE_DISTANCE = " + GlobalConfig.TILE_DISTANCE
                + ", VIEW_DISTANCE = " + GlobalConfig.VIEW_DISTANCE
                + "\nrt4.client.main is not started yet (Phase 1)";
    }
}
