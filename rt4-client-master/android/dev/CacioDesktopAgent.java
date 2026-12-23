import java.lang.reflect.Field;
import sun.misc.Unsafe;

/**
 * Premain agent for the Phase 0 desktop dry run.
 *
 * Installs Caciocavallo's toolkit, virtual graphics environment and surface manager
 * before any 9Lite code can touch AWT/Swing. Stock Caciocavallo 1.18 either needs
 * ByteBuddy to intercept GraphicsEnvironment creation or has to be started as a
 * Java agent before AWT loads; this agent does the same with reflection only.
 */
public final class CacioDesktopAgent {
    private static Unsafe unsafe;

    private CacioDesktopAgent() {
    }

    public static void premain(String args) throws Exception {
        Field theUnsafe = Unsafe.class.getDeclaredField("theUnsafe");
        theUnsafe.setAccessible(true);
        unsafe = (Unsafe) theUnsafe.get(null);

        Class<?> geClass = Class.forName("java.awt.GraphicsEnvironment");
        setStaticField(geClass.getDeclaredField("headless"), Boolean.FALSE);
        setStaticField(geClass.getDeclaredField("defaultHeadless"), Boolean.FALSE);

        Class<?> toolkitClass = Class.forName("java.awt.Toolkit");
        Class<?> ctcToolkitClass = Class.forName("com.github.caciocavallosilano.cacio.ctc.CTCToolkit");
        Object ctcToolkit = ctcToolkitClass.getDeclaredConstructor().newInstance();
        setStaticField(toolkitClass.getDeclaredField("toolkit"), ctcToolkit);

        Class<?> localGeClass = Class.forName("java.awt.GraphicsEnvironment$LocalGE");
        Class<?> ctcGeClass = Class.forName("com.github.caciocavallosilano.cacio.ctc.CTCGraphicsEnvironment");
        Object ctcGe = ctcGeClass.getDeclaredConstructor().newInstance();
        setStaticField(localGeClass.getDeclaredField("INSTANCE"), ctcGe);

        // The default JDK graphics environment installed UnixSurfaceManagerFactory when
        // GraphicsEnvironment initialised. Point the factory at Cacio's virtual buffers.
        Class<?> surfaceFactoryClass = Class.forName("sun.java2d.SurfaceManagerFactory");
        Class<?> ctcFactoryClass = Class.forName(
            "com.github.caciocavallosilano.cacio.ctc.CTCSurfaceManagerFactory");
        Object ctcFactory = ctcFactoryClass.getDeclaredConstructor().newInstance();
        setStaticField(surfaceFactoryClass.getDeclaredField("instance"), ctcFactory);

        String fontManager = System.getProperty("cacio.font.fontmanager");
        if (fontManager != null) {
            Class<?> util = Class.forName("com.github.caciocavallosilano.cacio.ctc.FontManagerUtil");
            util.getMethod("setFontManager", String.class).invoke(null, fontManager);
        }
    }

    private static void setStaticField(Field field, Object value) throws Exception {
        field.setAccessible(true);
        Object base = unsafe.staticFieldBase(field);
        long offset = unsafe.staticFieldOffset(field);
        unsafe.putObject(base, offset, value);
    }
}
