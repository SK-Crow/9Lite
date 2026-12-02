/*
 * 9Lite (BSD-2-Clause). Not RuneLite code: RuneLite's number items take their
 * bounds from @Range alone, which cannot depend on another setting. This lets a
 * config interface decide the bounds when the panel builds the control.
 *
 * The draw distance is why it exists: the farthest tile that exists is the
 * corner of the loaded scene, and the scene size is another setting in the same
 * panel, so a fixed @Range could only offer values the client would clamp away.
 */
package net.runelite.client.config;

public interface DynamicRange {
	/**
	 * The inclusive min and max for one number item, in the order
	 * {@code {min, max}}, or null to use the item's {@link Range} annotation.
	 *
	 * @param keyName the item's key, as the config file stores it
	 */
	int[] bounds(String keyName);
}
