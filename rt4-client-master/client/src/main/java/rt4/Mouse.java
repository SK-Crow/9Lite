package rt4;

import org.openrs2.deob.annotation.OriginalArg;
import org.openrs2.deob.annotation.OriginalClass;
import org.openrs2.deob.annotation.OriginalMember;
import org.openrs2.deob.annotation.Pc;

import javax.swing.*;
import java.awt.Component;
import java.awt.event.*;

@OriginalClass("client!ug")
public final class Mouse implements MouseListener, MouseMotionListener, FocusListener {

	@OriginalMember(owner = "client!ah", name = "s", descriptor = "I")
	public static int clickX = 0;
	@OriginalMember(owner = "client!em", name = "y", descriptor = "I")
	public static int clickY = 0;
	@OriginalMember(owner = "client!sc", name = "v", descriptor = "I")
	public static int lastMouseY = 0;
	@OriginalMember(owner = "client!rh", name = "o", descriptor = "I")
	public static int lastMouseX = 0;
	@OriginalMember(owner = "client!he", name = "bb", descriptor = "Lclient!ug;")
	public static Mouse instance = new Mouse();
	@OriginalMember(owner = "client!he", name = "Y", descriptor = "I")
	public static volatile int idleLoops = 0;
	@OriginalMember(owner = "client!lk", name = "Z", descriptor = "I")
	public static int clickButton = 0;
	@OriginalMember(owner = "client!bl", name = "Q", descriptor = "I")
	public static int pressedButton = 0;
	@OriginalMember(owner = "client!ra", name = "jb", descriptor = "J")
	public static volatile long pendingClickTime = 0L;
	@OriginalMember(owner = "client!ck", name = "k", descriptor = "I")
	public static volatile int pendingClickX = 0;
	@OriginalMember(owner = "client!eg", name = "w", descriptor = "I")
	public static volatile int pendingPressedButton = 0;
	@OriginalMember(owner = "client!kf", name = "c", descriptor = "J")
	public static long clickTime = 0L;
	@OriginalMember(owner = "client!dc", name = "W", descriptor = "I")
	public static volatile int pendingClickButton = 0;
	@OriginalMember(owner = "client!nb", name = "j", descriptor = "I")
	public static volatile int currentMouseY = -1;
	@OriginalMember(owner = "client!lh", name = "u", descriptor = "I")
	public static volatile int currentMouseX = -1;
	@OriginalMember(owner = "client!sa", name = "Y", descriptor = "I")
	public static volatile int pendingClickY = 0;
	@OriginalMember(owner = "client!wi", name = "W", descriptor = "I")
	public static int lastHandledClickX = 0;
	@OriginalMember(owner = "client!ok", name = "f", descriptor = "J")
	public static long prevClickTime = 0L;
	@OriginalMember(owner = "client!wl", name = "u", descriptor = "I")
	public static int lastHandledClickY = 0;

	// Camera drag: the mouse button that started it (0 when not dragging) and
	// the last position reported for it.
	private int dragButton = 0;
	private int dragX = 0;
	private int dragY = 0;
	// 9Lite: the button of a press an overlay claimed (0 when none is held). The
	// drag and release that follow belong to that overlay, not to the camera or
	// the walk, so they are reported through the hooks and the press is never
	// turned into a click.
	private int overlayButton = 0;

	@OriginalMember(owner = "client!sc", name = "a", descriptor = "(ILjava/awt/Component;)V")
	public static void stop(@OriginalArg(1) Component component) {
		component.removeMouseListener(instance);
		component.removeMouseMotionListener(instance);
		component.removeFocusListener(instance);
		pendingPressedButton = 0;
	}

	@OriginalMember(owner = "client!ug", name = "a", descriptor = "(I)V")
	public static void quit() {
		if (instance != null) {
			@Pc(5) Mouse mutex = instance;
			synchronized (instance) {
				instance = null;
			}
		}
	}

	@OriginalMember(owner = "client!ii", name = "b", descriptor = "(I)V")
	public static void loop() {
		@Pc(2) Mouse mutex = instance;
		synchronized (instance) {
			pressedButton = pendingPressedButton;
			lastMouseX = currentMouseX;
			lastMouseY = currentMouseY;
			clickButton = pendingClickButton;
			clickX = pendingClickX;
			idleLoops++;
			clickY = pendingClickY;
			clickTime = pendingClickTime;
			pendingClickButton = 0;
		}
	}

	@OriginalMember(owner = "client!h", name = "a", descriptor = "(Ljava/awt/Component;Z)V")
	public static void start(@OriginalArg(0) Component component) {
		component.addMouseListener(instance);
		component.addMouseMotionListener(instance);
		component.addFocusListener(instance);
	}

	@OriginalMember(owner = "client!lc", name = "a", descriptor = "(B)I")
	public static int getIdleLoops() {
		return idleLoops;
	}

