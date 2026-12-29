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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Experience;
import net.runelite.api.GameState;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.StatChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.NpcList;
import rt4.PlayerList;
import rt4.client;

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

	/** How long the NPC the player faced still counts as the target, in ticks. */
	private static final int TARGET_TICKS = 6;
	/** How far from the player a dead NPC can be and still count as this kill. */
	private static final int KILL_RANGE_TILES = 15;
	/** How soon after a kill a second empty-XP despawn can split the same bank. */
	private static final int RAPID_KILL_TICKS = 10;
	/** Bank key for combat gains with no NPC the player is facing. */
	private static final int NO_TARGET = -1;
	/** Config group and key prefix of the level goals set in the panel (step 845). */
	private static final String GOAL_GROUP = "xptracker";
	private static final String GOAL_KEY = "levelGoal_";
	/** Level the goal was set at, kept until the goal is cleared or changed (step 896). */
	private static final String GOAL_START_KEY = "levelGoalStart_";
	/** How long after a combat gain its target can despawn and still count as killed. */
	private static final int KILL_XP_TICKS = 35;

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

	/**
	 * Experience each combat skill has gained since the last kill, per NPC index
	 * the player was facing. A dying NPC stays in the scene for its death
	 * animation, so hits on the next target arrive before the old one despawns;
	 * keeping a bank per target stops those hits from being counted in the
	 * previous kill.
	 */
	private final Map<Integer, Map<Skill, Integer>> xpSinceKill = new HashMap<>();
	/** Tick of the last combat gain banked for each targeted NPC index. */
	private final Map<Integer, Long> lastCombatGainTick = new HashMap<>();
	/** The NPC the player last faced, and the tick, for telling a kill from an unload. */
	private int lastTargetIndex = -1;
	private long lastTargetTick;
	private long tick;
	/** Skills that got experience from the last kill. */
	private final Set<Skill> lastKillSkills = EnumSet.noneOf(Skill.class);
	/** The last NPC type killed, so a new type starts a new kill average. */
	private int lastKilledNpcId = -1;
	/** Tick of the last counted kill, for spotting a quick second kill. */
	private long lastKillTick = -1L;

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
		xpSinceKill.clear();
		lastCombatGainTick.clear();
		lastTargetIndex = -1;
		lastKillSkills.clear();
		lastKilledNpcId = -1;
		lastKillTick = -1L;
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
		xpSinceKill.clear();
		lastCombatGainTick.clear();
		lastTargetIndex = -1;
		lastKillSkills.clear();
		lastKilledNpcId = -1;
		lastKillTick = -1L;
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
				: states.get(event.getSkill()).getCurrentXp())
				+ " tick=" + tick + " face=" + (PlayerList.self == null ? -1 : PlayerList.self.faceEntity));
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
		// One action of a kill skill is one kill, not one hit.
		final boolean killSkill = XpInfoBox.isKillSkill(skill);
		if (killSkill) {
			// A combat gain is part of a kill, not an action of its own: it is
			// banked here and becomes one kill when the NPC dies.
			final int gained = xp - (int) state.getCurrentXp();
			if (gained > 0) {
				final int target = killTargetIndex();
				xpSinceKill.computeIfAbsent(target, key -> new EnumMap<>(Skill.class))
					.merge(skill, gained, Integer::sum);
				lastCombatGainTick.put(target, tick);
			}
		}
		if (!state.update(xp, !killSkill)) {
			return;
		}

		setGoals(skill, state, xp);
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
		tick++;
		if (!loggedIn) {
			return;
		}
		// Remember what the player is facing: an attack sets this to the NPC's
		// index, and the server clears it when the NPC dies, one packet before
		// the removal the despawn handler sees.
		if (PlayerList.self != null) {
			final int facing = PlayerList.self.faceEntity;
			if (facing >= 0 && facing < 32768) {
				lastTargetIndex = facing;
				lastTargetTick = tick;
			}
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

	/**
	 * The NPC index a combat gain belongs to: the NPC the player is facing, or
	 * the last NPC faced if the facing update has not arrived.
	 */
	private int killTargetIndex() {
		if (PlayerList.self == null) {
			return NO_TARGET;
		}
		final int facing = PlayerList.self.faceEntity;
		if (facing >= 0 && facing < NpcList.npcs.length && facing < 32768) {
			final rt4.Npc npc = NpcList.npcs[facing];
			if (npc != null && npc.type != null) {
				return facing;
			}
		}
		if (lastTargetIndex >= 0 && tick - lastTargetTick <= TARGET_TICKS) {
			return lastTargetIndex;
		}
		return NO_TARGET;
	}

	/**
	 * An NPC left the scene. When it was this player's kill, the experience banked
	 * for that NPC becomes one action per combat skill it went to, so the panel's
	 * "Actions" figure is the number of kills to the next level.
	 */
	@Subscribe
	private void onNpcDespawned(NpcDespawned event) {
		if (!loggedIn || PlayerList.self == null || event.getNpc() == null) {
			return;
		}
		final int index = event.getNpc().getIndex();
		if (index < 0 || index >= NpcList.npcs.length) {
			return;
		}
		final rt4.Npc npc = NpcList.npcs[index];
		if (npc == null || npc.type == null) {
			return;
		}
		// Remove this NPC's bank either way, so an unloaded target leaves no
		// experience behind for a later NPC that reuses its index.
		Map<Skill, Integer> bank = xpSinceKill.remove(index);
		final Long lastGain = lastCombatGainTick.remove(index);
		// If the player already faced the next cow before this one's death
		// animation ended, its facing and hitsplat can be gone by the despawn.
		// Recent combat experience banked on this NPC still shows it was killed.
		final int distance = Math.max(Math.abs(npc.xFine - PlayerList.self.xFine),
			Math.abs(npc.yFine - PlayerList.self.yFine)) / 128;
		final boolean killed = isKill(index, npc)
			|| (distance <= KILL_RANGE_TILES && npc.type.combatLevel > 0
				&& bank != null && !bank.isEmpty() && lastGain != null
				&& tick - lastGain <= KILL_XP_TICKS);
		if (!killed) {
			return;
		}
		if (bank == null || bank.isEmpty()) {
			bank = xpSinceKill.remove(NO_TARGET);
			lastCombatGainTick.remove(NO_TARGET);
		}
		if (DEBUG) {
			System.out.println("xp-debug kill " + index + " " + npc.type.name + " xp=" + bank
				+ " tick=" + tick);
		}
		if (bank != null && !bank.isEmpty()) {
			final int npcId = npc.type.id;
			if (npcId != lastKilledNpcId) {
				// A different monster killed later: start its own kill average.
				for (Skill skill : Skill.values()) {
					final XpStateSingle state = states.get(skill);
					if (state != null && XpInfoBox.isKillSkill(skill)) {
						state.resetKillHistory();
					}
				}
				lastKillSkills.clear();
			}
			for (Map.Entry<Skill, Integer> entry : bank.entrySet()) {
				final XpStateSingle state = states.get(entry.getKey());
				if (state != null) {
					state.recordKill(entry.getValue());
				}
			}
			lastKillSkills.clear();
			lastKillSkills.addAll(bank.keySet());
			lastKilledNpcId = npcId;
			lastKillTick = tick;
			panel.refresh();
		} else if (lastKillTick >= 0L && tick - lastKillTick <= RAPID_KILL_TICKS && !lastKillSkills.isEmpty()) {
			// A second death soon after the first can share its experience
			// bank. Add a zero sample so the average counts both kills.
			if (DEBUG) {
				System.out.println("xp-debug rapid kill " + index + " tick=" + tick
					+ " after=" + lastKillTick + " skills=" + lastKillSkills);
			}
			for (Skill skill : lastKillSkills) {
				final XpStateSingle state = states.get(skill);
				if (state != null) {
					state.recordKill(0);
				}
			}
			lastKillTick = tick;
			panel.refresh();
		}
	}

	/**
	 * Whether a despawned NPC was killed rather than unloaded. The server never
	 * says so: the NPC facing the player, the player facing the NPC, a target the
	 * player attacked in the last few ticks, or a hitsplat still on screen all
	 * mean a fight, and any one of them is enough. An NPC that walked out of the
	 * loaded scene faces where it is going and has none of them. The distance limit
	 * keeps an NPC across the map out of it.
	 */
	private boolean isKill(int index, rt4.Npc npc) {
		if (npc.type == null || npc.type.combatLevel <= 0) {
			return false;
		}
		final int distance = Math.max(Math.abs(npc.xFine - PlayerList.self.xFine),
			Math.abs(npc.yFine - PlayerList.self.yFine)) / 128;
		if (distance > KILL_RANGE_TILES) {
			return false;
		}
		if (lastTargetIndex == index && tick - lastTargetTick <= TARGET_TICKS) {
			return true;
		}
		if (npc.faceEntity == 32768 + PlayerList.selfId) {
			return true;
		}
		if (npc.faceEntity >= 0 && npc.faceEntity < 32768
			&& PlayerList.self.faceEntity == npc.faceEntity) {
			return true;
		}
		for (int i = 0; i < npc.hitVisibleUntil.length; i++) {
			if (npc.hitVisibleUntil[i] > client.loop) {
				return true;
			}
		}
		return false;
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
		setGoals(skill, state, xp);
		states.put(skill, state);
		if (!order.contains(skill)) {
			order.add(skill);
		}
	}

	/**
	 * The goal is the target level set in the panel while it is above the current
	 * level; otherwise it is the next level, or the 200M cap once the skill is 99:
	 * 2009scape has no levels past 99, and RuneLite labels that cap as "200M".
	 * Step 896: while a goal is active the bar starts at the level the goal was
	 * set at, not the current level, so a level-up does not shrink the gap and
	 * drop the percentage. Without a goal the bar runs from the current level to
	 * the next. A goal that spans several levels shows one divider per level.
	 */
	private void setGoals(Skill skill, XpStateSingle state, int xp) {
		final int level = Math.min(Experience.MAX_REAL_LEVEL, Experience.getLevelForXp(xp));
		final int goal = getGoalLevel(skill);
		final int goalStartXp;
		final int goalEndXp;
		if (goal > level && goal <= Experience.MAX_REAL_LEVEL) {
			int start = getGoalStartLevel(skill);
			if (start <= 0 || start > level) {
				// A goal saved before this step, or edited by hand: start where
				// the skill is now and keep that for the later levels too.
				start = level;
				configManager.setConfiguration(GOAL_GROUP, GOAL_START_KEY + skill.name(), start);
			}
			goalStartXp = Experience.getXpForLevel(start);
			goalEndXp = Experience.getXpForLevel(goal);
		} else {
			goalStartXp = Experience.getXpForLevel(level);
			goalEndXp = level >= Experience.MAX_REAL_LEVEL
				? Experience.MAX_SKILL_XP
				: Experience.getXpForLevel(level + 1);
		}
		state.updateGoals(xp, goalStartXp, goalEndXp);
	}

	/** The level goal set for a skill in the panel, or 0 when it has none. */
	public int getGoalLevel(Skill skill) {
		try {
			final Integer level = configManager.getConfiguration(GOAL_GROUP, GOAL_KEY + skill.name(), Integer.class);
			return level == null ? 0 : level;
		} catch (RuntimeException ex) {
			// A value edited by hand that is not a number counts as no goal.
			return 0;
		}
	}

	/** Sets a skill's level goal (1 to 99) from the panel and redraws its bar. */
	public void setGoal(Skill skill, int level) {
		if (level < 1 || level > Experience.MAX_REAL_LEVEL) {
			return;
		}
		final int oldGoal = getGoalLevel(skill);
		configManager.setConfiguration(GOAL_GROUP, GOAL_KEY + skill.name(), level);
		final XpStateSingle state = states.get(skill);
		final long xp = state != null ? state.getCurrentXp() : xpSource.experience(skill);
		final int current = Math.min(Experience.MAX_REAL_LEVEL, Experience.getLevelForXp((int) xp));
		// Step 896: a new goal (or one with no saved start) starts where the skill
		// is now; the same goal set again keeps its original start. A goal at or
		// below the current level is already reached, so it keeps no start.
		if (level > current && (oldGoal != level || getGoalStartLevel(skill) == 0)) {
			configManager.setConfiguration(GOAL_GROUP, GOAL_START_KEY + skill.name(), current);
		} else if (level <= current) {
			configManager.unsetConfiguration(GOAL_GROUP, GOAL_START_KEY + skill.name());
		}
		if (state != null) {
			setGoals(skill, state, (int) state.getCurrentXp());
		}
		panel.refresh();
	}

	/** The level the skill's goal was set at, or 0 when none is saved. */
	public int getGoalStartLevel(Skill skill) {
		try {
			final Integer level = configManager.getConfiguration(GOAL_GROUP, GOAL_START_KEY + skill.name(), Integer.class);
			return level == null ? 0 : level;
		} catch (RuntimeException ex) {
			return 0;
		}
	}

	/** The level the skill's bar starts at: the goal's start level, else the current level. */
	public int getBarStartLevel(Skill skill) {
		final XpStateSingle state = states.get(skill);
		return state == null ? 0 : state.snapshot().getStartLevel();
	}

	/** The skill's progress from the bar's start to its end, as a percentage. */
	public double getProgress(Skill skill) {
		return getSnapshot(skill).getSkillProgressToGoal();
	}

	/**
	 * The level the skill's bar ends at: its goal while the goal is above the
	 * current level, otherwise the next level (99, the 200M cap, at level 99).
	 */
	public int getBarEndLevel(Skill skill) {
		final XpStateSingle state = states.get(skill);
		return state == null ? 0 : state.snapshot().getEndLevel();
	}

	/** Removes a skill's level goal from the panel, with its saved start level. */
	public void clearGoal(Skill skill) {
		configManager.unsetConfiguration(GOAL_GROUP, GOAL_KEY + skill.name());
		configManager.unsetConfiguration(GOAL_GROUP, GOAL_START_KEY + skill.name());
		final XpStateSingle state = states.get(skill);
		if (state != null) {
			setGoals(skill, state, (int) state.getCurrentXp());
		}
		panel.refresh();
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

	/**
	 * The kill arithmetic, for the headless self-test: a combat skill at level 40
	 * where one kill is 200 experience, then a kill worth 100. The number the
	 * panel's "Actions" label shows is the kills left, worked out from the last
	 * kill's experience, not from an average of hits.
	 */
	public static String killTestSummary() {
		final int startXp = Experience.getXpForLevel(40);
		final int nextLevelXp = Experience.getXpForLevel(41);
		final XpStateSingle state = new XpStateSingle(startXp);
		state.updateGoals(startXp, startXp, nextLevelXp);
		// Two hits of a fight (120 then 80) end in one kill worth 200.
		state.update(startXp + 120, false);
		state.update(startXp + 200, false);
		state.recordKill(200);
		final XpSnapshotSingle first = state.snapshot();
		// A second kill worth 100 joins the rolling average (150 per kill).
		state.update(startXp + 300, false);
		state.recordKill(100);
		final XpSnapshotSingle second = state.snapshot();

		// Two kills (200 each) in quick succession: all 400 experience arrives
		// before the first despawn, then the second despawn has no new bank.
		final XpStateSingle rapid = new XpStateSingle(startXp);
		rapid.updateGoals(startXp, startXp, nextLevelXp);
		rapid.update(startXp + 400, false);
		rapid.recordKill(400);
		final int rapidBefore = rapid.snapshot().getActionsRemainingToGoal();
		rapid.recordKill(0);
		final XpSnapshotSingle rapidAfter = rapid.snapshot();

		// The same pair with the bank split across the two despawns (300 + 100).
		final XpStateSingle split = new XpStateSingle(startXp);
		split.updateGoals(startXp, startXp, nextLevelXp);
		split.update(startXp + 300, false);
		split.recordKill(300);
		split.update(startXp + 400, false);
		split.recordKill(100);
		final XpSnapshotSingle splitAfter = split.snapshot();

		return "first=" + first.getActionsRemainingToGoal()
			+ " second=" + second.getActionsRemainingToGoal()
			+ " done=" + second.getActionsInSession()
			+ " xpLeft=" + second.getXpRemainingToGoal()
			+ " rapidBefore=" + rapidBefore
			+ " rapidAfter=" + rapidAfter.getActionsRemainingToGoal()
			+ " rapidDone=" + rapidAfter.getActionsInSession()
			+ " split=" + splitAfter.getActionsRemainingToGoal();
	}

	/**
	 * The level dividers of a bar that runs from level 21 to a goal of level 25,
	 * for the headless self-test: the bar must cross the boundaries of levels
	 * 22, 23 and 24, so it has three dividers.
	 */
	public static String dividerTestSummary() {
		final int xp = Experience.getXpForLevel(21);
		final XpStateSingle state = new XpStateSingle(xp);
		state.updateGoals(xp, Experience.getXpForLevel(21), Experience.getXpForLevel(25));
		final XpSnapshotSingle snapshot = state.snapshot();
		return "levels=" + snapshot.getStartLevel() + "->" + snapshot.getEndLevel()
			+ " dividers=" + XpInfoBox.levelDividers(snapshot);
	}

	public XpTrackerConfig getConfig() {
		return configManager.getConfig(XpTrackerConfig.class);
	}

	public XpTrackerPanel getPanel() {
		return panel;
	}
}
