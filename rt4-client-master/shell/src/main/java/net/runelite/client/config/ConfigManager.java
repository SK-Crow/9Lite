package net.runelite.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.awt.Color;
import java.awt.Dimension;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import javax.inject.Singleton;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.ConfigChanged;

/**
 * 9Lite configuration store.
 *
 * <p>RuneLite's ConfigManager is file-backed, supports per-account profiles and
 * syncs through its account service. This keeps the file-backed part and drops
 * the account parts: values live in a JSON file, config interfaces are
 * implemented with proxies whose defaults come from the interface's default
 * methods, and changes are published on the event bus.</p>
 *
 * <p>There is no profile or multi-account support; that is deliberate, 9Lite
 * has no account service.</p>
 */
@Singleton
public class ConfigManager {
	private static final String DEFAULT_PATH = "9lite-config.json";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final File file;
	// Swing panels read settings on the event thread while the game thread is
	// creating configs and saving values, so both maps have to tolerate that.
	private final Map<String, Map<String, String>> values = new ConcurrentSkipListMap<>();
	private final Map<Class<?>, Object> configs = new ConcurrentHashMap<>();
	private EventBus eventBus;

	public ConfigManager() {
		this(new File(System.getProperty("9lite.config", DEFAULT_PATH)));
	}

	public ConfigManager(File file) {
		this.file = file;
		load();
	}

	public void setEventBus(EventBus eventBus) {
		this.eventBus = eventBus;
	}

	public File getFile() {
		return file;
	}

	@SuppressWarnings("unchecked")
	public <T extends Config> T getConfig(Class<T> configClass) {
		return (T) configs.computeIfAbsent(configClass, this::createProxy);
	}

	public String getConfiguration(String group, String key) {
		Map<String, String> groupValues = values.get(group);
		return groupValues == null ? null : groupValues.get(key);
	}

	@SuppressWarnings("unchecked")
	public <T> T getConfiguration(String group, String key, Class<T> type) {
		String raw = getConfiguration(group, key);
		return raw == null ? null : (T) convert(raw, type);
	}

	public void setConfiguration(String group, String key, String value) {
		if (value == null) {
			unsetConfiguration(group, key);
			return;
		}
		String old = getConfiguration(group, key);
		values.computeIfAbsent(group, unused -> new ConcurrentSkipListMap<>()).put(key, value);
		save();
		post(group, key, old, value);
	}

	public void setConfiguration(String group, String key, Object value) {
		if (value == null) {
			unsetConfiguration(group, key);
			return;
		}
		setConfiguration(group, key, toStored(value));
	}

	public void unsetConfiguration(String group, String key) {
		String old = getConfiguration(group, key);
		Map<String, String> groupValues = values.get(group);
		if (groupValues == null || groupValues.remove(key) == null) {
			return;
		}
		if (groupValues.isEmpty()) {
			values.remove(group);
		}
		save();
		post(group, key, old, null);
	}

	private void post(String group, String key, String old, String value) {
		if (eventBus != null && !java.util.Objects.equals(old, value)) {
			ConfigChanged event = new ConfigChanged();
			event.setGroup(group);
			event.setKey(key);
			event.setOldValue(old);
			event.setNewValue(value);
			eventBus.post(event);
		}
	}

