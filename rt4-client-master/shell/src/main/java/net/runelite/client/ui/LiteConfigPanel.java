/*
 * 9Lite configuration panel (not RuneLite code).
 *
 * Renders a config interface's @ConfigSection fields and @ConfigItem methods
 * with the vendored PluginPanel and ColorScheme, the way RuneLite's ConfigPanel
 * lays out a plugin's settings: sections in position order with their own
 * headings, collapsible, and the items of each section inside them. Colour
 * items open a colour chooser, with a transparency slider when the item is
 * annotated @Alpha, so the colours RuneLite's plugins expose can be changed.
 *
 * RuneLite's own ConfigPanel is not vendored yet: it depends on profiles, the
 * plugin hub and account sessions.
 */
package net.runelite.client.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JColorChooser;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.ModifierlessKeybind;
import net.runelite.client.config.Range;
import net.runelite.client.config.RuneLiteConfig;

public final class LiteConfigPanel extends PluginPanel {
	/** The size of a colour item's swatch, in pixels. */
	private static final int SWATCH_WIDTH = 44;
	private static final int SWATCH_HEIGHT = 14;

	public LiteConfigPanel(ConfigManager configManager) {
		this(configManager, RuneLiteConfig.class, "Configuration");
	}

	public LiteConfigPanel(ConfigManager configManager, Class<? extends Config> configClass, String titleText) {
		super();
		setLayout(new DynamicGridLayout(0, 1, 0, 6));

		JLabel title = new JLabel(titleText);
		title.setForeground(Color.WHITE);
		title.setFont(FontManager.getRunescapeBoldFont());
		add(title);

		Config config = configManager.getConfig(configClass);
		String group = groupOf(configClass);
		List<Method> items = sortedItems(configClass);
		List<Section> sections = sections(configClass);

		// Items that belong to no section sit at the top, as RuneLite's default
		// section does, and anything naming a section that does not exist joins
		// them rather than disappearing.
		addRows(configManager, config, group, withoutSection(items, sections), this);

		for (Section section : sections) {
			JPanel contents = new JPanel(new DynamicGridLayout(0, 1, 0, 5));
			contents.setBackground(ColorScheme.DARK_GRAY_COLOR);
			contents.setBorder(new EmptyBorder(0, 8, 0, 0));
			add(sectionHeader(section, contents));
			add(contents);
			addRows(configManager, config, group, inSection(items, section), contents);
		}
	}

	private void addRows(ConfigManager configManager, Object config, String group,
		List<Method> methods, JPanel parent) {
		for (Method method : methods) {
			ConfigItem item = method.getAnnotation(ConfigItem.class);
			JComponent control = control(configManager, config, group, method, item);
			if (control != null) {
				parent.add(row(item, control));
			}
		}
	}

	private static String groupOf(Class<? extends Config> configClass) {
		ConfigGroup group = configClass.getAnnotation(ConfigGroup.class);
		return group == null ? configClass.getSimpleName() : group.value();
	}

	private static List<Method> sortedItems(Class<? extends Config> configClass) {
		List<Method> items = new ArrayList<>();
		for (Method method : configClass.getMethods()) {
			ConfigItem item = method.getAnnotation(ConfigItem.class);
			if (item != null && !item.hidden() && method.getParameterCount() == 0) {
				items.add(method);
			}
		}
		// RuneLite orders by position and then by name.
		items.sort(Comparator
			.comparingInt((Method m) -> m.getAnnotation(ConfigItem.class).position())
			.thenComparing(m -> m.getAnnotation(ConfigItem.class).name()));
		return items;
	}

	private static List<Method> withoutSection(List<Method> items, List<Section> sections) {
		List<Method> result = new ArrayList<>();
		for (Method method : items) {
			String key = method.getAnnotation(ConfigItem.class).section();
			if (findSection(sections, key) == null) {
				result.add(method);
			}
		}
		return result;
	}

	private static List<Method> inSection(List<Method> items, Section section) {
		List<Method> result = new ArrayList<>();
		for (Method method : items) {
			if (section.key.equals(method.getAnnotation(ConfigItem.class).section())) {
				result.add(method);
			}
		}
		return result;
	}

	private static Section findSection(List<Section> sections, String key) {
		for (Section section : sections) {
			if (section.key.equals(key)) {
				return section;
			}
		}
		return null;
	}

	/** One of the config's {@code @ConfigSection} fields. */
	private static final class Section {
		private final String key;
		private final String name;
		private final String description;
		private final int position;
		private final boolean closedByDefault;

		private Section(String key, ConfigSection section) {
			this.key = key;
			this.name = section.name();
			this.description = section.description();
			this.position = section.position();
			this.closedByDefault = section.closedByDefault();
		}
	}

