/*
 * 9Lite XP tracker (not RuneLite code).
 *
 * Session experience tracking per skill. The per-skill bookkeeping (actions,
 * action history, time, xp/hr, time-to-level) comes from RuneLite's vendored
 * XpStateSingle, so the numbers match what RuneLite's panel shows. The overall
 * box is the sum of those skills rather than a second XpStateSingle.
 */
package net.runelite.client.plugins.xptracker;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Experience;
import net.runelite.api.GameState;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.StatChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(
	name = "XP Tracker",
	description = "Session experience gains, xp/hr and level ups for every skill.",
	configName = "xptracker",
	tags = {"experience", "levels", "xp"},
	// RuneLite's own overall icon (a bar chart, not game art), copied with its
	// header: see docs/THIRD_PARTY.md.
	icon = "/skill_icons/overall.png"
)
public final class XpTrackerPlugin extends Plugin {
	/** The client posts one GameTick every 30 cycles of 20ms: RuneLite's 600ms tick. */
	private static final long TICK_MILLIS = 600L;
	/** A fresh rate window reports a low estimate for its first minute instead of a huge one. */
	private static final long MIN_RATE_MILLIS = 60_000L;

	/** {@code -D9lite.debugXp=true} prints why a session or a gain is or is not taken. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugXp");

	private final XpSource xpSource;
	private final ConfigManager configManager;
	private final XpTrackerPanel panel;

	private final Map<Skill, XpStateSingle> states = new EnumMap<>(Skill.class);
	private final List<Skill> order = new ArrayList<>();
	private final Set<Skill> paused = EnumSet.noneOf(Skill.class);

	/** Overall experience shown in the rate window when it last restarted. */
	private long rateBaseGained;
	/** When the current overall rate window first saw experience, 0 while it has none. */
	private long rateStartMillis;
	private boolean loggedIn;
	/** Whether a session is running for the current character. */
	private boolean sessionStarted;
	/** The account the session belongs to; 0 until the client knows it. */
	private long sessionAccount;

	public XpTrackerPlugin(XpSource xpSource, ConfigManager configManager) {
		this.xpSource = xpSource;
		this.configManager = configManager;
		this.panel = new XpTrackerPanel(this);
	}

	@Override
	public void startUp() {
		if (DEBUG) {
			System.out.println("xp-debug startUp loggedIn=" + xpSource.loggedIn()
				+ " account=" + xpSource.accountId());
		}
		sessionStarted = false;
		sessionAccount = 0L;
		reset();
	}

	@Override
	public void shutDown() {
		loggedIn = false;
		panel.refresh();
	}

	/**
	 * "Reset All": drops the counters and starts again from the current
	 * experience. Tracking continues immediately; it does not wait for a login.
	 */
	public void reset() {
		states.clear();
		order.clear();
		paused.clear();
		rateBaseGained = 0L;
		rateStartMillis = 0L;
		loggedIn = false;
		sessionStarted = false;
		sessionAccount = 0L;
		if (xpSource.loggedIn()) {
			// Started (or reset) in the middle of a session: the current
			// experience is the baseline, so the first gain is the next one.
			beginSession(xpSource.accountId());
			loggedIn = true;
		}
		panel.refresh();
	}

	private void beginSession(long account) {
		if (DEBUG) {
			System.out.println("xp-debug beginSession account=" + account);
		}
		states.clear();
		order.clear();
		paused.clear();
		rateBaseGained = 0L;
		rateStartMillis = 0L;
		sessionStarted = true;
		sessionAccount = account;
		baselineSkills();
	}

	@Subscribe
	private void onGameStateChanged(GameStateChanged event) {
		if (DEBUG) {
			System.out.println("xp-debug state=" + event.getGameState() + " session=" + sessionStarted
				+ " loggedIn=" + loggedIn);
		}
		if (event.getGameState() == GameState.LOGGED_IN) {
			// LOGGED_IN is not only a login: RT4 enters it again after every
			// region load (LoginManager.loadRegion sets LOADING, then LOGGED_IN)
			// and after a settings change. RuneLite checks the account hash for
			// this reason, so only a different character starts a new session.
			final long account = xpSource.accountId();
			if (!sessionStarted) {
				beginSession(account);
			} else if (account != 0L) {
				if (sessionAccount == 0L) {
					sessionAccount = account;
				} else if (account != sessionAccount) {
					beginSession(account);
				}
			}
			loggedIn = true;
			panel.refresh();
		} else if (loggedIn) {
			// Logged out or disconnected: freeze the session until the next login.
			// The counters stay, so logging back into the same character continues
			// the session instead of starting over.
			loggedIn = false;
		}
	}