	@OriginalMember(owner = "client!dl", name = "a", descriptor = "(II)V")
	public static void setIdleLoops(@OriginalArg(1) int value) {
		@Pc(10) Mouse mutex = instance;
		synchronized (instance) {
			idleLoops = value;
		}
	}

	@OriginalMember(owner = "client!ug", name = "mouseMoved", descriptor = "(Ljava/awt/event/MouseEvent;)V")
	@Override
	public final synchronized void mouseMoved(@OriginalArg(0) MouseEvent event) {
		if (instance != null) {
			idleLoops = 0;
			currentMouseX = event.getX();
			currentMouseY = event.getY();
		}
	}

	@OriginalMember(owner = "client!ug", name = "focusLost", descriptor = "(Ljava/awt/event/FocusEvent;)V")
	@Override
	public final synchronized void focusLost(@OriginalArg(0) FocusEvent event) {
		dragButton = 0;
		// A press an overlay claimed dies with the focus, or its drag would stay
		// armed and eat the next press from somewhere else.
		overlayButton = 0;
		if (instance != null) {
			pendingPressedButton = 0;
		}
	}

	@OriginalMember(owner = "client!ug", name = "mouseDragged", descriptor = "(Ljava/awt/event/MouseEvent;)V")
	@Override
	public final synchronized void mouseDragged(@OriginalArg(0) MouseEvent event) {
		int x = event.getX();
		int y = event.getY();

		// 9Lite: a drag that started on a press an overlay claimed (the infobox
		// column, when a box is being moved) is the overlay's, not the camera's.
		if (overlayButton != 0) {
			if (LiteHooks.mouseDragged(x, y, overlayButton)) {
				if (instance != null) {
					idleLoops = 0;
					currentMouseX = x;
					currentMouseY = y;
				}
				return;
			}
			overlayButton = 0;
		}

		// Drag events report NOBUTTON on some platforms, so the button that
		// started the drag decides, not the event's own button.
		if (dragButton != 0) {
			Camera.addMouseDrag(x - dragX, y - dragY);
			dragX = x;
			dragY = y;
			if (instance != null) {
				idleLoops = 0;
				currentMouseX = x;
				currentMouseY = y;
			}
			return;
		}

		if (instance != null) {
			idleLoops = 0;
			currentMouseX = x;
			currentMouseY = y;
		}
	}

	@OriginalMember(owner = "client!ug", name = "mouseReleased", descriptor = "(Ljava/awt/event/MouseEvent;)V")
	@Override
	public final synchronized void mouseReleased(@OriginalArg(0) MouseEvent event) {
		if (overlayButton != 0) {
			LiteHooks.mouseReleased(event.getX(), event.getY(), overlayButton);
			overlayButton = 0;
		}
		if (event.getButton() == dragButton) {
			dragButton = 0;
		}
		if (instance != null) {
			idleLoops = 0;
			pendingPressedButton = 0;
			@Pc(14) int modifiers = event.getModifiers();
			if ((modifiers & 0x10) == 0) {
			}
			if ((modifiers & 0x4) == 0) {
			}
			if ((modifiers & 0x8) == 0) {
			}
		}
		if (event.isPopupTrigger()) {
			event.consume();
		}
	}

	@OriginalMember(owner = "client!ug", name = "mouseClicked", descriptor = "(Ljava/awt/event/MouseEvent;)V")
	@Override
	public final void mouseClicked(@OriginalArg(0) MouseEvent event) {
		if (event.isPopupTrigger()) {
			event.consume();
		}
	}

	@OriginalMember(owner = "client!ug", name = "focusGained", descriptor = "(Ljava/awt/event/FocusEvent;)V")
	@Override
	public final void focusGained(@OriginalArg(0) FocusEvent event) {
	}

