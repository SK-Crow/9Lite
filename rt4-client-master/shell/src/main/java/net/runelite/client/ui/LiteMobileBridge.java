/*
 * 9Lite (BSD-2-Clause). Not RuneLite code.
 *
 * Bridge from the Android native screens to the real plugin manager and config
 * store. The desktop entry point publishes the live manager and config manager
 * here, and the Android shim calls these methods over a loopback control port
 * (see android/shim/.../ControlServer.java and PluginsActivity.java).
 *
 * The metadata comes from the same @ConfigItem / @ConfigSection annotations
 * and default methods that LiteConfigPanel reads, so the phone shows the real
 * plugin list and settings, not a copy.
 */
package net.runelite.client.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.DynamicRange;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.ModifierlessKeybind;
import net.runelite.client.config.Range;
import net.runelite.client.config.ResettableConfig;
import net.runelite.client.plugins.lite.LitePluginManager;
import net.runelite.client.plugins.lite.LitePluginManager.PluginEntry;

public final class LiteMobileBridge
{
	private static volatile ConfigManager configManager;
	private static volatile LitePluginManager pluginManager;

	private LiteMobileBridge()
	{
	}

	/** Called by LiteUI once the real plugin and config managers exist. */
	public static void install(ConfigManager configs, LitePluginManager plugins)
	{
		configManager = configs;
		pluginManager = plugins;
	}

	public static boolean isReady()
	{
		return configManager != null && pluginManager != null;
	}

	// ---- data sent to the phone ------------------------------------------------

	public static final class PluginInfo
	{
		public String id;
		public String name;
		public String description;
		public boolean enabled;
		public boolean hasConfig;
		public boolean hasPanel;
		public boolean resettable;
	}

	public static final class OptionInfo
	{
		public String value;
		public String label;
	}

	public static final class ItemInfo
	{
		public String group;
		public String key;
		public String name;
		public String description;
		/** bool, int, double, string, enum, color, dimension, keybind or unsupported */
		public String type;
		public String value;
		/** Optional friendly text for read-only items (keybinds). */
		public String display;
		public boolean secret;
		public double min;
		public double max;
		public List<OptionInfo> options;
	}

	public static final class BlockInfo
	{
		/** "item" or "section" */
		public String type;
		public String name;
		public String description;
		public ItemInfo item;
		public List<ItemInfo> items;
	}

	public static final class GroupInfo
	{
		public String group;
		public String title;
		public List<BlockInfo> blocks;
	}

	public static final class PluginDetail
	{
		public PluginInfo plugin;
		public List<GroupInfo> groups;
	}

	// ---- calls from the control server -----------------------------------------

	public static List<PluginInfo> listPlugins()
	{
		LitePluginManager manager = pluginManager;
		List<PluginInfo> out = new ArrayList<>();
		if (manager == null)
		{
			return out;
		}
		for (PluginEntry entry : manager.getEntries())
		{
			out.add(pluginInfo(manager, entry));
		}
		out.sort(Comparator.comparing(info -> info.name == null ? "" : info.name.toLowerCase()));
		return out;
	}

	public static PluginDetail getPlugin(String id)
	{
		LitePluginManager manager = pluginManager;
		ConfigManager configs = configManager;
		if (manager == null || configs == null)
		{
			return null;
		}
		PluginEntry entry = manager.getEntry(id);
		if (entry == null)
		{
			return null;
		}
		PluginDetail detail = new PluginDetail();
		detail.plugin = pluginInfo(manager, entry);
		detail.groups = new ArrayList<>();
		List<Class<? extends Config>> classes = entry.getConfigClasses();
		if (classes != null)
		{
			for (Class<? extends Config> type : classes)
			{
				detail.groups.add(groupInfo(configs, type));
			}
		}
		return detail;
	}

