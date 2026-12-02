/*
 * 9Lite (BSD-2-Clause). The constant names, the display labels and the sample
 * counts are RuneLite's `net.runelite.client.plugins.gpu.config.AntiAliasingMode`
 * (Copyright (c) 2018, Lotto), so the option reads the same as RuneLite's GPU
 * panel and a config carried across means the same thing. See
 * docs/THIRD_PARTY.md.
 *
 * The setting is an enum rather than a number because the driver only offers
 * 2, 4 and 8 samples here, and a spinner took 5 and 7 as happily as 4.
 */
package net.runelite.client.plugins.lite;

public enum AntiAliasingMode {
	DISABLED("Disabled", 0),
	MSAA_2("MSAA x2", 2),
	MSAA_4("MSAA x4", 4),
	MSAA_8("MSAA x8", 8),
	MSAA_16("MSAA x16", 16);

	private final String name;
	private final int samples;

	AntiAliasingMode(String name, int samples) {
		this.name = name;
		this.samples = samples;
	}

	/**
	 * The number of samples to ask the context for; 0 disables multisampling.
	 * The driver clamps it to what it offers.
	 */
	public int samples() {
		return samples;
	}

	@Override
	public String toString() {
		return name;
	}
}
