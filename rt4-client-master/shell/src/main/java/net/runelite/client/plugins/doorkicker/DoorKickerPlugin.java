/*
 * Copyright (c) 2020-2022, Enriath <ikada@protonmail.ch>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 *
 * Modified for 2009Lite: RuneLite's version plays the kick on
 * net.runelite.api.Player through the injected client. This client has no such
 * layer, so the door is remembered from the menu click (the same two scene
 * coordinates RuneLite takes from the menu entry) and the kick is played on
 * rt4.PlayerList.self by resetting the same sequence fields rt4.Player.animate
 * resets, without its priority check - a kick the client plays over whatever
 * the server last sent, exactly as the original plays over the server's Open
 * animation. The plane is remembered too, because scene coordinates repeat on
 * every level here. The kick also waits for the player to be standing: this
 * client draws the walk's limb frames over whatever sequence is playing
 * (Npc.render passes both to the model), so a kick set mid-walk is never seen -
 * RuneLite has no such masking and needs no wait.
 *
 * Second deviation: the door waits for the kick. The server replaces the door's
 * scenery the moment it processes the click, which is usually before the kick
 * starts, so the client was drawing an already-open door while the player
 * kicked thin air. The clicked tile - and its neighbours, since a double door is
 * two tiles - is held shut by rt4.LocChangeDelay from the click itself: the hold
 * is set before the click leaves the client, so the server's change waits in the
 * queue instead of being drawn. A gate holds two tiles out: its opened leaves are
 * drawn on tiles two away from the closed ones, and a change on one of those was
 * otherwise drawn before the kick (measured on the Lumbridge cow-field gate,
 * whose opened leaf at 61,83 arrived at cycle 77595 while the gate gave way at
 * 77637). The kick then shortens that hold to its own
 * release point, half way in, so the door swings on the kick and not on the
 * click; if the hold's deadline runs out first, the tile is put back from the
 * scenery remembered at the click. Only the client's drawing is delayed:
 * the server has the door open the whole time, so nothing is sent and its own
 * timer is untouched.
 *
 * Third deviation: the kick plays to its own end. The server sends the player's
 * animation reset for the finished door interaction about ten frames into the
 * kick - measured on the local server, 24 cycles of the animation's 52 - and
 * rt4.Player.animate stopped the kick there, so the door opened into an idle
 * pose a moment later. rt4.SeqHold keeps the animation on the local player for
 * its own length: the reset (and anything of the same or lower priority) is
 * dropped while the kick lasts, the animation ends itself on its last frame,
 * and nothing is sent to the server. The whole kick is drawn, and the door
 * gives way half way through it.
 *
 * Fourth deviation: gates are kicked too. The menu target a gate carries is its
 * own name ("Gate", "Large gate"), which RuneLite's "Door" suffix test never
 * matched, so a kicked gate played the ordinary walking pose. A target ending in
 * "Gate" is treated exactly like one ending in "Door": same Open option, same
 * reach, same hold on the clicked tile. The suffix test stays case-sensitive on
 * purpose - "Trapdoor" is a floor hatch, not a door on the tile in front of the
 * player, and it is left alone.
 */
package net.runelite.client.plugins.doorkicker;

import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.LocChangeDelay;
import rt4.Player;
import rt4.PlayerList;
import rt4.SceneGraph;
import rt4.SeqHold;
import rt4.SeqType;
import rt4.SeqTypeList;