	/** Stores one setting already in its stored form. Returns null on success, or an error. */
	public static String setValue(String group, String key, String value)
	{
		ConfigManager configs = configManager;
		LitePluginManager manager = pluginManager;
		if (configs == null || manager == null)
		{
			return "client is not ready";
		}
		Descriptor descriptor = findDescriptor(manager, group, key);
		if (descriptor == null)
		{
			return "unknown setting " + group + "." + key;
		}
		Object config = configs.getConfig(descriptor.configClass);
		String stored = normalize(descriptor, config, value);
		if (stored == null)
		{
			return "invalid value for " + group + "." + key;
		}
		String error = onEdt(() -> configs.setConfiguration(group, key, stored));
		return error;
	}

	/** The current stored value of one setting, in stored form. */
	public static String readValue(String group, String key)
	{
		ConfigManager configs = configManager;
		LitePluginManager manager = pluginManager;
		if (configs == null || manager == null)
		{
			return null;
		}
		Descriptor descriptor = findDescriptor(manager, group, key);
		if (descriptor == null)
		{
			return null;
		}
		try
		{
			Object config = configs.getConfig(descriptor.configClass);
			Object current = descriptor.method.invoke(config);
			Class<?> type = descriptor.method.getReturnType();
			if (type == boolean.class || type == Boolean.class)
			{
				return Boolean.TRUE.equals(current) ? "true" : "false";
			}
			if (type == Color.class)
			{
				Color colour = current instanceof Color ? (Color) current : Color.WHITE;
				return String.format("%08x", colour.getRGB());
			}
			if (type.isEnum())
			{
				return current instanceof Enum ? ((Enum<?>) current).name() : "";
			}
			if (type == Dimension.class)
			{
				Dimension size = current instanceof Dimension ? (Dimension) current : new Dimension(0, 0);
				return size.width + "x" + size.height;
			}
			if (type == Keybind.class || type == ModifierlessKeybind.class)
			{
				Keybind bind = current == null ? Keybind.NOT_SET : (Keybind) current;
				return bind.getKeyCode() + ":" + bind.getModifiers();
			}
			return current == null ? "" : String.valueOf(current);
		}
		catch (ReflectiveOperationException | RuntimeException ex)
		{
			return null;
		}
	}

	/** Puts every option of a resettable plugin back to its default. */
	public static String resetPlugin(String id)
	{
		LitePluginManager manager = pluginManager;
		ConfigManager configs = configManager;
		if (manager == null || configs == null)
		{
			return "client is not ready";
		}
		PluginEntry entry = manager.getEntry(id);
		if (entry == null)
		{
			return "unknown plugin " + id;
		}
		List<Class<? extends Config>> classes = entry.getConfigClasses();
		if (classes == null || !(classes.size() == 1 && ResettableConfig.class.isAssignableFrom(classes.get(0))))
		{
			return "this plugin has no reset";
		}
		Class<? extends Config> type = classes.get(0);
		String group = groupOf(type);
		return onEdt(() -> {
			for (Method method : type.getMethods())
			{
				ConfigItem item = method.getAnnotation(ConfigItem.class);
				if (item != null)
				{
					configs.unsetConfiguration(group, item.keyName());
				}
			}
		});
	}

	public static String setEnabled(String id, boolean enabled)
	{
		LitePluginManager manager = pluginManager;
		if (manager == null)
		{
			return "client is not ready";
		}
		PluginEntry entry = manager.getEntry(id);
		if (entry == null)
		{
			return "unknown plugin " + id;
		}
		return onEdt(() -> manager.setEnabled(entry, enabled));
	}

	/** Runs a change on the Swing thread, like the desktop controls do. */
	private static String onEdt(Runnable action)
	{
		try
		{
			if (EventQueue.isDispatchThread())
			{
				action.run();
			}
			else
			{
				AtomicReference<Throwable> failure = new AtomicReference<>();
				EventQueue.invokeAndWait(() -> {
					try
					{
						action.run();
					}
					catch (Throwable t)
					{
						failure.set(t);
					}
				});
				if (failure.get() != null)
				{
					return String.valueOf(failure.get().getMessage());
				}
			}
			return null;
		}
		catch (Throwable t)
		{
			return String.valueOf(t.getMessage());
		}
	}

