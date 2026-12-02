/*
 * 9Lite (BSD-2-Clause).
 *
 * The anisotropic filtering levels the GPU plugin offers, as an enum for the same
 * reason anti-aliasing is one: the driver only understands powers of two, and a
 * spinner took 3, 5 and 7 as happily as 4 - values that GlRenderer's clamp then
 * turned into 2, 4 and 4, so the panel showed a level the renderer never used.
 * The names match the anti-aliasing dropdown's style ("Disabled", "x4").
 */
package net.runelite.client.plugins.lite;

public enum AnisotropyMode {
	DISABLED("Disabled", 0),
	X2("x2", 2),
	X4("x4", 4),
	X8("x8", 8),
	X16("x16", 16);

	private final String name;
	private final int samples;

	AnisotropyMode(String name, int samples) {
		this.name = name;
		this.samples = samples;
	}

	/** The anisotropy level to ask for; 0 disables it. */
	public int samples() {
		return samples;
	}

	@Override
	public String toString() {
		return name;
	}
}