@PluginDescriptor(
	name = "Door Kicker",
	description = "Assert your dominance against the doors",
	tags = {"meme", "door", "kick", "kicker"},
	configName = "doorkicker",
	// RuneLite's version comes from the plugin hub, so a fresh install does not
	// have it; this client ships every plugin in one list, so the default is the
	// same as never having installed it.
	enabledByDefault = false
)
public final class DoorKickerPlugin extends Plugin
{
	/**
	 * The unarmed kick attack animation, which is what RuneLite's plugin uses
	 * too. 2009scape's own unarmed attack styles are 422 (punch), 423 (kick)
	 * and 424 (block) - {@code WeaponInterface.DEFAULT_ANIMS} in the server.
	 */
	private static final int KICK_ANIMATION = 423;
	/** One tile: the player has arrived at the door and can reach it. */
	private static final int REACH = 1;
	/**
	 * When the door gives way, as a percentage of the kick's own length. Half way
	 * is the foot connecting: the leg has swung through, the door has not moved
	 * yet, and the rest of the kick carries it open.
	 */
	private static final int RELEASE_PERCENT = 50;
	/**
	 * The kick's length used when its sequence cannot be read: 320 ms, a little
	 * over a quarter of a second, well short of the real 1.04 s. Guessing short
	 * is deliberate - a door that never opens again would be far worse than one
	 * that opens early.
	 */
	private static final int FALLBACK_TOTAL_CYCLES = 16;
	/**
	 * How many ticks a clicked door stays remembered while waiting for the player
	 * to stop. Six is about 3.6 s: an autowalk door pushes the player through in
	 * two ticks, and a click a few tiles away still arrives in time. Past it the
	 * click is dropped, so a walk across the room cannot kick a door behind you.
	 */
	private static final int WAIT_TICKS = 6;
	/**
	 * How long the clicked door is held shut while the player walks up to it, in
	 * client cycles (2.4 s, four ticks). The hold starts at the click, before the
	 * click packet leaves the client, so the server's change can never be drawn
	 * early; the kick cuts it down to its own release point when it starts, and
	 * {@link #WAIT_TICKS} drops a click that never reaches a door.
	 */
	private static final int CLICK_HOLD_CYCLES = 120;

	private int doorX = -1;
	private int doorY = -1;
	private int doorPlane = -1;
	private int waitedTicks;
	/** How far a gate's hold waits: its opened leaves can be two tiles away. */
	private static final int GATE_HOLD_RADIUS = 2;
	/** How far a door's word waits: the tile and its eight neighbours. */
	private static final int DOOR_HOLD_RADIUS = 1;
	/** The most tiles one click snapshots: the 5x5 block of a gate. */
	private static final int MAX_CLOSED_TILES = 25;

	/**
	 * The clicked tile and the tiles around it, four loc layers each, as they
	 * were before the server replaced the door. Read at the click because by the
	 * kick the door is nearly always open already, and the closed one is what has
	 * to be drawn again. A door keeps 3x3 tiles and a gate 5x5, because a gate is
	 * two tiles and its opened leaves sit up to two tiles from the clicked one:
	 * the server changes every part in the same tick, and any part may be the one
	 * that was drawn early.
	 */
	private final int[] closedX = new int[MAX_CLOSED_TILES];
	private final int[] closedY = new int[MAX_CLOSED_TILES];
	private final long[][] closedKeys = new long[MAX_CLOSED_TILES][4];
	private int closedTiles;
	private int holdRadius = DOOR_HOLD_RADIUS;
	private boolean hasClosed;

	public void startUp()
	{
		forget();
	}

