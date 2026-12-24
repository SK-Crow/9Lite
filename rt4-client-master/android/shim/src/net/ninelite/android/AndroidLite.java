package net.ninelite.android;

import java.io.File;

/**
 * Entry point of the real desktop 9Lite client inside the embedded OpenJDK JVM on Android.
 *
 * It starts the Caciocavallo repaint/focus/window fixes, publishes the virtual screen to a
 * shared-memory file for the Android view (FrameServer) and listens for AWT input events on a
 * loopback TCP port (InputServer). Then it runs the unmodified desktop entry point LiteUI.
 *
 * All configuration comes from system properties so the same jar can be dry-run on a desktop:
 *   9lite.android.width, 9lite.android.height  virtual screen size
 *   9lite.android.frames                        shared frame file
 *   9lite.android.port                          loopback input port
 */
public final class AndroidLite {
    private AndroidLite() {
    }

    public static void main(String[] args) throws Exception {
        String framesPath = System.getProperty("9lite.android.frames", "frames.bin");
        int width = Integer.getInteger("9lite.android.width", 1067);
        int height = Integer.getInteger("9lite.android.height", 600);
        int port = Integer.getInteger("9lite.android.port", 39311);
        System.out.println("[9lite-android] start " + width + "x" + height
            + " frames=" + framesPath + " port=" + port);

        CacioFix.install();
        rt4.AndroidTouchFeedbackHook.install();

        FrameServer frames = new FrameServer(new File(framesPath), width, height);
        frames.setDaemon(true);
        frames.start();

        InputServer input = new InputServer(port);
        input.setDaemon(true);
        input.start();

        int controlPort = Integer.getInteger("9lite.android.control", 39313);
        if (controlPort > 0) {
            ControlServer control = new ControlServer(controlPort);
            control.setDaemon(true);
            control.start();
            System.out.println("[9lite-android] control port=" + controlPort);
        }

        Thread ui = new Thread(() -> {
            try {
                net.runelite.client.LiteUI.main(new String[0]);
                System.out.println("[9lite-android] LiteUI.main returned");
            } catch (Throwable t) {
                System.err.println("[9lite-android] LiteUI.main failed");
                t.printStackTrace();
            }
        }, "liteui-main");
        ui.start();
    }
}