	private void load() {
		if (!file.isFile()) {
			return;
		}
		try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
			Map<String, Map<String, String>> loaded =
				GSON.fromJson(reader, new TypeToken<Map<String, Map<String, String>>>() { }.getType());
			if (loaded != null) {
				values.putAll(loaded);
			}
		} catch (IOException | RuntimeException ex) {
			System.err.println("Could not read " + file + ": " + ex);
		}
	}

	private void save() {
		try {
			File parent = file.getParentFile();
			if (parent != null) {
				Files.createDirectories(parent.toPath());
			}
			try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
				GSON.toJson(values, writer);
			}
		} catch (IOException ex) {
			System.err.println("Could not write " + file + ": " + ex);
		}
	}

	private Object createProxy(Class<?> configClass) {
		InvocationHandler handler = (proxy, method, args) -> {
			if (method.getDeclaringClass() == Object.class) {
				switch (method.getName()) {
					case "toString":
						return configClass.getSimpleName() + "Config";
					case "hashCode":
						return System.identityHashCode(proxy);
					case "equals":
						return proxy == args[0];
					default:
						return null;
				}
			}

			ConfigItem item = method.getAnnotation(ConfigItem.class);
			if (item != null) {
				String group = groupOf(configClass);

				// A config interface can declare a setter beside its getter under
				// the same key, which is how RuneLite's ground item lists let the
				// plugin rewrite its own list. RuneLite's proxy stores the
				// argument; this one used to drop it, so the ground items
				// "hide item" action changed nothing.
				if (args != null) {
					if (args.length != 1) {
						throw new IllegalArgumentException("Invalid arguments to configuration method " + method.getName());
					}
					if (args[0] == null) {
						unsetConfiguration(group, item.keyName());
					} else {
						setConfiguration(group, item.keyName(), toStored(args[0]));
					}
					return null;
				}

				String raw = getConfiguration(group, item.keyName());
				if (raw != null) {
					try {
						Object converted = convert(raw, method.getReturnType());
						if (converted != null) {
							return converted;
						}
					} catch (RuntimeException ex) {
						// A value written by an older build may no longer parse (an
						// enum that lost a constant, for example). Fall through to
						// the interface default instead of failing the caller.
						System.err.println("Ignoring stored " + group + "." + item.keyName() + ": " + ex);
					}
				}
			}

			if (method.isDefault()) {
				MethodHandles.Lookup lookup = MethodHandles.privateLookupIn(configClass, MethodHandles.lookup());
				return lookup.unreflectSpecial(method, configClass).bindTo(proxy).invokeWithArguments(args);
			}

			return defaultValue(method.getReturnType());
		};

		return Proxy.newProxyInstance(configClass.getClassLoader(), new Class<?>[]{configClass}, handler);
	}

	private static String groupOf(Class<?> configClass) {
		ConfigGroup group = configClass.getAnnotation(ConfigGroup.class);
		return group == null ? configClass.getSimpleName() : group.value();
	}

	private static Object defaultValue(Class<?> type) {
		if (!type.isPrimitive()) {
			return null;
		}
		if (type == boolean.class) {
			return false;
		}
		if (type == char.class) {
			return '\0';
		}
		return 0;
	}

	private static Object convert(String raw, Class<?> type) {
		if (type == String.class || type == Object.class) {
			return raw;
		}
		if (type == boolean.class || type == Boolean.class) {
			// Boolean.parseBoolean answers false for everything that is not
			// "true", so a hand-edited "maybe" (or a stray 1) silently turned a
			// setting off with no trace. Treat anything that is neither spelling
			// as unreadable and let the interface default stand, like the other
			// types, so the caller logs it.
			if (!"true".equalsIgnoreCase(raw) && !"false".equalsIgnoreCase(raw)) {
				throw new IllegalArgumentException("not a boolean (\"" + raw + "\")");
			}
			return Boolean.parseBoolean(raw);
		}
		if (type == int.class || type == Integer.class) {
			return Integer.parseInt(raw);
		}
		if (type == long.class || type == Long.class) {
			return Long.parseLong(raw);
		}
		if (type == float.class || type == Float.class) {
			return Float.parseFloat(raw);
		}
		if (type == double.class || type == Double.class) {
			return Double.parseDouble(raw);
		}
		if (type.isEnum()) {
			try {
				return Enum.valueOf(type.asSubclass(Enum.class), raw);
			} catch (IllegalArgumentException ex) {
				// Older builds stored the display text (an enum's toString, e.g.
				// "Keep window size") instead of its constant name. Read those
				// back rather than losing the setting.
				for (Object constant : type.getEnumConstants()) {
					if (constant.toString().equals(raw)) {
						return constant;
					}
				}
				throw ex;
			}
		}
		if (type == Dimension.class) {
			String[] parts = raw.split("x");
			return new Dimension(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
		}
		if (type == Color.class) {
			// Stored as eight hex digits with alpha (toStored), so the top bit is
			// usually set and does not fit an int literal.
			return new Color((int) Long.parseLong(raw, 16), true);
		}
		if (type == Keybind.class || type == ModifierlessKeybind.class) {
			// RuneLite's Keybind format: keyCode:modifiers.
			String[] parts = raw.split(":");
			int code = Integer.parseInt(parts[0]);
			int modifiers = Integer.parseInt(parts[1]);
			return type == ModifierlessKeybind.class
				? new ModifierlessKeybind(code, modifiers)
				: new Keybind(code, modifiers);
		}
		return null;
	}

	private static String toStored(Object value) {
		// Enums are stored by constant name, which is what convert() looks up.
		// Their toString() is often display text ("Keep window size"), and
		// storing that made every dropdown choice fall back to its default on
		// the next read.
		if (value instanceof Enum) {
			return ((Enum<?>) value).name();
		}
		if (value instanceof Dimension) {
			Dimension dimension = (Dimension) value;
			return dimension.width + "x" + dimension.height;
		}
		if (value instanceof Color) {
			Color color = (Color) value;
			return String.format("%08x", color.getRGB());
		}
		if (value instanceof Keybind) {
			Keybind keybind = (Keybind) value;
			return keybind.getKeyCode() + ":" + keybind.getModifiers();
		}
		return String.valueOf(value);
	}
}
