/*
 * 9Lite account plugin (not RuneLite code).
 *
 * The login screen in this client is a cache interface whose scripts own the
 * typed name and password, so the plugin cannot fill the boxes in. It does the
 * two things it can: it saves the name and password when the login screen sends
 * them, and it answers the client while the "Please Log In" screen is up, so
 * {@link rt4.AutoLogin} sends the saved account by itself. The player still
 * picks a world and starts the game with one click.
 *
 * Both answers are static because the client asks them from its own login code,
 * through rt4.LiteHooks, with no plugin in hand; the instance that is running is
 * the one they use, exactly as the menu swapper's left-click hook works.
 */
package net.runelite.client.plugins.account;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.LiteHooks;

@PluginDescriptor(
	name = "Account",
	description = "Remembers the account you log in with and sends it on the login screen",
	tags = {"account", "login", "username", "password"},
	configName = "account"
)
public final class AccountPlugin extends Plugin {
	private static final String GROUP = "account";

	/** The running instance, or null while the plugin is off. */
	private static volatile AccountPlugin instance;

	private final ConfigManager configManager;

	public AccountPlugin(ConfigManager configManager) {
		this.configManager = configManager;
	}

	@Override
	public void startUp() {
		instance = this;
	}

	@Override
	public void shutDown() {
		if (instance == this) {
			instance = null;
		}
	}

	/**
	 * The login screen sent a name and a password: keep them, so the next launch
	 * can send them again.
	 *
	 * <p>Called from {@code LoginManager.startLogin}, which is the same place for
	 * a hand-typed login, the saved one and the create-account flow. Only a real
	 * pair is stored, and only when it differs from what is there, so the file is
	 * not rewritten on every login.</p>
	 */
	public static void loginAttempted(String username, String password) {
		final AccountPlugin plugin = instance;
		if (plugin == null || username == null || password == null) {
			return;
		}
		final String user = username.trim();
		if (user.isEmpty() || password.isEmpty()) {
			return;
		}
		final AccountConfig config = plugin.configManager.getConfig(AccountConfig.class);
		if (!config.remember()) {
			return;
		}
		if (user.equals(config.username()) && password.equals(config.password())) {
			return;
		}
		plugin.configManager.setConfiguration(GROUP, "username", user);
		plugin.configManager.setConfiguration(GROUP, "password", password);
	}

	/**
	 * Removes a saved account, but only when it is that name. Step 521: the owner
	 * asked that the bot's account is never kept here, so the owner's own client
	 * does not sign in as the bot on the next launch.
	 *
	 * @param username the name to drop, or null
	 */
	public static void forget(String username) {
		final AccountPlugin plugin = instance;
		if (plugin == null || username == null || username.trim().isEmpty()) {
			return;
		}
		final String user = username.trim();
		final AccountConfig config = plugin.configManager.getConfig(AccountConfig.class);
		final String saved = config.username() == null ? "" : config.username().trim();
		if (!user.equalsIgnoreCase(saved)) {
			return;
		}
		plugin.configManager.setConfiguration(GROUP, "username", "");
		plugin.configManager.setConfiguration(GROUP, "password", "");
		System.out.println("Account: forgot the bot account " + user);
	}

	/**
	 * The account to send while the login screen is up, or null when the plugin
	 * is off, the setting is off, or one of the two halves is empty.
	 */
	public static LiteHooks.Account rememberedAccount() {
		final AccountPlugin plugin = instance;
		if (plugin == null) {
			return null;
		}
		final AccountConfig config = plugin.configManager.getConfig(AccountConfig.class);
		if (!config.remember()) {
			return null;
		}
		final String username = config.username() == null ? "" : config.username().trim();
		final String password = config.password() == null ? "" : config.password();
		if (username.isEmpty() || password.isEmpty()) {
			return null;
		}
		return new LiteHooks.Account(username, password);
	}
}
