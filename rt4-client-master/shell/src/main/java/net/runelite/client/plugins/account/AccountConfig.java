/*
 * 9Lite account config (not RuneLite code).
 *
 * RuneLite has no plugin that keeps a password: signing in is the Jagex client's
 * job there. 9Lite has no launcher in front of it, so the account is kept here
 * and the login screen sends it (see rt4.AutoLogin).
 *
 * The password is kept as plain text in 9lite-config.json, in the folder the
 * client runs in. Anyone who can read that file can read the password, which the
 * setting's own description says. The fields can also be edited by hand from the
 * settings panel, which is how a second account is set up without logging out.
 */
package net.runelite.client.plugins.account;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("account")
public interface AccountConfig extends Config {
	@ConfigItem(
		position = 0,
		keyName = "remember",
		name = "Remember account",
		description = "Save the username and password you log in with, and use them on the login screen next time. The password is kept as plain text in 9lite-config.json."
	)
	default boolean remember() {
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "username",
		name = "Username",
		description = "The login name to use. It is filled in from the last login; change it here to log in with another account."
	)
	default String username() {
		return "";
	}

	@ConfigItem(
		position = 2,
		keyName = "password",
		name = "Password",
		description = "The password for that account, kept as plain text in 9lite-config.json.",
		secret = true
	)
	default String password() {
		return "";
	}
}