	// ---- metadata --------------------------------------------------------------

	private static PluginInfo pluginInfo(LitePluginManager manager, PluginEntry entry)
	{
		PluginInfo info = new PluginInfo();
		info.id = entry.getId();
		info.name = entry.getName();
		info.description = entry.getDescription();
		info.enabled = manager.isEnabled(entry);
		List<Class<? extends Config>> classes = entry.getConfigClasses();
		info.hasConfig = classes != null && !classes.isEmpty();
		info.hasPanel = entry.getPanel() != null;
		info.resettable = info.hasConfig && classes.size() == 1
			&& ResettableConfig.class.isAssignableFrom(classes.get(0));
		return info;
	}

	private static GroupInfo groupInfo(ConfigManager configs, Class<? extends Config> type)
	{
		GroupInfo group = new GroupInfo();
		group.group = groupOf(type);
		group.title = configTitle(type);
		group.blocks = new ArrayList<>();
		Config config;
		try
		{
			config = configs.getConfig(type);
		}
		catch (RuntimeException ex)
		{
			return group;
		}
		List<Method> items = sortedItems(type);
		List<Section> sections = sections(type);
		List<BlockInfo> blocks = new ArrayList<>();

		for (Method method : items)
		{
			ConfigItem item = method.getAnnotation(ConfigItem.class);
			if (findSection(sections, item.section()) != null)
			{
				continue;
			}
			ItemInfo info = itemInfo(config, group.group, method, item);
			if (info != null)
			{
				BlockInfo block = new BlockInfo();
				block.type = "item";
				block.name = item.name();
				block.item = info;
				block.items = new ArrayList<>();
				block.items.add(info);
				blocks.add(block);
			}
		}

		for (Section section : sections)
		{
			BlockInfo block = new BlockInfo();
			block.type = "section";
			block.name = section.name;
			block.description = section.description;
			block.items = new ArrayList<>();
			for (Method method : items)
			{
				ConfigItem item = method.getAnnotation(ConfigItem.class);
				if (!section.key.equals(item.section()))
				{
					continue;
				}
				ItemInfo info = itemInfo(config, group.group, method, item);
				if (info != null)
				{
					block.items.add(info);
				}
			}
			blocks.add(block);
		}

		group.blocks = blocks;
		return group;
	}

	private static ItemInfo itemInfo(Config config, String group, Method method, ConfigItem item)
	{
		Object current;
		try
		{
			current = method.invoke(config);
		}
		catch (ReflectiveOperationException ex)
		{
			return null;
		}
		Class<?> type = method.getReturnType();
		ItemInfo info = new ItemInfo();
		info.group = group;
		info.key = item.keyName();
		info.name = item.name();
		info.description = item.description();
		info.secret = item.secret();

		if (type == boolean.class || type == Boolean.class)
		{
			info.type = "bool";
			info.value = Boolean.TRUE.equals(current) ? "true" : "false";
		}
		else if (type == int.class || type == Integer.class)
		{
			info.type = "int";
			int[] range = intRange(config, method, item);
			info.min = range[0];
			info.max = range[1];
			int value = current == null ? 0 : (Integer) current;
			info.value = String.valueOf(value);
		}
		else if (type == double.class || type == Double.class)
		{
			info.type = "double";
			Range range = method.getAnnotation(Range.class);
			info.min = range == null ? 0.0d : range.min();
			info.max = range == null ? Double.MAX_VALUE : range.max();
			double value = current == null ? 0.0d : (Double) current;
			info.value = String.valueOf(value);
		}
		else if (type.isEnum())
		{
			info.type = "enum";
			info.options = new ArrayList<>();
			for (Object constant : type.getEnumConstants())
			{
				OptionInfo option = new OptionInfo();
				option.value = ((Enum<?>) constant).name();
				option.label = String.valueOf(constant);
				info.options.add(option);
			}
			info.value = current instanceof Enum ? ((Enum<?>) current).name() : "";
		}
		else if (type == Color.class)
		{
			info.type = "color";
			Color colour = current instanceof Color ? (Color) current : Color.WHITE;
			info.value = String.format("%08x", colour.getRGB());
		}
		else if (type == Dimension.class)
		{
			info.type = "dimension";
			Dimension size = current instanceof Dimension ? (Dimension) current : new Dimension(0, 0);
			info.value = size.width + "x" + size.height;
		}
		else if (type == Keybind.class || type == ModifierlessKeybind.class)
		{
			info.type = "keybind";
			Keybind bind = current == null ? Keybind.NOT_SET : (Keybind) current;
			info.value = bind.getKeyCode() + ":" + bind.getModifiers();
			info.display = bind.toString();
		}
		else if (type == String.class)
		{
			info.type = "string";
			info.value = current == null ? "" : current.toString();
		}
		else
		{
			info.type = "unsupported";
			info.value = current == null ? "" : String.valueOf(current);
			info.display = info.value;
		}
		return info;
	}

