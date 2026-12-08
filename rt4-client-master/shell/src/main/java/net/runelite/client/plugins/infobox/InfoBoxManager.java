/*
 * 9Lite infobox manager (not RuneLite code).
 *
 * RuneLite's InfoBoxManager owns the boxes and one InfoBoxOverlay per group;
 * plugins add a box when they need one and remove it when they are done. This is
 * the same model in one class: boxes live in columns ("layers" in RuneLite's
 * words), a layer remembers the corner it sits in and whether it wraps four
 * across or one per row, and both are stored in the config so they survive a
 * restart.
 *
 * The group operations are RuneLite's, and are what its box menu offers:
 *
 * <ul>
 *   <li><b>Detach</b> - move a box, and every box with its name, into a layer of
 *       its own (RuneLite's splitInfobox).</li>
 *   <li><b>Flip</b> - switch that layer between four across and one per row
 *       (RuneLite's ComponentOrientation flip).</li>
 *   <li><b>Delete</b> - merge a detached layer back into the default one
 *       (RuneLite's mergeInfoBoxes).</li>
 * </ul>
 *
 * The manager is created with the client and lives as long as it does: a box is
 * only on screen while the plugin that added it is enabled, and a disabled
 * plugin removes its own boxes in shutDown.
 */
package net.runelite.client.plugins.infobox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.runelite.client.config.ConfigManager;

public final class InfoBoxManager {
	/** RuneLite's group for the boxes that have not been detached. */
	public static final String DEFAULT_LAYER = "InfoBoxOverlay";
	/** Config group holding "which layer is this box drawn in", keyed by box name. */
	private static final String LAYER_GROUP = "infoboxlayer";
	/** Config group holding each layer's orientation and corner. */
	private static final String OVERLAY_GROUP = "infoboxoverlay";
	private static final String ORIENT_PREFIX = "orient_";
	private static final String CORNER_PREFIX = "corner_";

	/** One column of boxes, with the corner it sits in and how it wraps. */
	public static final class Layer {
		private final String name;
		private final List<InfoBox> boxes = new ArrayList<>();
		/** RuneLite's ComponentOrientation.VERTICAL, or null while unset. */
		private Boolean vertical;
		private InfoboxCorner corner = InfoboxCorner.TOP_LEFT;

		private Layer(String name) {
			this.name = name;
		}

		public String getName() {
			return name;
		}

		/** The boxes in draw order: highest priority first. */
		public List<InfoBox> getBoxes() {
			return boxes;
		}

		/** Whether the column is one box per row; null when the default rules. */
		public Boolean getVertical() {
			return vertical;
		}

		public InfoboxCorner getCorner() {
			return corner;
		}

		public boolean isDefault() {
			return DEFAULT_LAYER.equals(name);
		}
	}

	private final ConfigManager configManager;
	private final Map<String, Layer> layers = new LinkedHashMap<>();

	public InfoBoxManager() {
		this(null);
	}

	/** @param configManager where each layer's corner and orientation are kept; may be null. */
	public InfoBoxManager(ConfigManager configManager) {
		this.configManager = configManager;
	}

	public synchronized void addInfoBox(InfoBox infoBox) {
		if (infoBox == null) {
			return;
		}
		for (Layer layer : layers.values()) {
			if (layer.boxes.contains(infoBox)) {
				return;
			}
		}
		final String name = storedLayer(infoBox);
		infoBox.setLayerName(name);
		final Layer layer = layer(name);
		layer.boxes.add(infoBox);
		sort(layer);
	}

	public synchronized void removeInfoBox(InfoBox infoBox) {
		if (infoBox == null) {
			return;
		}
		for (Layer layer : new ArrayList<>(layers.values())) {
			if (layer.boxes.remove(infoBox)) {
				dropIfEmpty(layer);
			}
		}
		infoBox.setLayerName(null);
	}

	/** Removes every box the filter matches, for a plugin taking its own away. */
	public synchronized void removeInfoBoxes(Predicate<InfoBox> filter) {
		for (Layer layer : new ArrayList<>(layers.values())) {
			if (layer.boxes.removeIf(filter)) {
				dropIfEmpty(layer);
			}
		}
	}

	public synchronized void clear() {
		for (Layer layer : layers.values()) {
			for (InfoBox box : layer.boxes) {
				box.setLayerName(null);
			}
		}
		layers.clear();
	}

	/** The boxes in the order they are drawn: highest priority first, all layers. */
	public synchronized List<InfoBox> getInfoBoxes() {
		final List<InfoBox> all = new ArrayList<>();
		for (Layer layer : layers.values()) {
			all.addAll(layer.boxes);
		}
		return all;
	}

	/** The columns in the order they were created: the default one first. */
	public synchronized List<Layer> getLayers() {
		return new ArrayList<>(layers.values());
	}

	/** The layer a box is drawn in, or the default one while it is not held. */
	public synchronized String layerNameOf(InfoBox infoBox) {
		final String name = infoBox == null ? null : infoBox.getLayerName();
		return name == null ? DEFAULT_LAYER : name;
	}

	public synchronized boolean isDefault(InfoBox infoBox) {
		return DEFAULT_LAYER.equals(layerNameOf(infoBox));
	}