	@Subscribe
	private void onStatChanged(StatChanged event) {
		if (DEBUG) {
			System.out.println("xp-debug stat " + event.getSkill() + "=" + event.getXp()
				+ " loggedIn=" + loggedIn + " session=" + sessionStarted
				+ " state=" + (states.get(event.getSkill()) == null ? "none"
				: states.get(event.getSkill()).getCurrentXp()));
		}
		if (!loggedIn) {
			return;
		}
		final Skill skill = event.getSkill();
		if (!xpSource.isTracked(skill)) {
			return;
		}
		final int xp = event.getXp();
		final XpStateSingle state = states.get(skill);
		if (state == null) {
			// The login's stat packets are the session's baseline, and they arrive
			// after LOGGED_IN: the first one for a skill is its current experience,
			// including 0 for a skill that has never been trained. Taking it as the
			// baseline is what makes the first gain from 0 count; skipping the
			// zero ones made that first level disappear into the baseline.
			baseline(skill, xp);
			panel.refresh();
			return;
		}
		if (xp <= 0) {
			return;
		}
		if (paused.contains(skill)) {
			return;
		}
		if (xp < state.getCurrentXp()) {
			// Experience went backwards (a stat restore or a negative lamp).
			baseline(skill, xp);
			panel.refresh();
			return;
		}

		final int previousLevel = Math.min(Experience.MAX_REAL_LEVEL,
			Experience.getLevelForXp((int) state.getCurrentXp()));
		if (!state.update(xp)) {
			return;
		}

		setGoals(state, xp);
		moveToFront(skill, configManager.getConfig(XpTrackerConfig.class).prioritizeRecentXpSkills());
		if (configManager.getConfig(XpTrackerConfig.class).levelUpLog() && event.getLevel() > previousLevel) {
			System.out.println("XP Tracker: " + skill.getName() + " is now level " + event.getLevel());
		}
		if (rateStartMillis == 0L && overallGained() > rateBaseGained) {
			rateStartMillis = System.currentTimeMillis();
		}
		panel.refresh();
	}

	@Subscribe
	private void onGameTick(GameTick event) {
		if (!loggedIn) {
			return;
		}
		// Tick every tracked skill, as RuneLite does, so xp/hr keeps decaying once
		// training stops. A paused skill stops ticking: time spent paused is not
		// training time.
		for (Map.Entry<Skill, XpStateSingle> entry : states.entrySet()) {
			if (!paused.contains(entry.getKey())) {
				entry.getValue().tick(TICK_MILLIS);
			}
		}
	}

	private void baselineSkills() {
		// At LOGGED_IN the client has not applied the login's stat block yet, so
		// every skill still reads 0. Baselining then would count the whole of the
		// next stat packet as a gain; leave the baseline to those packets instead.
		// A reset or an account change happens with the stats loaded, so it can
		// baseline every skill, including the ones still at 0.
		boolean loaded = false;
		for (Skill skill : Skill.values()) {
			if (xpSource.isTracked(skill) && xpSource.experience(skill) > 0) {
				loaded = true;
				break;
			}
		}
		if (!loaded) {
			return;
		}
		for (Skill skill : Skill.values()) {
			if (xpSource.isTracked(skill)) {
				baseline(skill, xpSource.experience(skill));
			}
		}
	}

	private void baseline(Skill skill, int xp) {
		final XpStateSingle state = new XpStateSingle(xp);
		setGoals(state, xp);
		states.put(skill, state);
		if (!order.contains(skill)) {
			order.add(skill);
		}
	}

	/**
	 * The goal is the next level, or the 200M cap once the skill is 99: 2009scape
	 * has no levels past 99, and RuneLite labels that cap as "200M".
	 */
	private static void setGoals(XpStateSingle state, int xp) {
		final int level = Math.min(Experience.MAX_REAL_LEVEL, Experience.getLevelForXp(xp));
		final int goalEndXp = level >= Experience.MAX_REAL_LEVEL
			? Experience.MAX_SKILL_XP
			: Experience.getXpForLevel(level + 1);
		state.updateGoals(xp, Experience.getXpForLevel(level), goalEndXp);
	}

