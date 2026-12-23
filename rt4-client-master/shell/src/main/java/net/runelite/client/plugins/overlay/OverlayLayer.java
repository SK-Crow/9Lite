/*
 * 9Lite overlay layer (not RuneLite code).
 */
package net.runelite.client.plugins.overlay;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import rt4.Camera;

/**
 * The one place 9Lite plugins draw on the game view.
 *
 * <p>RT4 draws its scene straight into a heavyweight OpenGL canvas, so a Swing
 * panel stacked over it would be hidden behind the canvas' own window. The
 * client instead calls {@code LiteHooks.drawOverlays()} from inside its frame,
 * after the interfaces and before the buffer is presented, and this layer paints
 * the registered plugins there with the client's own 2D primitives (see
 * {@link OverlayGraphics}). Painting is clipped to the 3D viewport, so an
 * overlay never draws over the chatbox or another interface.</p>
 *
 * <p>Plugins register while they are enabled, so the layer is empty when every
 * overlay plugin is off and costs one no-op call per frame.</p>
 */
public final class OverlayLayer {
	private final Set<OverlayPainter> painters = new CopyOnWriteArraySet<>();
	private final List<MenuEntryProvider> menuProviders = new java.util.concurrent.CopyOnWriteArrayList<>();
	private final Set<MinimapPainter> minimapPainters = new CopyOnWriteArraySet<>();
	private final List<MouseConsumer> mouseConsumers = new java.util.concurrent.CopyOnWriteArrayList<>();

	private final Set<OverlayPainter> failed = new CopyOnWriteArraySet<>();
	/** Whether the {@code -D9lite.debugInvGrid} slot grid has been added. */
	private boolean debugGridAdded;
	private final OverlayGraphics graphics = new OverlayGraphics();
	/**
	 * Screen hulls of the actor models drawn this frame, keyed by the client's own
	 * entity. RuneLite asks its injected client for the hull; here the client
	 * hands over the model and the camera arguments and {@link rt4.LiteModelHull}
	 * projects the vertices.
	 */
	private final Map<Object, int[]> modelHulls = new HashMap<>();
	/**
	 * Plugins that draw hulls. Projecting every actor's vertices costs real time,
	 * so nothing is computed until one of them asks.
	 */
	private final Set<Object> hullConsumers = new CopyOnWriteArraySet<>();

	public void addHullConsumer(Object consumer) {
		hullConsumers.add(consumer);
	}

	public void removeHullConsumer(Object consumer) {
		hullConsumers.remove(consumer);
	}

	/** Whether any plugin wants model hulls this frame. */
	public boolean wantsModelHulls() {
		return !hullConsumers.isEmpty();
	}

	/** Cleared at the start of every frame, before the scene's models are drawn. */
	public void clearModelHulls() {
		modelHulls.clear();
	}

	/** One actor body model, as the scene draws it. */
	public void modelDrawn(Object entity, rt4.Model model, int orientation, int sceneX, int sceneZ,
		int sceneY, int sinPitch, int cosPitch, int sinYaw, int cosYaw) {
		final int[] hull = rt4.LiteModelHull.project(model, orientation, sceneX, sceneZ, sceneY,
			sinPitch, cosPitch, sinYaw, cosYaw);
		if (hull != null) {
			modelHulls.put(entity, hull);
		}
	}

	/**
	 * The screen hull of an entity drawn this frame, as x,y pairs, or null when it
	 * was not drawn (off screen, behind the camera, or not an actor).
	 */
	public int[] hullFor(Object entity) {
		return entity == null ? null : modelHulls.get(entity);
	}

	/**
	 * Something that adds rows to the client's own right-click menu while the
	 * pointer rests on what it drew, the way RuneLite's `getMenuEntries` feeds its
	 * infobox menu. Rows are added by {@link rt4.MiniMenu#appendOverlayEntry} and the
	 * click comes back through {@link #menuEntryClicked}.
	 */
	public interface MenuEntryProvider {
		/** @return true when rows were added for the pointer position. */
		boolean appendMenuEntries(int x, int y);

		/** The row the player clicked, numbered by the provider. */
		default void menuEntryClicked(int index) {
		}
	}