	public void shutDown()
	{
		forget();
		LocChangeDelay.release();
		SeqHold.clear();
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		// A new click ends an earlier kick's hold: its release either ran already
		// or the player has moved on to another door. release() replays any door
		// the kick put back, so a click during the kick cannot leave the closed
		// door drawn beside the server's open one.
		LocChangeDelay.release();
		SeqHold.clear();
		forget();
		final MenuEntry entry = event.getMenuEntry();
		if (entry == null || !isObjectAction(entry.getType()))
		{
			return;
		}
		// RuneLite compares the same two strings; the target keeps its colour
		// tag as a prefix, so endsWith still matches this client's menu. Gates
		// are the same openable on the same kind of tile and are kicked too.
		if (!"Open".equals(entry.getOption()) || !isDoorTarget(entry.getTarget()))
		{
			return;
		}
		doorX = entry.getParam0();
		doorY = entry.getParam1();
		doorPlane = Player.plane;
		waitedTicks = 0;
		hasClosed = false;
		closedTiles = 0;
		// A gate's opened leaves lie farther out than a door's other half.
		holdRadius = entry.getTarget().endsWith("Gate") ? GATE_HOLD_RADIUS : DOOR_HOLD_RADIUS;
		// The clicked tile and the block around it, since a double door is two
		// tiles and the server changes every part in the same tick. Nothing else
		// is read from the scene here.
		for (int dy = -holdRadius; dy <= holdRadius; dy++)
		{
			for (int dx = -holdRadius; dx <= holdRadius; dx++)
			{
				final int tile = closedTiles++;
				closedX[tile] = doorX + dx;
				closedY[tile] = doorY + dy;
				for (int layer = 0; layer < 4; layer++)
				{
					closedKeys[tile][layer] = LocChangeDelay.locKey(doorPlane, closedX[tile], closedY[tile], layer);
					hasClosed |= closedKeys[tile][layer] != 0L;
				}
			}
		}
		// The hold starts here, before the click is sent, so the door the server
		// opens the moment it gets the click waits in the queue instead of being
		// drawn open ahead of the kick. The kick tightens it to the release frame.
		LocChangeDelay.hold(doorPlane, doorX, doorY, CLICK_HOLD_CYCLES, holdRadius);
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (doorX < 0)
		{
			return;
		}
		final Player self = PlayerList.self;
		if (self == null || Player.plane != doorPlane || ++waitedTicks > WAIT_TICKS)
		{
			forget();
			LocChangeDelay.release();
			return;
		}

		final int dx = (self.xFine >> 7) - doorX;
		final int dy = (self.yFine >> 7) - doorY;
		if (dx * dx + dy * dy > REACH)
		{
			return;
		}
		// The walk pose is drawn over the sequence, so a kick started while the
		// queue is draining is never seen; one or two ticks later the player is
		// standing at the door and the kick plays on its own.
		if (self.movementQueueSize > 0)
		{
			return;
		}
		final int totalCycles = kickTotalCycles();
		final int releaseCycles = releasePoint(totalCycles);
		kick(self, totalCycles);
		// The hold from the click is the one that keeps the door shut; the kick
		// only says when it gives way. Re-armed here in case the click's own
		// deadline ran out while the player was still walking.
		if (!LocChangeDelay.holds(doorPlane, doorX, doorY))
		{
			LocChangeDelay.hold(doorPlane, doorX, doorY, releaseCycles, holdRadius);
		}
		LocChangeDelay.setCycles(releaseCycles);
		shutDoor(releaseCycles);
		forget();
	}

	/**
	 * Keeps the door shut until the kick lands. The hold from the click already
	 * covers the usual case - the server's change is still in the queue - and
	 * then this only re-points it at the release frame. If a change did get
	 * through before the hold (the click's deadline ran out first, or a layer
	 * changed in the same cycle as the click), the door as it was at the click is
	 * drawn again and the current one is applied when the hold ends.
	 */
	private void shutDoor(int releaseCycles)
	{
		boolean restored = false;
		// Every changed layer of every tile of the group, not just the clicked
		// one: a gate's other half was being left open through the kick whenever
		// its change got through before the hold.
		for (int tile = 0; hasClosed && tile < closedTiles; tile++)
		{
			for (int layer = 0; layer < 4; layer++)
			{
				final long closed = closedKeys[tile][layer];
				if (closed == 0L)
				{
					continue;
				}
				final long now = LocChangeDelay.locKey(doorPlane, closedX[tile], closedY[tile], layer);
				if (now == closed)
				{
					continue;
				}
				// The door as it was, drawn again for the kick, then whatever is there
				// now - the server's open door - once the kick has played. Nothing is
				// sent: this is the client's copy of a change it has already been sent.
				//
				// This is applied to the scene directly rather than pushed through
				// ChangeLocRequest: that queue skips any tile the hold covers, and the
				// hold is already on, so a pushed restore was never drawn and the door
				// stayed open through the kick (measured at Lumbridge: "Loc: queued" for
				// the closed door with no "Loc: applying" after it).
				SceneGraph.addLocModel(LocChangeDelay.idOf(closed), closedX[tile], doorPlane,
					LocChangeDelay.angleOf(closed), closedY[tile], LocChangeDelay.shapeOf(closed), layer);
				LocChangeDelay.applyLater(doorPlane, closedX[tile], closedY[tile], layer, LocChangeDelay.idOf(now),
					LocChangeDelay.shapeOf(now), LocChangeDelay.angleOf(now), releaseCycles);
				restored = true;
			}
		}
		if (!restored)
		{
			LocChangeDelay.hold(doorPlane, doorX, doorY, releaseCycles, holdRadius);
		}
	}

