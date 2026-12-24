package rt4;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Android-only: wraps the shell's LiteHooks listener so the touch highlights
 * and tap circles work in the APK without changing the shared client.
 *
 * The client calls LiteHooks.menuOptionClicked() before it runs a chosen menu
 * row and LiteHooks.drawOverlays() while the scene is drawn. The wrapper reads
 * the chosen MiniMenu row for the feedback, and draws the feedback after the
 * shell's overlays. Desktop builds have no shim jar, so nothing is wrapped.
 */
public final class AndroidTouchFeedbackHook {
    private AndroidTouchFeedbackHook() {
    }

    public static void install() {
        Thread watcher = new Thread(AndroidTouchFeedbackHook::watch,
            "9lite-touch-feedback-hook");
        watcher.setDaemon(true);
        watcher.start();
    }

    private static void watch() {
        try {
            Field field = LiteHooks.class.getDeclaredField("listener");
            field.setAccessible(true);
            while (true) {
                Object current = field.get(null);
                if (current instanceof LiteHooks.Listener && !isWrapped(current)) {
                    LiteHooks.Listener wrapper = (LiteHooks.Listener) Proxy.newProxyInstance(
                        LiteHooks.Listener.class.getClassLoader(),
                        new Class<?>[] {LiteHooks.Listener.class},
                        new Handler((LiteHooks.Listener) current));
                    if (field.get(null) == current) {
                        LiteHooks.setListener(wrapper);
                        System.out.println("[9lite-android] touch feedback hook installed");
                    }
                }
                Thread.sleep(50);
            }
        } catch (Throwable t) {
            System.err.println("[9lite-android] touch feedback hook failed: " + t);
        }
    }

    private static boolean isWrapped(Object listener) {
        if (!Proxy.isProxyClass(listener.getClass())) {
            return false;
        }
        return Proxy.getInvocationHandler(listener) instanceof Handler;
    }

    private static void onMenuOption(int index) {
        if (index < 0 || index >= MiniMenu.actions.length) {
            return;
        }
        final int actionCode;
        final short raw = MiniMenu.actions[index];
        final int action = raw;
        actionCode = action >= 2000 ? action - 2000 : action;
        final int keyInt = (int) MiniMenu.keys[index];
        final int arg1 = MiniMenu.intArgs1[index];
        final int arg2 = MiniMenu.intArgs2[index];
        // The right-click menu is still open while its row runs; a plain left
        // click runs with the menu closed, so only left clicks get a tap circle.
        final boolean fromMenu = Cs1ScriptRunner.isMenuOpen;
        MobileTouchFeedback.onAction(actionCode, keyInt, arg1, arg2, fromMenu);
    }

    private static final class Handler implements InvocationHandler {
        private final LiteHooks.Listener delegate;

        private Handler(LiteHooks.Listener delegate) {
            this.delegate = delegate;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            final String name = method.getName();
            try {
                Object result = invokeDelegate(method, args);
                if ("menuOptionClicked".equals(name) && args != null && args.length == 1
                    && args[0] instanceof Integer) {
                    try {
                        onMenuOption((Integer) args[0]);
                    } catch (Throwable ignored) {
                        // Feedback is cosmetic: never break the click itself.
                    }
                } else if ("drawOverlays".equals(name) && (args == null || args.length == 0)) {
                    try {
                        MobileTouchFeedback.draw();
                    } catch (Throwable ignored) {
                        // Feedback is cosmetic: never break the frame.
                    }
                }
                return result;
            } catch (InvocationTargetException ex) {
                throw ex.getCause();
            }
        }

        private Object invokeDelegate(Method method, Object[] args) throws Throwable {
            try {
                return method.invoke(delegate, args);
            } catch (InvocationTargetException ex) {
                throw ex.getCause();
            }
        }
    }
}