	private void moveToFront(Skill skill, boolean recentFirst) {
		if (recentFirst) {
			if (!order.isEmpty() && order.get(0) == skill) {
				return;
			}
			order.remove(skill);
			order.add(0, skill);
		} else if (!order.contains(skill)) {
			order.add(skill);
		}
	}

	public void resetSkill(Skill skill) {
		states.remove(skill);
		order.remove(skill);
		paused.remove(skill);
		clampRateBase();
		panel.refresh();
	}

	public void resetOtherSkills(Skill keep) {
		states.keySet().removeIf(skill -> skill != keep);
		order.removeIf(skill -> skill != keep);
		paused.removeIf(skill -> skill != keep);
		clampRateBase();
		panel.refresh();
	}

	private void clampRateBase() {
		final int gained = overallGained();
		if (rateBaseGained > gained) {
			rateBaseGained = gained;
			rateStartMillis = 0L;
		}
	}

	public void resetSkillPerHour(Skill skill) {
		final XpStateSingle state = states.get(skill);
		if (state != null) {
			state.resetPerHour();
		}
		panel.refresh();
	}

	public void resetAllPerHour() {
		for (XpStateSingle state : states.values()) {
			state.resetPerHour();
		}
		rateBaseGained = overallGained();
		rateStartMillis = 0L;
		panel.refresh();
	}

	public void pauseSkill(Skill skill, boolean pause) {
		if (pause) {
			paused.add(skill);
		} else {
			paused.remove(skill);
		}
		panel.refresh();
	}

	public void pauseAll(boolean pause) {
		if (pause) {
			paused.addAll(states.keySet());
		} else {
			paused.clear();
		}
		panel.refresh();
	}

	public void setCompactView(Skill skill, boolean compact) {
		final XpStateSingle state = states.get(skill);
		if (state != null) {
			state.setCompactView(compact);
		}
		panel.refresh();
	}

	public boolean isTracked(Skill skill) {
		return xpSource.isTracked(skill);
	}

	/** Whether the skill has gained experience this session (so it has a box). */
	public boolean isTouched(Skill skill) {
		final XpStateSingle state = states.get(skill);
		return state != null && state.getTotalXpGained() > 0;
	}

	public boolean isPaused(Skill skill) {
		return paused.contains(skill);
	}

	public int getGained(Skill skill) {
		final XpStateSingle state = states.get(skill);
		return state == null ? 0 : state.getTotalXpGained();
	}

	public int getBaseLevel(Skill skill) {
		return xpSource.baseLevel(skill);
	}

	public long getRate(Skill skill) {
		final XpStateSingle state = states.get(skill);
		return state == null ? 0L : state.getXpHr();
	}

	XpSnapshotSingle getSnapshot(Skill skill) {
		final XpStateSingle state = states.get(skill);
		return state == null ? XpSnapshotSingle.builder().build() : state.snapshot();
	}

	XpSnapshotSingle getTotalSnapshot() {
		final int gained = overallGained();
		return XpSnapshotSingle.builder()
			.xpGainedInSession(gained)
			.xpPerHour(overallRate(gained))
			.build();
	}

	private int overallGained() {
		int gained = 0;
		for (XpStateSingle state : states.values()) {
			gained += state.getTotalXpGained();
		}
		return gained;
	}

	private int overallRate(int gained) {
		final long window = gained - rateBaseGained;
		if (window <= 0 || rateStartMillis == 0L) {
			return 0;
		}
		final long elapsed = Math.max(MIN_RATE_MILLIS, System.currentTimeMillis() - rateStartMillis);
		return (int) Math.min(Integer.MAX_VALUE, window * 3_600_000L / elapsed);
	}

	/** A copy of the display order, safe to read off the tick thread. */
	List<Skill> getOrder() {
		return new ArrayList<>(order);
	}

	public XpTrackerConfig getConfig() {
		return configManager.getConfig(XpTrackerConfig.class);
	}

	public XpTrackerPanel getPanel() {
		return panel;
	}
}
