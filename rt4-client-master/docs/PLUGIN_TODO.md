# High-end gear plugins todo

Requested 2026-12-18. Every plugin in this list is **on by default**
(`enabledByDefault = true`). Each plugin needs **strenuous testing**: a
headless test flag with data, parser, state and reset checks, a plugin-toggle
check, and a live check when a test server can reach the content.

| Order | Plugin | Gear | Main behaviour | Status |
|---|---|---|---|---|
| 1 | **God Wars** | Bandos, Armadyl, godswords | Read the four faction kill counts from 2009scape's own overlay (597/601/598/599), count worn god protection items, track the 10-minute altar recharge from server messages, and show boss presence plus whether another player is in each boss chamber. Boss respawn timers stay in Boss Timers. | **Done and live-checked, step 776** |
| 2 | **Corporeal Beast** | Spirit shield sigils and holy elixir | Show the beast's special-attack or stomp warning, the shield pieces owned for each spirit shield, and the respawn timer. | **Done and live-checked, step 792** |
| 3 | **Tormented Demons** | Dragon claws, dragon platebody pieces | Show the current protection prayer, shield state and prayer-drain warning. | **Done - live overlay and panel checked, step 796; shield messages covered by the synthetic test** |
| 4 | **Dagannoth Kings** | Berzerker, Archer, Seer and Warrior rings, dragon axe | Show which kings are alive, their combat styles, room position and respawn timers. | **Done - live overlay and panel checked, step 797; kill messages and respawn timers covered by the synthetic test** |
| 5 | **Kalphite Queen** | Dragon chainbody | Show phase one or phase two and the respawn timer. | **Done and live-checked, step 798** |
| 6 | **Pest Control** | Void Knight armour | Show portal health, which portals remain, spinner count and the win timer. | **Done, step 800** |
| 7 | **Mage Training Arena** | Infinity robes, master wand, mage's book | Show points per room and progress toward the next reward. | **Done and live-checked, step 801** |
| 8 | **Warriors' Guild** | Defenders up to dragon defender | Show token count and the next animated armour wave. | **Done - live tokens, current/next animated armour and defender panel checked, step 802; unclaimed dialogue and bank tokens covered by the synthetic test** |
| 9 | **King Black Dragon / Mithril dragons** | Draconic visage, dragon full helm | Optional smaller tracker; Boss Timers and Loot Tracker already cover the basics. | **Done - live KBD lair and Ancient Cavern overlay and panel checked, step 803; KBD and Mithril in view, owned gear and odds verified live** |

## Testing required for each plugin

1. **Headless flag** in `LiteUI` and `tools/selfcheck.sh` (for example
   `--god-wars-test`). It must fail loudly through `expect(...)`.
2. **Data checks** against the 2009scape server source: every NPC id, item id,
   region bound, chamber bound, message and respawn time.
3. **Parser checks**: valid values, maximum or cap values, colour tags, null,
   empty, malformed text and partial overlay rows.
4. **State checks**: enter, leave, logout, hop, connection loss, plugin
   shutdown, and cooldown persistence or reset exactly as documented.
5. **Config checks**: all new settings default to on, and the generated
   `docs/SETTINGS.md` matches (`tools/gen_settings.py --check`).
6. **Registration checks**: `--plugin-toggle-test` starts and stops every
   plugin with zero failures, and the new plugin is on by default.
7. **Live check** on the local 2009scape server when the content can be reached
   safely with a tagged test client: confirm the panel, overlay and real server
   messages or interface values. If a live check is not possible, say so and
   list the exact user checks still needed.

## Notes

- 2009scape is the source of truth. Read its handlers before writing a plugin.
- Do not add prayer automation, auto-switching or anything that plays the game
  for the player.
- Reuse existing plugins where they already cover the behaviour (for example
  Boss Timers for respawn countdowns and Loot Tracker for drops).
