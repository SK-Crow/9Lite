package net.ninelite.android;

/** Native helpers: JLI_Launch on its own thread, chdir and stdio redirection. */
final class NativeBridge {
    static {
        System.loadLibrary("ninelaunch");
    }

    private NativeBridge() {
    }

    static native int launch(String libjliPath, String[] argv);

    static native int preload(String dirPath);

    static native int chdir(String path);

    static native int redirectStdio(String path);
}