	private static final class Descriptor
	{
		private final Class<? extends Config> configClass;
		private final Method method;
		private final ConfigItem item;

		private Descriptor(Class<? extends Config> configClass, Method method, ConfigItem item)
		{
			this.configClass = configClass;
			this.method = method;
			this.item = item;
		}
	}

	private static Descriptor findDescriptor(LitePluginManager manager, String group, String key)
	{
		if (group == null || key == null)
		{
			return null;
		}
		for (PluginEntry entry : manager.getEntries())
		{
			List<Class<? extends Config>> classes = entry.getConfigClasses();
			if (classes == null)
			{
				continue;
			}
			for (Class<? extends Config> type : classes)
			{
				if (!group.equals(groupOf(type)))
				{
					continue;
				}
				for (Method method : type.getMethods())
				{
					ConfigItem item = method.getAnnotation(ConfigItem.class);
					if (item != null && key.equals(item.keyName()) && method.getParameterCount() == 0)
					{
						return new Descriptor(type, method, item);
					}
				}
			}
		}
		return null;
	}

	/** Validates and normalizes a stored string, or returns null if it is not valid. */
	private static String normalize(Descriptor descriptor, Object config, String value)
	{
		if (value == null)
		{
			return null;
		}
		Class<?> type = descriptor.method.getReturnType();
		try
		{
			if (type == boolean.class || type == Boolean.class)
			{
				if (!"true".equals(value) && !"false".equals(value))
				{
					return null;
				}
				return value;
			}
			if (type == int.class || type == Integer.class)
			{
				int[] range = intRange(config, descriptor.method, descriptor.item);
				int parsed = Integer.parseInt(value.trim());
				parsed = Math.max(range[0], Math.min(range[1], parsed));
				return String.valueOf(parsed);
			}
			if (type == double.class || type == Double.class)
			{
				Range range = descriptor.method.getAnnotation(Range.class);
				double min = range == null ? 0.0d : range.min();
				double max = range == null ? Double.MAX_VALUE : range.max();
				double parsed = Double.parseDouble(value.trim());
				if (Double.isNaN(parsed) || Double.isInfinite(parsed))
				{
					return null;
				}
				parsed = Math.max(min, Math.min(max, parsed));
				return String.valueOf(parsed);
			}
			if (type.isEnum())
			{
				for (Object constant : type.getEnumConstants())
				{
					if (((Enum<?>) constant).name().equals(value))
					{
						return value;
					}
				}
				return null;
			}
			if (type == Color.class)
			{
				String hex = value.trim();
				if (hex.startsWith("#"))
				{
					hex = hex.substring(1);
				}
				if (hex.length() == 6)
				{
					hex = "ff" + hex;
				}
				if (!hex.matches("[0-9a-fA-F]{8}"))
				{
					return null;
				}
				return hex.toLowerCase();
			}
			if (type == Dimension.class)
			{
				String[] parts = value.trim().toLowerCase().split("x");
				if (parts.length != 2)
				{
					return null;
				}
				int w = Integer.parseInt(parts[0].trim());
				int h = Integer.parseInt(parts[1].trim());
				if (w < 0 || h < 0)
				{
					return null;
				}
				return w + "x" + h;
			}
			if (type == Keybind.class || type == ModifierlessKeybind.class)
			{
				String[] parts = value.trim().split(":");
				if (parts.length != 2)
				{
					return null;
				}
				Integer.parseInt(parts[0].trim());
				Integer.parseInt(parts[1].trim());
				return parts[0].trim() + ":" + parts[1].trim();
			}
			if (type == String.class)
			{
				return value;
			}
		}
		catch (RuntimeException ex)
		{
			return null;
		}
		return null;
	}