	/**
	 * How long the kick lasts, in client cycles. A sequence stores one delay per
	 * frame, in 20 ms cycles, and one pass over the frames is the animation.
	 */
	public static int kickTotalCycles()
	{
		// The sequence archive is null outside a started client, which is where the
		// self check runs; there is nothing to measure there.
		if (SeqTypeList.archive == null)
		{
			return FALLBACK_TOTAL_CYCLES;
		}
		final SeqType seq = SeqTypeList.get(KICK_ANIMATION);
		if (seq == null || seq.frames == null || seq.frameDelay == null || seq.frames.length == 0)
		{
			return FALLBACK_TOTAL_CYCLES;
		}
		int total = 0;
		for (int i = 0; i < seq.frames.length && i < seq.frameDelay.length; i++)
		{
			total += seq.frameDelay[i];
		}
		if (total <= 0)
		{
			return FALLBACK_TOTAL_CYCLES;
		}
		return total;
	}

	/**
	 * How long the door stays shut, in client cycles: half of the kick's own
	 * length, with the foot on the door and the rest of the kick still to play.
	 */
	public static int kickReleaseCycles()
	{
		return releasePoint(kickTotalCycles());
	}

	private static int releasePoint(int totalCycles)
	{
		return Math.max(1, totalCycles * RELEASE_PERCENT / 100);
	}

	/** Plays the kick on the local player, client side only - no packet is sent. */
	private static void kick(Player player, int totalCycles)
	{
		player.seqNextFrame = 1;
		player.seqFrame = 0;
		player.seqDelay = 0;
		player.seqMovementSteps = player.movementQueueSize;
		player.seqReplayCount = 0;
		player.seqDelayClock = 0;
		player.seqId = KICK_ANIMATION;
		// The server resets the player's animation when it finishes the door
		// interaction, a third of the way into the kick; without this the kick is
		// cut there and the door opens into an idle pose.
		SeqHold.hold(KICK_ANIMATION, totalCycles);
		System.out.println("DoorKicker: kicked the door at " + (player.xFine >> 7) + "," + (player.yFine >> 7)
			+ ", kick " + totalCycles + " cycles, opening it in " + releasePoint(totalCycles)
			+ " (cycle " + rt4.client.loop + ")");
	}

	private void forget()
	{
		doorX = -1;
		doorY = -1;
		doorPlane = -1;
		waitedTicks = 0;
	}

	/**
	 * Whether a menu target is a door or a gate. The suffix match is case
	 * sensitive, as RuneLite's was: "Trapdoor" (a floor hatch) must not match.
	 */
	private static boolean isDoorTarget(String target)
	{
		return target.endsWith("Door") || target.endsWith("Gate");
	}

	/** The five scenery options; a door is never an NPC, an item or a widget. */
	private static boolean isObjectAction(MenuAction action)
	{
		return action == MenuAction.GAME_OBJECT_FIRST_OPTION
			|| action == MenuAction.GAME_OBJECT_SECOND_OPTION
			|| action == MenuAction.GAME_OBJECT_THIRD_OPTION
			|| action == MenuAction.GAME_OBJECT_FOURTH_OPTION
			|| action == MenuAction.GAME_OBJECT_FIFTH_OPTION;
	}
}