	/**
	 * The config's sections, in the order RuneLite shows them. A section's field
	 * value is the key its items name in {@code @ConfigItem(section = ...)}.
	 */
	private static List<Section> sections(Class<? extends Config> configClass) {
		List<Section> sections = new ArrayList<>();
		for (Field field : configClass.getDeclaredFields()) {
			ConfigSection annotation = field.getAnnotation(ConfigSection.class);
			if (annotation == null || field.getType() != String.class) {
				continue;
			}
			try {
				sections.add(new Section(String.valueOf(field.get(null)), annotation));
			} catch (IllegalAccessException ex) {
				// An interface constant is always readable; ignore anything else.
			}
		}
		sections.sort(Comparator
			.comparingInt((Section s) -> s.position)
			.thenComparing(s -> s.name));
		return sections;
	}

	private static JPanel sectionHeader(Section section, JPanel contents) {
		final boolean[] open = {!section.closedByDefault};
		contents.setVisible(open[0]);

		JPanel header = new JPanel(new BorderLayout(6, 0));
		header.setBackground(ColorScheme.DARK_GRAY_COLOR);

		JLabel arrow = new JLabel(open[0] ? "\u25be" : "\u25b8");
		arrow.setForeground(ColorScheme.BRAND_ORANGE);

		JLabel name = new JLabel(section.name);
		name.setFont(FontManager.getRunescapeBoldFont());
		name.setForeground(ColorScheme.BRAND_ORANGE);
		name.setToolTipText("<html>" + section.name + ":<br>" + section.description + "</html>");

		MouseAdapter toggle = new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				open[0] = !open[0];
				contents.setVisible(open[0]);
				arrow.setText(open[0] ? "\u25be" : "\u25b8");
				contents.getParent().revalidate();
				contents.getParent().repaint();
			}
		};
		arrow.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
		name.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
		arrow.addMouseListener(toggle);
		name.addMouseListener(toggle);

		header.add(arrow, BorderLayout.WEST);
		header.add(name, BorderLayout.CENTER);
		return header;
	}

	private static JComponent control(ConfigManager configManager, Object config, String group,
		Method method, ConfigItem item) {
		Class<?> type = method.getReturnType();
		Object current;
		try {
			current = method.invoke(config);
		} catch (ReflectiveOperationException ex) {
			return null;
		}

		if (type == boolean.class || type == Boolean.class) {
			JCheckBox box = new JCheckBox();
			box.setOpaque(false);
			box.setSelected(Boolean.TRUE.equals(current));
			box.addActionListener(event ->
				configManager.setConfiguration(group, item.keyName(), box.isSelected()));
			return box;
		}

		if (type == int.class || type == Integer.class) {
			int value = current == null ? 0 : (Integer) current;
			Range range = method.getAnnotation(Range.class);
			int min = range == null ? -100000 : range.min();
			int max = range == null ? 100000 : range.max();
			JSpinner spinner = new JSpinner(new SpinnerNumberModel(value, min, max, 1));
			spinner.addChangeListener(event ->
				configManager.setConfiguration(group, item.keyName(), spinner.getValue()));
			return spinner;
		}

		if (type == double.class || type == Double.class) {
			double value = current == null ? 0.0d : (Double) current;
			Range range = method.getAnnotation(Range.class);
			double min = range == null ? 0.0d : range.min();
			double max = range == null ? 100.0d : range.max();
			JSpinner spinner = new JSpinner(new SpinnerNumberModel(value, min, max, 0.1d));
			spinner.addChangeListener(event -> {
				Object selected = spinner.getValue();
				configManager.setConfiguration(group, item.keyName(),
					selected instanceof Number ? ((Number) selected).doubleValue() : value);
			});
			return spinner;
		}

		if (type == Color.class) {
			final Color initial = current instanceof Color ? (Color) current : Color.WHITE;
			final boolean alpha = method.isAnnotationPresent(Alpha.class);
			final Color[] colour = {initial};
			JButton swatch = new JButton();
			swatch.setBackground(ColorScheme.DARK_GRAY_COLOR);
			swatch.setIcon(swatch(initial));
			swatch.setToolTipText("<html>" + item.description() + "</html>");
			swatch.addActionListener(event -> {
				Color picked = pickColour(swatch, colour[0], alpha);
				if (picked == null) {
					return;
				}
				colour[0] = picked;
				configManager.setConfiguration(group, item.keyName(), picked);
				swatch.setIcon(swatch(picked));
			});
			return swatch;
		}

		if (type.isEnum()) {
			JComboBox<Object> combo = new JComboBox<>(type.getEnumConstants());
			combo.setSelectedItem(current);
			combo.setBackground(ColorScheme.DARK_GRAY_COLOR);
			combo.addActionListener(event -> {
				Object selected = combo.getSelectedItem();
				if (selected != null) {
					configManager.setConfiguration(group, item.keyName(), selected);
				}
			});
			return combo;
		}

		if (type == Keybind.class || type == ModifierlessKeybind.class) {
			Keybind keybind = current == null ? Keybind.NOT_SET : (Keybind) current;
			JButton button = new JButton(keybind.toString());
			button.setBackground(ColorScheme.DARK_GRAY_COLOR);
			button.addActionListener(event -> {
				button.setText("Press a key...");
				button.requestFocusInWindow();
				button.addKeyListener(new KeyAdapter() {
					@Override
					public void keyPressed(KeyEvent event) {
						if (event.getKeyCode() == KeyEvent.VK_ESCAPE) {
							button.removeKeyListener(this);
							button.setText(keybind.toString());
							return;
						}
						if (event.getKeyCode() == KeyEvent.VK_UNDEFINED) {
							return;
						}
						button.removeKeyListener(this);
						// ModifierlessKeybind drops the modifiers, as RuneLite's keybind control does.
						Keybind bound = type == ModifierlessKeybind.class
							? new ModifierlessKeybind(event)
							: new Keybind(event.getKeyCode(), event.getModifiersEx());
						configManager.setConfiguration(group, item.keyName(), bound);
						button.setText(bound.toString());
					}
				});
			});
			return button;
		}

		if (type == String.class) {
			JTextField field = new JTextField(current == null ? "" : current.toString());
			field.addActionListener(event ->
				configManager.setConfiguration(group, item.keyName(), field.getText()));
			return field;
		}

		if (type == Dimension.class) {
			Dimension dimension = (Dimension) current;
			JTextField field = new JTextField(dimension.width + "x" + dimension.height);
			field.addActionListener(event -> {
				String[] parts = field.getText().split("x");
				try {
					configManager.setConfiguration(group, item.keyName(),
						new Dimension(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim())));
				} catch (RuntimeException ignored) {
					field.setText(dimension.width + "x" + dimension.height);
				}
			});
			return field;
		}

		return null;
	}

	/**
	 * A swatch of the colour, drawn over a checkerboard so transparency is
	 * visible, the way RuneLite's colour items show theirs.
	 */
	private static ImageIcon swatch(Color colour) {
		BufferedImage image = new BufferedImage(SWATCH_WIDTH, SWATCH_HEIGHT, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = image.createGraphics();
		try {
			for (int y = 0; y < SWATCH_HEIGHT; y += 4) {
				for (int x = 0; x < SWATCH_WIDTH; x += 4) {
					graphics.setColor((x / 4 + y / 4) % 2 == 0 ? Color.LIGHT_GRAY : Color.GRAY);
					graphics.fillRect(x, y, 4, 4);
				}
			}
			graphics.setColor(colour);
			graphics.fillRect(0, 0, SWATCH_WIDTH, SWATCH_HEIGHT);
			graphics.setColor(Color.BLACK);
			graphics.drawRect(0, 0, SWATCH_WIDTH - 1, SWATCH_HEIGHT - 1);
		} finally {
			graphics.dispose();
		}
		return new ImageIcon(image);
	}

	/**
	 * The colour chooser. RuneLite's own colour picker has a transparency bar; this
	 * pairs the platform chooser with an alpha slider in the same dialog for items
	 * annotated {@code @Alpha}, and forces opaque colours for the rest, as
	 * RuneLite does.
	 */
	private static Color pickColour(Component parent, Color initial, boolean alpha) {
		JColorChooser chooser = new JColorChooser(initial);
		JSlider slider = new JSlider(0, 255, initial.getAlpha());
		if (alpha) {
			JPanel accessory = new JPanel(new BorderLayout(0, 4));
			accessory.add(new JLabel("Transparency"), BorderLayout.NORTH);
			accessory.add(slider, BorderLayout.CENTER);
			JPanel preview = new JPanel() {
				@Override
				protected void paintComponent(java.awt.Graphics g) {
					super.paintComponent(g);
					Color base = chooser.getColor();
					if (base == null) {
						return;
					}
					g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), slider.getValue()));
					g.fillRect(0, 0, getWidth(), getHeight());
				}
			};
			preview.setPreferredSize(new Dimension(120, 18));
			preview.setBorder(javax.swing.BorderFactory.createLineBorder(Color.BLACK));
			slider.addChangeListener(event -> preview.repaint());
			chooser.getSelectionModel().addChangeListener(event -> preview.repaint());
			accessory.add(preview, BorderLayout.SOUTH);
			chooser.setPreviewPanel(accessory);
		}

		JDialog dialog = JColorChooser.createDialog(parent, "Choose a colour", true, chooser,
			event -> {
			}, event -> chooser.setColor(initial));
		dialog.setVisible(true);

		Color picked = chooser.getColor();
		if (picked == null) {
			return null;
		}
		return new Color(picked.getRed(), picked.getGreen(), picked.getBlue(),
			alpha ? slider.getValue() : 255);
	}

	private static JPanel row(ConfigItem item, JComponent control) {
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setBackground(ColorScheme.DARK_GRAY_COLOR);

		JLabel label = new JLabel(item.name());
		label.setForeground(Color.LIGHT_GRAY);
		label.setToolTipText("<html>" + item.description() + "</html>");
		label.setVerticalAlignment(SwingConstants.CENTER);

		row.add(label, BorderLayout.CENTER);
		row.add(control, BorderLayout.EAST);
		return row;
	}
}