	private static int[] intRange(Object config, Method method, ConfigItem item)
	{
		Range range = method.getAnnotation(Range.class);
		int min = range == null ? 0 : range.min();
		int max = range == null ? Integer.MAX_VALUE : range.max();
		if (config instanceof DynamicRange)
		{
			int[] bounds = ((DynamicRange) config).bounds(item.keyName());
			if (bounds != null && bounds.length == 2 && bounds[0] <= bounds[1])
			{
				min = bounds[0];
				max = bounds[1];
			}
		}
		return new int[]{min, max};
	}

	private static String groupOf(Class<? extends Config> configClass)
	{
		ConfigGroup group = configClass.getAnnotation(ConfigGroup.class);
		return group == null ? configClass.getSimpleName() : group.value();
	}

	private static String configTitle(Class<?> type)
	{
		String name = type.getSimpleName();
		if (name.endsWith("Config"))
		{
			name = name.substring(0, name.length() - 6);
		}
		StringBuilder out = new StringBuilder(name.length() + 4);
		for (int i = 0; i < name.length(); i++)
		{
			char c = name.charAt(i);
			if (i > 0 && Character.isUpperCase(c))
			{
				out.append(' ');
			}
			out.append(c);
		}
		return out.toString();
	}

	private static List<Method> sortedItems(Class<? extends Config> type)
	{
		List<Method> items = new ArrayList<>();
		for (Method method : type.getMethods())
		{
			ConfigItem item = method.getAnnotation(ConfigItem.class);
			if (item != null && !item.hidden() && method.getParameterCount() == 0)
			{
				items.add(method);
			}
		}
		items.sort(Comparator
			.comparingInt((Method m) -> m.getAnnotation(ConfigItem.class).position())
			.thenComparing(m -> m.getAnnotation(ConfigItem.class).name()));
		return items;
	}

	private static final class Section
	{
		private final String key;
		private final String name;
		private final String description;
		private final int position;

		private Section(String key, ConfigSection section)
		{
			this.key = key;
			this.name = section.name();
			this.description = section.description();
			this.position = section.position();
		}
	}

	private static List<Section> sections(Class<? extends Config> type)
	{
		List<Section> sections = new ArrayList<>();
		for (Field field : type.getDeclaredFields())
		{
			ConfigSection annotation = field.getAnnotation(ConfigSection.class);
			if (annotation == null || field.getType() != String.class)
			{
				continue;
			}
			try
			{
				sections.add(new Section(String.valueOf(field.get(null)), annotation));
			}
			catch (IllegalAccessException ex)
			{
				// interface constants are readable
			}
		}
		sections.sort(Comparator
			.comparingInt((Section s) -> s.position)
			.thenComparing(s -> s.name));
		return sections;
	}

	private static Section findSection(List<Section> sections, String key)
	{
		for (Section section : sections)
		{
			if (section.key.equals(key))
			{
				return section;
			}
		}
		return null;
	}
}
