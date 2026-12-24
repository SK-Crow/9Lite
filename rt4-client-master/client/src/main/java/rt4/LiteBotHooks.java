package rt4;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * 9Lite: the bridge from the client to the optional BigBeefDick bot classes.
 *
 * <p>The bot sources are kept out of the repository ({@code .gitignore} excludes
 * {@code rt4/Bot*.java}), so a checkout without them must still compile and run.
 * Every hook from the client into the bot goes through here: the bot is simply
 * off when its classes are absent.</p>
 */
public final class LiteBotHooks {

	/** The bot's own/client test flag, or null when the bot sources are absent. */
	private static final Method IS_BOT = find("rt4.BotMode", "isBot");

	/** Each loop method looked up once; a null value means the class is absent. */
	private static final Map<String, Method> LOOPS = new HashMap<>();

	private LiteBotHooks() {
	}

	private static Method find(String className, String methodName) {
		try {
			return Class.forName(className).getDeclaredMethod(methodName);
		} catch (ClassNotFoundException ex) {
			return null;
		} catch (LinkageError ex) {
			return null;
		} catch (NoSuchMethodException ex) {
			return null;
		}
	}

	/** True only in the bot's own client; false when the bot sources are absent. */
	public static boolean isBot() {
		if (IS_BOT == null) {
			return false;
		}
		try {
			return Boolean.TRUE.equals(IS_BOT.invoke(null));
		} catch (IllegalAccessException ex) {
			return false;
		} catch (InvocationTargetException ex) {
			throw rethrow(ex);
		}
	}

	/** Runs one bot loop, or does nothing when that bot class is absent. */
	public static void loop(String className) {
		Method loop;
		if (LOOPS.containsKey(className)) {
			loop = LOOPS.get(className);
		} else {
			loop = find("rt4." + className, "loop");
			LOOPS.put(className, loop);
		}
		if (loop == null) {
			return;
		}
		try {
			loop.invoke(null);
		} catch (IllegalAccessException ex) {
			// Not reachable from this package: leave the bot action off.
		} catch (InvocationTargetException ex) {
			throw rethrow(ex);
		}
	}

	private static RuntimeException rethrow(InvocationTargetException ex) {
		Throwable cause = ex.getCause();
		if (cause instanceof RuntimeException) {
			return (RuntimeException) cause;
		}
		if (cause instanceof Error) {
			throw (Error) cause;
		}
		return new RuntimeException(cause);
	}
}