	@OriginalMember(owner = "client!ug", name = "mousePressed", descriptor = "(Ljava/awt/event/MouseEvent;)V")
	@Override
	public final synchronized void mousePressed(@OriginalArg(0) MouseEvent event) {
		if (SwingUtilities.isMiddleMouseButton(event)) {
			if (!GlobalConfig.CAMERA_MIDDLE_CLICK_MENU) {
				startCameraDrag(MouseEvent.BUTTON2, event);
				return;
			}
			// CameraPlugin.mousePressed rewrites a middle press into a right press
			// when "Middle-button opens menu" is on, so the menu opens instead of
			// the camera moving. The rewritten press is queued below, not remapped
			// back into a camera drag.
			event = withButton(event, MouseEvent.BUTTON3);
		} else if (isRightMouseButton(event) && GlobalConfig.CAMERA_RIGHT_CLICK_MOVES) {
			// CameraPlugin.mousePressed only remaps a right press while the menu has
			// nothing on it, or in one-button mode where left and right click do the
			// same thing; otherwise the menu opens and the camera stays put. With
			// "Right-click menu blocks camera" off, copyConfigs puts the right button
			// in the camera mask, so the drag moves the camera and the menu opens.
			if (!Camera.menuHasEntries(GlobalConfig.CAMERA_RIGHT_CLICK_OBJECTS, GlobalConfig.CAMERA_RIGHT_CLICK_EXAMINE)
				|| VarpDomain.mouseButtons == 1) {
				startCameraDrag(MouseEvent.BUTTON3, event);
				return;
			}
			if (!GlobalConfig.CAMERA_RIGHT_CLICK_MENU_BLOCKS) {
				startCameraDrag(MouseEvent.BUTTON3, event);
			}
		}

		if (instance != null) {
			// 9Lite: an overlay that drew something under the pointer may claim the
			// press (the infobox column does, to dismiss a clicked box). Claiming it
			// returns before the click is recorded, so the player does not also walk.
			// The client builds its own MouseEvent rather than passing the AWT one
			// through, so isLeftMouseButton() is false for a real left click; the
			// button is in the modifiers, exactly as the code below reads it.
			final boolean left = (event.getModifiersEx() & MouseEvent.BUTTON3_DOWN_MASK) == 0;
			// 9Lite: the compass is a control, not map surface. A single left click on
			// it points the camera north; the Camera plugin answers through the hook,
			// and a shell with no answer leaves the press alone.
			if (left && MiniMap.isOverCompass(event.getX(), event.getY()) && LiteHooks.compassClicked()) {
				return;
			}
			// Both buttons are offered: an overlay that draws its own right-click
			// menu claims the right press and draws the menu itself (the client has
			// no way for a plugin to add entries to its own menu yet).
			final boolean claimed = LiteHooks.mousePressed(event.getX(), event.getY(), left ? 1 : 3);
			if (Boolean.getBoolean("9lite.debugMouse")) {
				System.out.println("debugMouse: press " + event.getX() + "," + event.getY()
					+ " left=" + left + " claimed=" + claimed);
			}
			if (claimed) {
				overlayButton = left ? 1 : 3;
				return;
			}
			idleLoops = 0;
			pendingClickX = event.getX();
			pendingClickY = event.getY();
			pendingClickTime = MonotonicClock.currentTimeMillis();
			if ((event.getModifiersEx() & MouseEvent.BUTTON3_DOWN_MASK) == 0) {
				pendingClickButton = 1;
				pendingPressedButton = 1;
			} else {
				pendingClickButton = 2;
				pendingPressedButton = 2;
			}
			@Pc(29) int modifiers = event.getModifiers();
			if ((modifiers & 0x10) == 0) {
			}
			if ((modifiers & 0x4) != 0) {
			}
			if ((modifiers & 0x8) != 0) {
			}
		}
		if (event.isPopupTrigger()) {
			event.consume();
		}
	}

	/** Starts a camera drag for {@code button}, unless the press is over an interface. */
	private void startCameraDrag(int button, MouseEvent event) {
		dragX = event.getX();
		dragY = event.getY();
		dragButton = Camera.isOverGameView(dragX, dragY) ? button : 0;
	}

	private static boolean isRightMouseButton(MouseEvent event) {
		return SwingUtilities.isRightMouseButton(event) || (event.getModifiersEx() & MouseEvent.BUTTON3_DOWN_MASK) != 0;
	}

	/**
	 * The same event as a press of {@code button}, which is how CameraPlugin
	 * remaps a press from one mouse button to another.
	 */
	private static MouseEvent withButton(MouseEvent event, int button) {
		int modifiersEx = event.getModifiersEx() & ~MouseEvent.BUTTON2_DOWN_MASK & ~MouseEvent.BUTTON3_DOWN_MASK;
		modifiersEx |= button == MouseEvent.BUTTON3 ? MouseEvent.BUTTON3_DOWN_MASK : MouseEvent.BUTTON2_DOWN_MASK;
		return new MouseEvent((Component) event.getSource(), event.getID(), event.getWhen(), modifiersEx,
			event.getX(), event.getY(), event.getClickCount(), event.isPopupTrigger(), button);
	}

	@OriginalMember(owner = "client!ug", name = "mouseExited", descriptor = "(Ljava/awt/event/MouseEvent;)V")
	@Override
	public final synchronized void mouseExited(@OriginalArg(0) MouseEvent event) {
		if (instance != null) {
			idleLoops = 0;
			currentMouseX = -1;
			currentMouseY = -1;
		}
	}

	@OriginalMember(owner = "client!ug", name = "mouseEntered", descriptor = "(Ljava/awt/event/MouseEvent;)V")
	@Override
	public final synchronized void mouseEntered(@OriginalArg(0) MouseEvent event) {
		if (instance != null) {
			idleLoops = 0;
			currentMouseX = event.getX();
			currentMouseY = event.getY();
		}
	}
}
