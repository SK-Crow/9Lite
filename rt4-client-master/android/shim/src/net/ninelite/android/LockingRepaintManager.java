package net.ninelite.android;

import javax.swing.RepaintManager;

/**
 * Paints Swing's dirty regions while holding Caciocavallo's CTCScreen.SCREEN_LOCK, which the
 * frame copier also takes, so the Android view never receives a half-painted frame.
 */
final class LockingRepaintManager extends RepaintManager {
    static void install() {
        RepaintManager.setCurrentManager(new LockingRepaintManager());
    }

    @Override
    public void paintDirtyRegions() {
        Object lock = CacioFix.screenLock();
        if (lock == null) {
            super.paintDirtyRegions();
            return;
        }
        synchronized (lock) {
            super.paintDirtyRegions();
        }
    }
}