	/** Something that can claim a left press over the game view before the client acts. */
	public interface MouseConsumer {
		/** @return true when the press was consumed and the client must ignore it. */
		boolean mousePressed(int x, int y, int button);

		/**
		 * Called for every drag while a press this consumer claimed is held.
		 *
		 * @return true to keep the drag: the camera stays put and the client does
		 *         not walk.
		 */
		default boolean mouseDragged(int x, int y, int button) {
			return false;
		}

		/** Called on the release that ends a drag this consumer claimed. */
		default void mouseReleased(int x, int y, int button) {
		}
	}

	/**
	 * Adds a consumer, tried in registration order. Painters that draw clickable
	 * things register one; the first consumer to return true wins the press.
	 */
	public void addMouseConsumer(MouseConsumer consumer) {
		mouseConsumers.add(consumer);
	}

	public void removeMouseConsumer(MouseConsumer consumer) {
		mouseConsumers.remove(consumer);
	}

	/** Offers a left press to the consumers; true when one of them claimed it. */
	public boolean mousePressed(int x, int y, int button) {
		for (MouseConsumer consumer : mouseConsumers) {
			if (consumer.mousePressed(x, y, button)) {
				return true;
			}
		}
		return false;
	}

	/** Offers a drag to the consumers; true when one of them took it. */
	public boolean mouseDragged(int x, int y, int button) {
		for (MouseConsumer consumer : mouseConsumers) {
			if (consumer.mouseDragged(x, y, button)) {
				return true;
			}
		}
		return false;
	}

	/** Tells every consumer the press it was given has been released. */
	public void mouseReleased(int x, int y, int button) {
		for (MouseConsumer consumer : mouseConsumers) {
			consumer.mouseReleased(x, y, button);
		}
	}

	public void addMenuProvider(MenuEntryProvider provider) {
		menuProviders.add(provider);
	}

	/** Removes a provider when its plugin stops, so a toggle leaves no stale rows. */
	public void removeMenuProvider(MenuEntryProvider provider) {
		menuProviders.remove(provider);
	}

	/**
	 * Offers the pointer to the providers, which append their rows to the client's
	 * menu. Called from {@code LiteHooks.menuChanged}, after the client has sorted
	 * the game's own entries and before it draws the menu.
	 */
	public boolean appendMenuEntries() {
		final int x = rt4.Mouse.lastMouseX;
		final int y = rt4.Mouse.lastMouseY;
		boolean any = false;
		for (MenuEntryProvider provider : menuProviders) {
			if (provider.appendMenuEntries(x, y)) {
				any = true;
			}
		}
		return any;
	}

	/** Hands a clicked overlay row back to every provider; they ignore rows not theirs. */
	public void menuEntryClicked(int index) {
		for (MenuEntryProvider provider : menuProviders) {
			provider.menuEntryClicked(index);
		}
	}

	public void addPainter(OverlayPainter painter) {
		painters.add(painter);
	}

	public void addMinimapPainter(MinimapPainter painter) {
		minimapPainters.add(painter);
	}



	public void removeMinimapPainter(MinimapPainter painter) {
		minimapPainters.remove(painter);
	}

	public void removePainter(OverlayPainter painter) {
		painters.remove(painter);
		failed.remove(painter);
	}

	/**
	 * The graphics the layer paints with. A plugin needs it outside its own
	 * painting when it has to project or find the tile under the cursor while
	 * building a menu, which happens before the frame is drawn.
	 */
	public OverlayGraphics getGraphics() {
		return graphics;
	}

	public boolean isEmpty() {
		return painters.isEmpty();
	}

	/**
	 * Paints the plugins that draw on the minimap, straight after the client has
	 * drawn the map itself. The canvas clip is released for them and the
	 * game-view clip is put back afterwards, where the client leaves it.
	 */
	public void paintMinimap() {
		// 9Lite: nothing draws on the login screen; every overlay belongs to a logged-in scene.
		if (rt4.client.gameState != 30) {
			return;
		}
		if (minimapPainters.isEmpty()) {
			return;
		}
		for (MinimapPainter painter : minimapPainters) {
			try {
				graphics.beginCanvasDrawing();
				painter.paintMinimap(graphics);
			} catch (RuntimeException ex) {
				minimapPainters.remove(painter);
				System.err.println("Minimap overlay " + painter.getClass().getSimpleName()
					+ " stopped drawing: " + ex);
			} finally {
				graphics.endCanvasDrawing();
			}
		}
	}

