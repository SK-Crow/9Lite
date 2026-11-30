package net.runelite.client.callback;

import java.util.function.BooleanSupplier;

/**
 * 9Lite placeholder for RuneLite's ClientThread.
 *
 * <p>RuneLite marshals work onto the game client thread through this type. The
 * RT4 adapter in Phase 3 step 3 will queue onto the RT4 game thread instead; for
 * now work runs immediately and reports success.</p>
 */
public interface ClientThread {
	boolean invokeLater(BooleanSupplier lamdba);

	void invoke(Runnable runnable);

	boolean isClientThread();
}
