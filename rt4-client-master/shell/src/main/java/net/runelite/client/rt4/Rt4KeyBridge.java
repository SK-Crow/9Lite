/*
 * 9Lite bridge (not RuneLite code).
 *
 * RuneLite's client mixin calls the KeyManager at the top of the game client's
 * keyPressed/keyTyped/keyReleased, so plugins can rewrite or consume a key
 * before the game sees it. RT4 has no mixin layer, so the client calls this
 * through Keyboard.KeyInterceptor instead.
 */
package net.runelite.client.rt4;

import java.awt.event.KeyEvent;
import net.runelite.client.input.KeyManager;
import rt4.Keyboard;

public final class Rt4KeyBridge implements Keyboard.KeyInterceptor {
	private final KeyManager keyManager;

	private Rt4KeyBridge(KeyManager keyManager) {
		this.keyManager = keyManager;
	}

	public static void install(KeyManager keyManager) {
		Keyboard.interceptor = new Rt4KeyBridge(keyManager);
	}

	public static void uninstall() {
		Keyboard.interceptor = null;
	}

	@Override
	public void intercept(KeyEvent event) {
		switch (event.getID()) {
			case KeyEvent.KEY_PRESSED:
				keyManager.processKeyPressed(event);
				break;
			case KeyEvent.KEY_RELEASED:
				keyManager.processKeyReleased(event);
				break;
			case KeyEvent.KEY_TYPED:
				keyManager.processKeyTyped(event);
				break;
			default:
				break;
		}
	}
}
