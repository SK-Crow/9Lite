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
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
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
import javax.swing.JTextArea;
import javax.swing.JPasswordField;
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
import net.runelite.client.config.DynamicRange;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.ModifierlessKeybind;
import net.runelite.client.config.Range;
import net.runelite.client.config.ResettableConfig;
import net.runelite.client.config.RuneLiteConfig;

public final class LiteConfigPanel extends PluginPanel {
	/** The size of a colour item's swatch, in pixels. */
	private static final int SWATCH_WIDTH = 44;
	private static final int SWATCH_HEIGHT = 14;

	private final ConfigManager configManager;
	private final Class<? extends Config> configClass;
	private final List<Class<? extends Config>> configClasses;
	private final String titleText;
	/** Holds the rows, so the reset button can rebuild them in place. */
	private final JPanel body = new JPanel(new BorderLayout());

	public LiteConfigPanel(ConfigManager configManager) {
		this(configManager, RuneLiteConfig.class, "Configuration");
	}

	public LiteConfigPanel(ConfigManager configManager, Class<? extends Config> configClass, String titleText) {
		this(configManager, configClass, titleText, true);
	}

	/**
	 * @param wrap whether the panel gets its own scroll pane, as RuneLite's
	 *             panels do. A panel shown inside another scrolling panel (the
	 *             plugin list's settings card) passes false, so a single
	 *             scrollbar covers the whole panel instead of nesting two.
	 */
		public LiteConfigPanel(ConfigManager configManager, Class<? extends Config> configClass, String titleText,
		boolean wrap) {
		this(configManager, java.util.Collections.singletonList(configClass), titleText, wrap);
	}

	/**
	 * Shows several config groups in one settings page, with a heading above
	 * each group. Used by bundled plugins such as Bossing and Minigames.
	 */
	public LiteConfigPanel(ConfigManager configManager, List<Class<? extends Config>> configClasses,
		String titleText, boolean wrap) {
		super(wrap);
		this.configManager = configManager;
		this.configClasses = new ArrayList<>(configClasses);
		this.configClass = this.configClasses.isEmpty() ? null : this.configClasses.get(0);
		this.titleText = titleText;
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setLayout(new BorderLayout());
		body.setBackground(ColorScheme.DARK_GRAY_COLOR);
		add(body, BorderLayout.CENTER);
		rebuild();
	}

	/**
	 * Rebuilds the rows from the values in the store. Everything is read again,
	 * so this is also how the panel follows a reset to defaults: the controls
	 * come back showing what the config interface's own defaults say.
	 */
	private void rebuild() {
		body.removeAll();
		body.add(new NaturalHeightPanel(buildRows()), BorderLayout.CENTER);
		body.revalidate();
		body.repaint();
		// The panel sits in a card that sizes itself to its content, so the height
		// change has to be passed up or the sidebar keeps the old scroll range.
		Component parent = getParent();
		if (parent != null) {
			parent.revalidate();
			parent.repaint();
		}
	}

	/**
	 * Puts every option of this config back to its default by forgetting the
	 * stored values of the group, which is what a fresh install has. RuneLite
	 * has no per-panel reset; a config opts in by implementing ResettableConfig.
	 */
	private void resetToDefaults() {
		String group = groupOf(configClass);
		for (Method method : configClass.getMethods()) {
			ConfigItem item = method.getAnnotation(ConfigItem.class);
			if (item != null) {
				configManager.unsetConfiguration(group, item.keyName());
			}
		}
		System.out.println("Config: " + group + " reset to its defaults");
		rebuild();
	}

	private JPanel resetRow() {
		JButton reset = new JButton("Reset to defaults");
		reset.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		reset.setForeground(Color.WHITE);
		reset.setFocusPainted(false);
		reset.setFont(FontManager.getRunescapeSmallFont());
		reset.setToolTipText("<html>Put every option in this panel back to its default."
			+ "<br>The GPU defaults are set for a mid-range PC.</html>");
		reset.addActionListener(event -> resetToDefaults());

		JPanel row = new JPanel(new BorderLayout());
		row.setBackground(ColorScheme.DARK_GRAY_COLOR);
		row.add(reset, BorderLayout.CENTER);
		return row;
	}

