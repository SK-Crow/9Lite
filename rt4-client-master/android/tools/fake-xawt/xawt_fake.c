/*
 * Fake libawt_xawt.so for the Android (bionic) OpenJDK 17 JRE used by the embedded 9Lite JVM.
 *
 * Adapted from RuneMobile android/dev-tools/fake-xawt/xawt_fake.c (BSD-2-Clause) and
 * runelite-mobile xawt_fake.c.
 *
 * The Android OpenJDK image ships libawt.so and libawt_headless.so but no libawt_xawt.so.
 * java.awt.Toolkit.<clinit> does System.loadLibrary("awt_xawt"), and several headful AWT
 * classes call native initIDs that only the real X11 libawt_xawt provides. Caciocavallo
 * installs pure-Java peers, so the X11 native code is never used: no-op stubs are enough.
 *
 * DT_NEEDED libawt_headless.so keeps its real Font initIDs reachable through bionic's
 * dlsym dependency search. Symbols provided by libawt.so / libawt_headless.so are NOT
 * stubbed here (Color, Dimension, Rectangle, FontMetrics, Toolkit, event_MouseEvent, ...).
 */
#include <stdint.h>

#define INITIDS(cls) void Java_java_awt_##cls##_initIDs(void *env, void *clazz) {}
#define EVTINITIDS(cls) void Java_java_awt_event_##cls##_initIDs(void *env, void *clazz) {}

/* Headful java.awt component family missing from libawt + libawt_headless. */
INITIDS(Component)
INITIDS(Container)
INITIDS(Window)
INITIDS(Frame)
INITIDS(Dialog)
INITIDS(Button)
INITIDS(Checkbox)
INITIDS(Scrollbar)
INITIDS(ScrollPane)
INITIDS(TextArea)
INITIDS(TextField)
INITIDS(Menu)
INITIDS(MenuItem)
INITIDS(MenuComponent)
INITIDS(FileDialog)
INITIDS(Cursor)
INITIDS(Event)
INITIDS(AWTEvent)
INITIDS(Insets)
INITIDS(KeyboardFocusManager)
INITIDS(TrayIcon)

/* Headful java.awt.event family (MouseEvent is in libawt). */
EVTINITIDS(InputEvent)
EVTINITIDS(KeyEvent)

/* Other headful natives reachable when realizing components / pumping the EDT. */
void Java_java_awt_Cursor_finalizeImpl(void *env, void *clazz, long long pData) {}
void Java_java_awt_AWTEvent_nativeSetSource(void *env, void *self, void *peer) {}
void Java_sun_awt_SunToolkit_closeSplashScreen(void *env, void *clazz) {}

/* UNIXToolkit GTK probes: return "no GTK". */
unsigned char Java_sun_awt_UNIXToolkit_check_1gtk(void *env, void *self, int v, unsigned char vb) { return 0; }
int           Java_sun_awt_UNIXToolkit_get_1gtk_1version(void *env, void *self) { return 1; }
unsigned char Java_sun_awt_UNIXToolkit_gtkCheckVersionImpl(void *env, void *self, int a, int b, int c) { return 0; }
unsigned char Java_sun_awt_UNIXToolkit_load_1gtk(void *env, void *self, int v, unsigned char vb) { return 0; }
unsigned char Java_sun_awt_UNIXToolkit_unload_1gtk(void *env, void *self) { return 0; }
void          Java_sun_awt_UNIXToolkit_nativeSync(void *env, void *self) {}

int32_t JNI_OnLoad(void *vm, void *reserved) {
    return 0x00010008; /* JNI_VERSION_1_8 */
}