	/**
	 * Paints the frame's last pass, after the client has drawn its interfaces: a
	 * painter that has to sit above every widget draws there, over the whole
	 * canvas rather than only the game view. Painters are asked in the same order
	 * as in the scene pass, so a plugin that draws in both keeps its place.
	 */
	public void paintTop() {
		// 9Lite: nothing draws on the login screen; every overlay belongs to a logged-in scene.
		if (rt4.client.gameState != 30) {
			return;
		}
		if (painters.isEmpty()) {
			return;
		}
		final List<OverlayPainter> ordered = new ArrayList<>(painters);
		ordered.sort(Comparator.comparingInt(OverlayPainter::paintOrder));
		for (OverlayPainter painter : ordered) {
			if (failed.contains(painter)) {
				continue;
			}
			// No game-view clip: the side panel is where a tooltip that follows the
			// pointer ends up. Every painter starts from the same full canvas.
			graphics.resetClip();
			try {
				painter.paintTop(graphics);
			} catch (RuntimeException ex) {
				failed.add(painter);
				System.err.println("Overlay " + painter.getClass().getSimpleName() + " stopped drawing: " + ex);
				ex.printStackTrace();
			}
		}
		graphics.resetClip();
	}

	/**
	 * Lets every registered plugin add its scene models, before the client draws
	 * the scene. Runs before {@link #paint()}; a painter that throws is dropped,
	 * so one broken plugin cannot stop the frame.
	 */
	public void addSceneObjects() {
		// 9Lite: nothing draws on the login screen; every overlay belongs to a logged-in scene.
		if (rt4.client.gameState != 30) {
			return;
		}
		if (painters.isEmpty()) {
			return;
		}
		for (OverlayPainter painter : painters) {
			if (failed.contains(painter) || !(painter instanceof SceneObjectPainter)) {
				continue;
			}
			try {
				((SceneObjectPainter) painter).addSceneObjects();
			} catch (RuntimeException ex) {
				failed.add(painter);
				System.err.println("Overlay " + painter.getClass().getSimpleName() + " stopped drawing: " + ex);
				ex.printStackTrace();
			}
		}
	}

	/**
	 * Paints every registered plugin. Called on the game thread once per frame
	 * by the client, with the frame's camera and viewport already set. A painter
	 * that throws is dropped, so one broken plugin cannot stop the frame.
	 */
	public void paint() {
		// 9Lite: nothing draws on the login screen; every overlay belongs to a logged-in scene.
		if (rt4.client.gameState != 30) {
			return;
		}
		// The inventory grid probe rides on the overlay layer rather than the
		// plugin list, so it can be switched on for one run with -D9lite.debugInvGrid.
		if (!debugGridAdded && System.getProperty("9lite.debugInvGrid") != null) {
			debugGridAdded = true;
			addPainter(new InventorySlotDebug());
		}
		if (painters.isEmpty()) {
			return;
		}
		// The panels stack down the corner in the order they are painted.
		PanelLayout.beginFrame();
		boolean clipped = Camera.viewportWidth > 0 && Camera.viewportHeight > 0;
		if (clipped) {
			graphics.setGameViewClip();
		}
		final List<OverlayPainter> ordered = new ArrayList<>(painters);
		ordered.sort(Comparator.comparingInt(OverlayPainter::paintOrder));
		for (OverlayPainter painter : ordered) {
			if (failed.contains(painter)) {
				continue;
			}
			try {
				painter.paint(graphics);
			} catch (RuntimeException ex) {
				failed.add(painter);
				System.err.println("Overlay " + painter.getClass().getSimpleName() + " stopped drawing: " + ex);
				ex.printStackTrace();
			}
		}
		if (clipped) {
			graphics.resetClip();
		}
	}
}
