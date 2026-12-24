package rt4;

import com.jogamp.opengl.GL2;

import java.awt.Canvas;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.CharBuffer;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;
import java.util.HashSet;
import java.util.Set;

/**
 * 9Lite Android HD path.
 *
 * <p>There is no desktop JOGL native library for Android/bionic, so the client's
 * {@code GL2} is a generated concrete class ({@link AndroidGL2}) that forwards every call
 * to {@link AndroidGLNative} (JNI wrappers around GL4ES running on an EGL pbuffer, see
 * {@code android/native/ninegl.c}). Each frame is read back and drawn into the AWT canvas
 * image, so the Caciocavallo screen and the Swing sidebar keep working.</p>
 */
final class AndroidGL {
    static final boolean ENABLED = "true".equalsIgnoreCase(System.getProperty("9lite.android.gl"));

    private static GL2 proxy;
    private static Canvas canvas;
    private static BufferedImage frame;
    private static int[] framePixels;
    private static int width;
    private static int height;
    private static boolean ready;
    private static String extensionString;
    private static Set<String> extensionSet;

    private AndroidGL() {
    }

    static boolean isEnabled() {
        return ENABLED;
    }

    static int init(Canvas c, int w, int h, int samples) {
        if (!ENABLED) {
            return -1;
        }
        try {
            canvas = c;
            width = Math.max(1, w);
            height = Math.max(1, h);
            int rc = AndroidGLNative.init(width, height, samples);
            if (rc != 0) {
                System.out.println("GPU: Android GL init failed (" + rc + ")");
                ready = false;
                return rc;
            }
            if (proxy == null) {
                proxy = new AndroidGL2();
            }
            allocateFrame(width, height);
            ready = true;
            System.out.println("GPU: Android GL ready, " + width + "x" + height);
            return 0;
        } catch (Throwable ex) {
            System.out.println("GPU: Android GL init error: " + ex);
            ex.printStackTrace();
            ready = false;
            return -100;
        }
    }

    static GL2 gl() {
        return proxy;
    }

    static void setCanvasSize(int w, int h) {
        if (!ready) {
            return;
        }
        w = Math.max(1, w);
        h = Math.max(1, h);
        if (w == width && h == height) {
            return;
        }
        try {
            AndroidGLNative.resize(w, h);
            width = w;
            height = h;
            allocateFrame(w, h);
        } catch (Throwable ex) {
            System.out.println("GPU: Android GL resize error: " + ex);
        }
    }

    static void present() {
        if (!ready || canvas == null || framePixels == null) {
            return;
        }
        try {
            if (AndroidGLNative.readPixelsARGB(width, height, framePixels) != 0) {
                return;
            }
            Graphics graphics = canvas.getGraphics();
            if (graphics != null) {
                graphics.drawImage(frame, 0, 0, null);
                graphics.dispose();
            }
        } catch (Throwable ex) {
            System.out.println("GPU: Android GL present error: " + ex);
        }
    }

    static void quit() {
        if (!ready) {
            return;
        }
        try {
            GlCleaner.clear();
        } catch (Throwable ex) {
            System.out.println("GPU: Android GL cleanup error: " + ex);
        }
        ready = false;
        frame = null;
        framePixels = null;
    }

    private static void allocateFrame(int w, int h) {
        frame = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        framePixels = ((DataBufferInt) frame.getRaster().getDataBuffer()).getData();
    }

    static boolean hasExtension(String name) {
        if (name == null) {
            return false;
        }
        if (extensionString == null) {
            try {
                extensionString = AndroidGLNative.extensions();
            } catch (Throwable ex) {
                extensionString = "";
            }
            extensionSet = new HashSet<>();
            if (extensionString != null) {
                for (String token : extensionString.trim().split("\\s+")) {
                    if (!token.isEmpty()) {
                        extensionSet.add(token);
                    }
                }
            }
        }
        return extensionSet.contains(name);
    }

    static final class Ptr {
        long addr;
        ByteBuffer temp;
    }

    static Ptr ptr(Object arg) {
        return ptr(arg, 0);
    }

    static Ptr ptr(Object arg, int elemOffset) {
        Ptr p = new Ptr();
        if (arg == null) {
            return p;
        }
        if (arg instanceof Buffer) {
            Buffer b = (Buffer) arg;
            if (b.isDirect()) {
                long base = AndroidGLNative.bufferAddress(b);
                p.addr = base == 0 ? 0 : base + bytePosition(b);
            } else {
                ByteBuffer t = copyToDirect(b);
                p.temp = t;
                p.addr = t == null ? 0 : AndroidGLNative.bufferAddress(t);
            }
            return p;
        }
        if (arg instanceof int[]) {
            int[] src = (int[]) arg;
            int len = src.length - elemOffset;
            if (len < 0) {
                len = 0;
            }
            ByteBuffer t = ByteBuffer.allocateDirect(len * 4).order(ByteOrder.nativeOrder());
            t.asIntBuffer().put(src, elemOffset, len);
            p.temp = t;
            p.addr = AndroidGLNative.bufferAddress(t);
            return p;
        }
        if (arg instanceof float[]) {
            float[] src = (float[]) arg;
            int len = src.length - elemOffset;
            if (len < 0) {
                len = 0;
            }
            ByteBuffer t = ByteBuffer.allocateDirect(len * 4).order(ByteOrder.nativeOrder());
            t.asFloatBuffer().put(src, elemOffset, len);
            p.temp = t;
            p.addr = AndroidGLNative.bufferAddress(t);
            return p;
        }
        if (arg instanceof short[]) {
            short[] src = (short[]) arg;
            int len = src.length - elemOffset;
            if (len < 0) {
                len = 0;
            }
            ByteBuffer t = ByteBuffer.allocateDirect(len * 2).order(ByteOrder.nativeOrder());
            t.asShortBuffer().put(src, elemOffset, len);
            p.temp = t;
            p.addr = AndroidGLNative.bufferAddress(t);
            return p;
        }
        if (arg instanceof byte[]) {
            byte[] src = (byte[]) arg;
            int len = src.length - elemOffset;
            if (len < 0) {
                len = 0;
            }
            ByteBuffer t = ByteBuffer.allocateDirect(len).order(ByteOrder.nativeOrder());
            t.put(src, elemOffset, len);
            t.rewind();
            p.temp = t;
            p.addr = AndroidGLNative.bufferAddress(t);
            return p;
        }
        return p;
    }

