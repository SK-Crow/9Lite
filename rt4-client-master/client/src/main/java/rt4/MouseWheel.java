package rt4;

import org.openrs2.deob.annotation.OriginalArg;
import org.openrs2.deob.annotation.OriginalClass;
import org.openrs2.deob.annotation.OriginalMember;
import org.openrs2.deob.annotation.Pc;

import java.awt.Component;

@OriginalClass("client!uc")
public abstract class MouseWheel {

	@OriginalMember(owner = "client!eh", name = "j", descriptor = "I")
	public static int wheelRotation = 0;

	// Set by InterfaceList when an interface, chat box or scrollbar uses the
	// wheel this frame, so camera zoom leaves it alone.
	public static boolean wheelConsumed = false;

	/**
	 * 9Lite: adds one read of the wheel to the notches still pending, instead of
	 * replacing them.
	 *
	 * <p>The update loop and the draw loop are decoupled and do not run at the same
	 * rate, so a replacing read threw away any notch that had arrived since the last
	 * one the draw had used: the camera zoom skipped notches at random, and the
	 * faster the wheel was turned the more it lost (measured: 8 notches, 7 reaches of
	 * the zoom). Accumulating fixes that, and nothing is applied twice because the
	 * draw drains this every frame ({@code Camera.handleWheelZoom}) and an interface
	 * that scrolls with the notch clears it on the spot.</p>
	 *
	 * <p>Capped so a burst, or a client that was not drawing, cannot queue a whole
	 * turn of the wheel for one frame.</p>
	 */
	public static void addRotation(int rotation) {
		if (rotation != 0) {
			wheelRotation = MathUtils.clamp(-MAX_PENDING, MAX_PENDING, wheelRotation + rotation);
		}
	}

	/** The most notches a single frame may act on. */
	public static final int MAX_PENDING = 12;

	@OriginalMember(owner = "client!dh", name = "a", descriptor = "(B)Lclient!uc;")
	public static MouseWheel create() {
		try {
			return new JavaMouseWheel();
		} catch (@Pc(15) Throwable ignored) {
			return null;
		}
	}

	@OriginalMember(owner = "client!uc", name = "a", descriptor = "(I)I")
	public abstract int getRotation();

	@OriginalMember(owner = "client!uc", name = "a", descriptor = "(ZLjava/awt/Component;)V")
	public abstract void stop(@OriginalArg(1) Component component);

	@OriginalMember(owner = "client!uc", name = "a", descriptor = "(Ljava/awt/Component;I)V")
	public abstract void start(@OriginalArg(0) Component component);
}