	private JPanel buildRows() {

		// The rows keep their natural height whatever height the host gives this
		// panel: a DynamicGridLayout on the panel itself stretches its rows over
		// the height it is handed, and the sidebar hands a short page the whole
		// viewport, which spread two options hundreds of pixels apart and could
		// push the first label out of view.
		JPanel rows = new JPanel(new DynamicGridLayout(0, 1, 0, 6));
		rows.setBackground(ColorScheme.DARK_GRAY_COLOR);

		JLabel title = new JLabel(titleText);
		title.setForeground(Color.WHITE);
		title.setFont(FontManager.getRunescapeBoldFont());
		rows.add(title);
		if (configClasses.size() <= 1) {
			if (configClass != null) {
				addConfigRows(rows, configClass, true);
			}
		} else {
			for (Class<? extends Config> type : configClasses) {
				JLabel heading = new JLabel(configTitle(type));
				heading.setForeground(new Color(255, 187, 0));
				heading.setFont(FontManager.getRunescapeBoldFont());
				heading.setBorder(new EmptyBorder(8, 0, 2, 0));
				rows.add(heading);
				addConfigRows(rows, type, false);
			}
		}

		return rows;
	}

	private void addConfigRows(JPanel rows, Class<? extends Config> type, boolean allowReset) {
		if (allowReset && ResettableConfig.class.isAssignableFrom(type)) {
			rows.add(resetRow());
		}

		Config config = configManager.getConfig(type);
		String group = groupOf(type);
		List<Method> items = sortedItems(type);
		List<Section> sections = sections(type);

		// RuneLite puts sections and the items outside them in one list ordered
		// by position, so a section at position 0 comes first. Appending every
		// section after every loose item buried the ground item lists at the
		// bottom of their own panel.
		List<Block> blocks = new ArrayList<>();

		// Items that belong to no section join the top level, as RuneLite's
		// default section does, and anything naming a section that does not
		// exist joins them rather than disappearing.
		for (Method method : withoutSection(items, sections)) {
			ConfigItem item = method.getAnnotation(ConfigItem.class);
			JComponent control = control(configManager, config, group, method, item);
			if (control != null) {
				blocks.add(new Block(item.position(), item.name(), row(item, control, isWide(control))));
			}
		}

		for (Section section : sections) {
			JPanel contents = new JPanel(new DynamicGridLayout(0, 1, 0, 5));
			contents.setBackground(ColorScheme.DARK_GRAY_COLOR);
			contents.setBorder(new EmptyBorder(0, 8, 0, 0));
			for (Method method : inSection(items, section)) {
				ConfigItem item = method.getAnnotation(ConfigItem.class);
				JComponent control = control(configManager, config, group, method, item);
				if (control != null) {
					contents.add(row(item, control, isWide(control)));
				}
			}

			JPanel blockPanel = new JPanel(new BorderLayout());
			blockPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
			blockPanel.add(sectionHeader(section, contents), BorderLayout.NORTH);
			blockPanel.add(contents, BorderLayout.CENTER);
			blocks.add(new Block(section.position, section.name, blockPanel));
		}

		blocks.sort(Comparator
			.comparingInt((Block block) -> block.position)
			.thenComparing(block -> block.name));
		for (Block block : blocks) {
			rows.add(block.component);
		}
	}

	/** One row or section, ordered among the others the way RuneLite orders them. */
	private static final class Block {
		private final int position;
		private final String name;
		private final JComponent component;

		private Block(int position, String name, JComponent component) {
			this.position = position;
			this.name = name;
			this.component = component;
		}
	}

	private static String groupOf(Class<? extends Config> configClass) {
		ConfigGroup group = configClass.getAnnotation(ConfigGroup.class);
		return group == null ? configClass.getSimpleName() : group.value();
	}

