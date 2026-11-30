/*
 * 9Lite overlay layer (not RuneLite code).
 */
package net.runelite.client.plugins.overlay;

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
	private final Set<OverlayPainter> failed = new CopyOnWriteArraySet<>();
	private final OverlayGraphics graphics = new OverlayGraphics();

	public void addPainter(OverlayPainter painter) {
		painters.add(painter);
	}

	public void removePainter(OverlayPainter painter) {
		painters.remove(painter);
		failed.remove(painter);
	}

	public boolean isEmpty() {
		return painters.isEmpty();
	}

	/**
	 * Lets every registered plugin add its scene models, before the client draws
	 * the scene. Runs before {@link #paint()}; a painter that throws is dropped,
	 * so one broken plugin cannot stop the frame.
	 */
	public void addSceneObjects() {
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
		if (painters.isEmpty()) {
			return;
		}
		boolean clipped = Camera.viewportWidth > 0 && Camera.viewportHeight > 0;
		if (clipped) {
			graphics.setGameViewClip();
		}
		for (OverlayPainter painter : painters) {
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
