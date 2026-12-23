package net.ninelite.android;

import com.github.caciocavallosilano.cacio.ctc.CTCScreen;
import java.io.File;
import java.io.RandomAccessFile;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.Arrays;

/**
 * Copies Caciocavallo's virtual screen into a shared-memory file for the Android view.
 *
 * File layout (native byte order):
 *   int 0  sequence number (incremented after each complete frame)
 *   int 1  width
 *   int 2  height
 *   int 3  magic 0x394C4954 ("9LIT")
 *   int 4 ...            frame buffer A (width*height ARGB ints)
 *   int 4+n ...          frame buffer B
 *
 * The writer always fills the buffer that is not current and then bumps the sequence, so the
 * reader can copy the current buffer without seeing a torn frame.
 */
final class FrameServer extends Thread {
    private static final int HEADER_INTS = 4;
    private static final int HEADER_BYTES = HEADER_INTS * 4;
    private static final int MAGIC = 0x394C4954;

    private final File file;
    private final int width;
    private final int height;
    private int[] out;
    private int seq;
    private boolean fastPath = true;
    private long published;

    FrameServer(File file, int width, int height) {
        super("frames");
        this.file = file;
        this.width = width;
        this.height = height;
    }

    @Override
    public void run() {
        try {
            int pixels = width * height;
            long size = HEADER_BYTES + 2L * pixels * 4L;
            try (RandomAccessFile raf = new RandomAccessFile(file, "rw")) {
                raf.setLength(size);
                FileChannel channel = raf.getChannel();
                MappedByteBuffer map = channel.map(FileChannel.MapMode.READ_WRITE, 0, size);
                map.order(ByteOrder.nativeOrder());
                map.putInt(0, 0);
                map.putInt(4, width);
                map.putInt(8, height);
                map.putInt(12, MAGIC);
                IntBuffer view = map.asIntBuffer();
                out = new int[pixels];
                System.out.println("[9lite-android] frames file " + file.getAbsolutePath()
                    + " " + width + "x" + height + " (" + size + " bytes)");

                while (true) {
                    int[] pixelsRef = grab();
                    if (pixelsRef != null) {
                        publish(map, view, pixelsRef);
                    }
                    Thread.sleep(8);
                }
            }
        } catch (Throwable t) {
            System.err.println("[9lite-android] FrameServer stopped");
            t.printStackTrace();
        }
    }

    private int[] grab() {
        int[] src;
        if (fastPath) {
            try {
                synchronized (CTCScreen.SCREEN_LOCK) {
                    src = CTCScreen.getScreenPixelsIfChanged(false);
                    if (src == null) return null;
                    copy(src);
                }
                return out;
            } catch (Throwable t) {
                fastPath = false;
                System.err.println("[9lite-android] fast frame path unavailable, copying frames: " + t);
            }
        }
        try {
            synchronized (CTCScreen.SCREEN_LOCK) {
                src = CTCScreen.getCurrentScreenRGB();
                if (src == null) return null;
                if (src.length != out.length) return null;
                for (int i = 0; i < out.length; i++) {
                    int p = src[i] | 0xFF000000;
                    if (p != out[i]) {
                        out[i] = p;
                        // Finish the copy even if only one pixel changed.
                        for (int j = i + 1; j < out.length; j++) {
                            out[j] = src[j] | 0xFF000000;
                        }
                        return out;
                    }
                }
                return null;
            }
        } catch (Throwable t) {
            return null;
        }
    }

    private void copy(int[] src) {
        int n = Math.min(src.length, out.length);
        for (int i = 0; i < n; i++) {
            out[i] = src[i] | 0xFF000000;
        }
    }

    private void publish(MappedByteBuffer map, IntBuffer view, int[] pixels) {
        int n = pixels.length;
        int buf = seq & 1;
        view.position(HEADER_INTS + buf * n);
        view.put(pixels, 0, n);
        seq++;
        map.putInt(0, seq);
        published++;
        if (published <= 3 || (published % 300) == 0) {
            System.out.println("[9lite-android] frame " + published + " seq=" + seq);
        }
    }
}