	private static String configTitle(Class<?> type) {
		String name = type.getSimpleName();
		if (name.endsWith("Config")) {
			name = name.substring(0, name.length() - 6);
		}
		switch (name) {
			case "Barrows":
				return "Barrows";
			case "Corporeal":
				return "Corporeal Beast";
			case "DagannothKings":
				return "Dagannoth Kings";
			case "FightCaves":
				return "Fight Caves";
			case "GodWars":
				return "God Wars";
			case "KalphiteQueen":
				return "Kalphite Queen";
			case "KbdMithril":
				return "KBD / Mithril Dragons";
			case "MageTraining":
				return "Mage Training Arena";
			case "PestControl":
				return "Pest Control";
			case "TormentedDemons":
				return "Tormented Demons";
			case "WarriorsGuild":
				return "Warriors' Guild";
			default:
				final StringBuilder out = new StringBuilder(name.length() + 4);
				for (int i = 0; i < name.length(); i++) {
					final char c = name.charAt(i);
					if (i > 0 && Character.isUpperCase(c)) {
						out.append(' ');
					}
					out.append(c);
				}
				return out.toString();
		}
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
		// The RuneScape font has no arrow glyphs: it drew a box/question mark.
		arrow.setFont(javax.swing.UIManager.getFont("Label.font"));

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
			// RuneLite's limits when the item has no @Range: any non-negative
			// int. A stored value outside the range is pulled into it, which
			// RuneLite does too; SpinnerNumberModel throws otherwise and that
			// used to abort the whole panel (the ground item value tiers are
			// 1000000 and 10000000).
			Range range = method.getAnnotation(Range.class);
			int min = range == null ? 0 : range.min();
			int max = range == null ? Integer.MAX_VALUE : range.max();
			// 9Lite: a config interface can narrow the bounds itself when they
			// depend on another setting (the draw distance is capped by the
			// scene size), so the spinner never offers a value the client would
			// clamp away again.
			if (config instanceof DynamicRange) {
				int[] bounds = ((DynamicRange) config).bounds(item.keyName());
				if (bounds != null && bounds.length == 2 && bounds[0] <= bounds[1]) {
					min = bounds[0];
					max = bounds[1];
				}
			}
			value = Math.max(min, Math.min(max, value));
			final JSpinner spinner = new JSpinner(new SpinnerNumberModel(value, min, max, 1));
			// RuneLite fixes the editor's width (6 columns) for the same reason:
			// a spinner sized by its model's maximum takes the whole row and
			// squeezes the option's name to nothing.
			// 9Lite: a plain JSpinner keeps whatever was typed in its editor when
			// the value is off the model's range, so the panel would show "100"
			// for a draw distance that is really 74. Typing or leaving the field
			// now clamps into the range and redraws from the model.
			final int lowBound = min;
			final int highBound = max;
			final JSpinner.NumberEditor editor = new JSpinner.NumberEditor(spinner, "0");
			editor.getTextField().setColumns(8);
			spinner.setEditor(editor);
			final javax.swing.JFormattedTextField field = editor.getTextField();
			final Runnable commit = () -> {
				try {
					int typed = Integer.parseInt(field.getText().trim());
					int clamped = Math.max(lowBound, Math.min(highBound, typed));
					if (!spinner.getValue().equals(clamped)) {
						spinner.setValue(clamped);
					}
				} catch (NumberFormatException ignored) {
					// Not a number: fall through and show the model's value again.
				}
				field.setValue(spinner.getValue());
			};
			field.addActionListener(event -> commit.run());
			// The spinner's own editor swallows Enter before an ActionListener sees
			// it, so bind Enter over the top: a typed value is clamped and shown
			// straight away instead of sitting in the box until focus moves.
			field.getInputMap().put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ENTER, 0), "9lite-commit");
			field.getActionMap().put("9lite-commit", new javax.swing.AbstractAction() {
				@Override
				public void actionPerformed(java.awt.event.ActionEvent event) {
					commit.run();
				}
			});
			field.addFocusListener(new FocusAdapter() {
				@Override
				public void focusLost(FocusEvent event) {
					commit.run();
				}
			});
			spinner.addChangeListener(event ->
				configManager.setConfiguration(group, item.keyName(), spinner.getValue()));
			return spinner;
		}

		if (type == double.class || type == Double.class) {
			double value = current == null ? 0.0d : (Double) current;
			Range range = method.getAnnotation(Range.class);
			double min = range == null ? 0.0d : range.min();
			double max = range == null ? Double.MAX_VALUE : range.max();
			final double initial = Math.max(min, Math.min(max, value));
			JSpinner spinner = new JSpinner(new SpinnerNumberModel(initial, min, max, 0.1d));
			((JSpinner.DefaultEditor) spinner.getEditor()).getTextField().setColumns(6);
			spinner.addChangeListener(event -> {
				Object selected = spinner.getValue();
				configManager.setConfiguration(group, item.keyName(),
					selected instanceof Number ? ((Number) selected).doubleValue() : initial);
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
			combo.setBackground(ColorScheme.DARKER_GRAY_COLOR);
			combo.setForeground(Color.WHITE);
			// The default renderer paints the selected value in the look and
			// feel's own colours, which left white text on a light box.
			combo.setRenderer(new javax.swing.DefaultListCellRenderer() {
				@Override
				public Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
					int index, boolean selected, boolean focused) {
					JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
					label.setBackground(selected ? ColorScheme.MEDIUM_GRAY_COLOR : ColorScheme.DARKER_GRAY_COLOR);
					label.setForeground(Color.WHITE);
					return label;
				}
			});
			combo.setPreferredSize(new Dimension(118, combo.getPreferredSize().height));
			combo.setToolTipText(String.valueOf(current));
			combo.addActionListener(event -> {
				Object selected = combo.getSelectedItem();
				if (selected != null) {
					combo.setToolTipText(String.valueOf(selected));
					configManager.setConfiguration(group, item.keyName(), selected);
				}
			});
			return combo;
		}

		if (type == Keybind.class || type == ModifierlessKeybind.class) {
			Keybind keybind = current == null ? Keybind.NOT_SET : (Keybind) current;
			JButton button = new JButton(keybind.toString());
			button.setBackground(ColorScheme.DARK_GRAY_COLOR);
			button.setForeground(Color.WHITE);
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
			final String saved = current == null ? "" : current.toString();
			if (item.secret()) {
				// A secret item is a password: the box shows dots, and the value
				// is still saved as typed. RuneLite has no secret string item, so
				// the flag is 9Lite's own ConfigItem.secret and the Account plugin
				// uses it for the stored password.
				final JPasswordField secret = new JPasswordField(saved, 20);
				secret.setFont(FontManager.getRunescapeSmallFont());
				secret.setBackground(ColorScheme.DARKER_GRAY_COLOR);
				secret.setForeground(Color.WHITE);
				secret.setCaretColor(Color.WHITE);
				secret.setBorder(new EmptyBorder(2, 4, 2, 4));
				secret.setToolTipText("The saved password, shown as dots. Clear the box and type a new one to change it.");
				saveAsTyped(secret,
					() -> configManager.setConfiguration(group, item.keyName(), new String(secret.getPassword())));
				return secret;
			}
			// RuneLite edits string items in a wrapping text area and saves it
			// when it loses focus. The item and hidden lists are comma
			// separated, so a single line would hide most of a long list.
			final JTextArea area = new JTextArea(saved, 2, 20);
			area.setLineWrap(true);
			area.setWrapStyleWord(true);
			area.setFont(FontManager.getRunescapeSmallFont());
			area.setBackground(ColorScheme.DARKER_GRAY_COLOR);
			area.setForeground(Color.WHITE);
			area.setCaretColor(Color.WHITE);
			area.setBorder(new EmptyBorder(2, 4, 2, 4));
			saveAsTyped(area, () -> configManager.setConfiguration(group, item.keyName(), area.getText()));
			return area;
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

	/**
	 * Saves a text control as the user types (after a pause), on focus loss and
	 * when its card is hidden. The Back link is a label and takes no focus, so
	 * leaving the panel that way would otherwise drop the edit.
	 */
	private static void saveAsTyped(javax.swing.text.JTextComponent control, Runnable save) {
		final javax.swing.Timer saveTimer = new javax.swing.Timer(400, event -> save.run());
		saveTimer.setRepeats(false);
		control.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
			@Override
			public void insertUpdate(javax.swing.event.DocumentEvent event) {
				saveTimer.restart();
			}

			@Override
			public void removeUpdate(javax.swing.event.DocumentEvent event) {
				saveTimer.restart();
			}

			@Override
			public void changedUpdate(javax.swing.event.DocumentEvent event) {
				saveTimer.restart();
			}
		});
		control.addFocusListener(new FocusAdapter() {
			@Override
			public void focusLost(FocusEvent event) {
				saveTimer.stop();
				save.run();
			}
		});
		control.addComponentListener(new java.awt.event.ComponentAdapter() {
			@Override
			public void componentHidden(java.awt.event.ComponentEvent event) {
				saveTimer.stop();
				save.run();
			}
		});
	}

	private static JPanel row(ConfigItem item, JComponent control) {
		return row(item, control, false);
	}

	/**
	 * Text boxes and dropdowns take the full panel width under their label:
	 * beside it, a long option name like "Highlight value calculation" does not
	 * fit at RuneLite's own 225 px sidebar width.
	 */
	private static boolean isWide(JComponent control) {
		return control instanceof JTextArea || control instanceof JPasswordField || control instanceof JComboBox
			|| control instanceof JSpinner;
	}

	private static JPanel row(ConfigItem item, JComponent control, boolean stacked) {
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setBackground(ColorScheme.DARK_GRAY_COLOR);

		// Plain text, as RuneLite's own config rows use: an HTML label reports a
		// one-line preferred height but paints wrapped, which made a long option
		// overlap the row below it once the panel scrolled. The small font fits
		// more of the name, and the tooltip has all of it.
		JLabel label = new JLabel(item.name());
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(Color.WHITE);
		label.setToolTipText("<html>" + item.name() + ":<br>" + item.description() + "</html>");
		label.setVerticalAlignment(SwingConstants.CENTER);

		if (stacked) {
			row.add(label, BorderLayout.NORTH);
			if (control instanceof JSpinner) {
				// Keep the number compact but right-aligned under its label, so
				// the name and the value are both fully readable.
				JPanel aligned = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
				aligned.setOpaque(false);
				aligned.add(control);
				row.add(aligned, BorderLayout.CENTER);
			} else {
				row.add(control, BorderLayout.CENTER);
			}
		} else {
			row.add(label, BorderLayout.CENTER);
			row.add(control, BorderLayout.EAST);
		}
		return row;
	}
}
