/*
 * 9Lite: a config whose panel offers a "Reset to defaults" button.
 *
 * Not RuneLite code. RuneLite resets one option at a time from the item's own
 * right-click menu and has no per-panel reset; this is the 9Lite version, so the
 * GPU panel can put every graphics option back the way it shipped without the
 * player opening the config file.
 *
 * A config implements this to opt in. LiteConfigPanel unsets every key of the
 * group, which leaves the interface's own default methods in charge again - the
 * same values a fresh install starts with - and rebuilds its rows so the panel
 * shows them.
 */
package net.runelite.client.config;

public interface ResettableConfig {
}