    static void copyBack(Ptr p, Object arg, int elemOffset) {
        if (p == null || p.temp == null || arg == null) {
            return;
        }
        ByteBuffer t = p.temp;
        if (arg instanceof int[]) {
            int[] dst = (int[]) arg;
            int len = dst.length - elemOffset;
            IntBuffer src = t.asIntBuffer();
            if (len > 0) {
                src.get(dst, elemOffset, len);
            }
        } else if (arg instanceof float[]) {
            float[] dst = (float[]) arg;
            int len = dst.length - elemOffset;
            FloatBuffer src = t.asFloatBuffer();
            if (len > 0) {
                src.get(dst, elemOffset, len);
            }
        } else if (arg instanceof short[]) {
            short[] dst = (short[]) arg;
            int len = dst.length - elemOffset;
            ShortBuffer src = t.asShortBuffer();
            if (len > 0) {
                src.get(dst, elemOffset, len);
            }
        } else if (arg instanceof byte[]) {
            byte[] dst = (byte[]) arg;
            int len = dst.length - elemOffset;
            if (len > 0) {
                t.position(0);
                t.get(dst, elemOffset, len);
            }
        } else if (arg instanceof ByteBuffer) {
            ByteBuffer dst = ((ByteBuffer) arg).duplicate();
            t.position(0);
            t.limit(Math.min(t.capacity(), dst.remaining()));
            dst.put(t);
        } else if (arg instanceof IntBuffer) {
            ((IntBuffer) arg).duplicate().put(t.asIntBuffer());
        } else if (arg instanceof FloatBuffer) {
            ((FloatBuffer) arg).duplicate().put(t.asFloatBuffer());
        } else if (arg instanceof ShortBuffer) {
            ((ShortBuffer) arg).duplicate().put(t.asShortBuffer());
        } else if (arg instanceof CharBuffer) {
            ((CharBuffer) arg).duplicate().put(t.asCharBuffer());
        } else if (arg instanceof LongBuffer) {
            ((LongBuffer) arg).duplicate().put(t.asLongBuffer());
        } else if (arg instanceof DoubleBuffer) {
            ((DoubleBuffer) arg).duplicate().put(t.asDoubleBuffer());
        }
    }

    private static long bytePosition(Buffer b) {
        if (b instanceof ByteBuffer) {
            return b.position();
        }
        if (b instanceof IntBuffer || b instanceof FloatBuffer) {
            return (long) b.position() * 4L;
        }
        if (b instanceof ShortBuffer || b instanceof CharBuffer) {
            return (long) b.position() * 2L;
        }
        if (b instanceof LongBuffer || b instanceof DoubleBuffer) {
            return (long) b.position() * 8L;
        }
        return 0L;
    }

    private static ByteBuffer copyToDirect(Buffer b) {
        if (b instanceof ByteBuffer) {
            ByteBuffer src = ((ByteBuffer) b).duplicate();
            int n = src.remaining();
            ByteBuffer t = ByteBuffer.allocateDirect(n).order(ByteOrder.nativeOrder());
            t.put(src);
            t.rewind();
            return t;
        }
        if (b instanceof IntBuffer) {
            IntBuffer src = ((IntBuffer) b).duplicate();
            int n = src.remaining();
            ByteBuffer t = ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder());
            t.asIntBuffer().put(src);
            return t;
        }
        if (b instanceof FloatBuffer) {
            FloatBuffer src = ((FloatBuffer) b).duplicate();
            int n = src.remaining();
            ByteBuffer t = ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder());
            t.asFloatBuffer().put(src);
            return t;
        }
        if (b instanceof ShortBuffer) {
            ShortBuffer src = ((ShortBuffer) b).duplicate();
            int n = src.remaining();
            ByteBuffer t = ByteBuffer.allocateDirect(n * 2).order(ByteOrder.nativeOrder());
            t.asShortBuffer().put(src);
            return t;
        }
        if (b instanceof CharBuffer) {
            CharBuffer src = ((CharBuffer) b).duplicate();
            int n = src.remaining();
            ByteBuffer t = ByteBuffer.allocateDirect(n * 2).order(ByteOrder.nativeOrder());
            t.asCharBuffer().put(src);
            return t;
        }
        if (b instanceof LongBuffer) {
            LongBuffer src = ((LongBuffer) b).duplicate();
            int n = src.remaining();
            ByteBuffer t = ByteBuffer.allocateDirect(n * 8).order(ByteOrder.nativeOrder());
            t.asLongBuffer().put(src);
            return t;
        }
        if (b instanceof DoubleBuffer) {
            DoubleBuffer src = ((DoubleBuffer) b).duplicate();
            int n = src.remaining();
            ByteBuffer t = ByteBuffer.allocateDirect(n * 8).order(ByteOrder.nativeOrder());
            t.asDoubleBuffer().put(src);
            return t;
        }
        return null;
    }
}