	/**
	 * RuneLite's Detach: a box and every box with its name move into a layer of
	 * their own, which starts in the same corner and wraps the same way.
	 */
	public synchronized void detach(InfoBox infoBox) {
		final Layer source = layers.get(layerNameOf(infoBox));
		if (source == null) {
			return;
		}
		final String name = infoBox.getName();
		final List<InfoBox> moving = new ArrayList<>();
		for (InfoBox box : source.boxes) {
			if (name != null && name.equals(box.getName())) {
				moving.add(box);
			}
		}
		if (moving.isEmpty()) {
			moving.add(infoBox);
		}
		source.boxes.removeAll(moving);
		final Layer target = layer(name + "_" + System.currentTimeMillis());
		target.vertical = source.vertical;
		target.corner = source.corner;
		for (InfoBox box : moving) {
			box.setLayerName(target.name);
			storeLayer(box, target.name);
			target.boxes.add(box);
		}
		sort(target);
		saveOrientation(target);
		saveCorner(target);
		dropIfEmpty(source);
		System.out.println("Infobox detached: " + name + " -> " + target.name
			+ " (" + moving.size() + " box(es))");
	}

	/** RuneLite's Flip: four across becomes one per row, and back. */
	public synchronized void flip(InfoBox infoBox) {
		final Layer layer = layers.get(layerNameOf(infoBox));
		if (layer == null) {
			return;
		}
		layer.vertical = !Boolean.TRUE.equals(layer.vertical);
		saveOrientation(layer);
		System.out.println("Infobox flipped: " + layer.name
			+ " -> " + (layer.vertical ? "vertical" : "horizontal"));
	}

	/** RuneLite's Delete: a detached layer merges back into the default one. */
	public synchronized void delete(InfoBox infoBox) {
		final Layer source = layers.get(layerNameOf(infoBox));
		if (source == null || source.isDefault()) {
			return;
		}
		final Layer target = layer(DEFAULT_LAYER);
		final List<InfoBox> moving = new ArrayList<>(source.boxes);
		for (InfoBox box : moving) {
			box.setLayerName(DEFAULT_LAYER);
			storeLayer(box, DEFAULT_LAYER);
			target.boxes.add(box);
		}
		sort(target);
		source.boxes.clear();
		dropIfEmpty(source);
		System.out.println("Infobox group deleted: " + source.name
			+ " -> " + DEFAULT_LAYER + " (" + moving.size() + " box(es))");
	}

	/** Moves a layer's column to a corner, as dragging it there does. */
	public synchronized void moveLayer(String layerName, InfoboxCorner corner) {
		final Layer layer = layers.get(layerName);
		if (layer == null || corner == null) {
			return;
		}
		layer.corner = corner;
		saveCorner(layer);
	}

	public synchronized boolean setVertical(String layerName, boolean vertical) {
		final Layer layer = layers.get(layerName);
		if (layer == null) {
			return false;
		}
		layer.vertical = vertical;
		saveOrientation(layer);
		return true;
	}

	private Layer layer(String name) {
		return layers.computeIfAbsent(name, key -> {
			final Layer created = new Layer(key);
			if (configManager != null) {
				final String orientation = configManager.getConfiguration(OVERLAY_GROUP, ORIENT_PREFIX + key);
				if (orientation != null && !orientation.isEmpty()) {
					created.vertical = Boolean.parseBoolean(orientation);
				}
				final InfoboxCorner corner = InfoboxCorner.parse(
					configManager.getConfiguration(OVERLAY_GROUP, CORNER_PREFIX + key));
				if (corner != null) {
					created.corner = corner;
				}
			}
			return created;
		});
	}

	private void dropIfEmpty(Layer layer) {
		if (!layer.boxes.isEmpty() || layer.isDefault()) {
			return;
		}
		layers.remove(layer.name);
		if (configManager != null) {
			configManager.unsetConfiguration(OVERLAY_GROUP, ORIENT_PREFIX + layer.name);
			configManager.unsetConfiguration(OVERLAY_GROUP, CORNER_PREFIX + layer.name);
		}
	}

	private static void sort(Layer layer) {
		layer.boxes.sort(Comparator.comparingInt(box -> box.getPriority().ordinal()));
	}

	/** The layer a box was last detach into, as RuneLite keeps in infoboxlayer. */
	private String storedLayer(InfoBox infoBox) {
		if (configManager == null || infoBox.getName() == null) {
			return DEFAULT_LAYER;
		}
		final String stored = configManager.getConfiguration(LAYER_GROUP, infoBox.getName());
		return stored == null || stored.isEmpty() ? DEFAULT_LAYER : stored;
	}

	private void storeLayer(InfoBox infoBox, String layer) {
		if (configManager == null || infoBox.getName() == null) {
			return;
		}
		if (DEFAULT_LAYER.equals(layer)) {
			configManager.unsetConfiguration(LAYER_GROUP, infoBox.getName());
		} else {
			configManager.setConfiguration(LAYER_GROUP, infoBox.getName(), layer);
		}
	}

	private void saveOrientation(Layer layer) {
		if (configManager == null) {
			return;
		}
		configManager.setConfiguration(OVERLAY_GROUP, ORIENT_PREFIX + layer.name,
			Boolean.toString(Boolean.TRUE.equals(layer.vertical)));
	}

	private void saveCorner(Layer layer) {
		if (configManager == null) {
			return;
		}
		configManager.setConfiguration(OVERLAY_GROUP, CORNER_PREFIX + layer.name, layer.corner.name());
	}
}
