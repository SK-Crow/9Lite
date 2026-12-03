# Open questions

1. **The configured test server is offline.** — **Resolved in Phase 0b.** The
   server in `2009scape-master/` was built and run locally with JDK 11 on 43595;
   the client logged in, and HD/SD plus MSAA were measured. See
   `docs/RUNNING.md` and `docs/RECON.md` §12. `test.2009scape.org` is still
   offline, but it no longer blocks runtime work.

2. **Should `client/plugins` be built for testing?** — **Resolved by AGENTS.md
   Phase 1:** implement the camera behaviour in core; the plugin path stays out
   of scope. A stock run still loads no plugin classes.

3. **Which JDK do you want recorded as canonical?** — **Resolved:** JDK 11 is
   the build/run JDK (Gradle 7.4.2), recorded in `docs/RUNNING.md`. JDK 25/27
   cannot drive this Gradle; JDK 17 was not tested.

4. **Which quest ids does the in-game quest journal colour from?** — Open. The
   Quest List panel (step 93) reads the varps the server's quest classes write
   (`super(Quests.X, index, button, points, varp, 0, 1, complete)`), and setting
   The Knight's Sword's varp 122 to its complete value with `::setvarp 122 0 7`
   turned the panel green while the in-game journal stayed red with "Quest
   Points: 0". Either the journal's colours come from different config ids inside
   the cache interface, or the journal needs a varp it was not sent. Settling it
   means completing a quest for real on the test account and looking at both.
   Nothing else depends on the answer: the panel is correct about what the server
   writes, and a quest helper would read the same varps.

5. **The local test character is back on Tutorial Island.** — Resolved (step
   103). The Commands panel sends `::` commands without the chat line, so a
   character on the island can be teleported off it: clicking `Lumbridge` in the
   panel moved the test account to the mainland, and typing `to varrock` in its
   field and pressing Enter moved it again. The tutorial interface still shows
   its "speak with Terrova" line - the stage is not marked complete - but testing
   is no longer blocked. Original note: The account
   logged in this session (name `Testtest12`, same one used since step 82) came up at
   tutorial stage 71 - "You have almost completed the tutorial. All you need to do
   now is teleport to the mainland. Just speak with Terrova" - instead of in
   Lumbridge. That step owns the chatbox, so `::` commands could not be typed, and
   no NPC with a drop table was in reach; the Skippy skip (`SkipTutorialDialogue`,
   stage 71 at 3141,3089) is what put it there. Walking to Terrova and finishing the
   tutorial in a real session is the fix; it is a one-off character state, not a
   client bug, and steps 95-96's in-game checks are waiting on it.

6. **Is the login screen's username field editable at all?** — Probably not, and
   that only matters for tests. With openbox running (the window manager is
   required for keyboard input under X11, as `RUNNING.md` says) and X input focus
   on AWT's `FocusProxy` window, `xdotool type` into the field left
   `Testertest12` unchanged and the field never drew a caret, while the same
   session's mouse clicks and middle-drag camera rotation worked. This fork's
   login screen most likely only shows the saved account, with a different
   account made from `Main Menu`. Consequence: a headless session cannot create a
   new character, so it is stuck with whatever tutorial state the saved account
   is in.

7. **Where does the fixed inventory get its slot geometry?** — Resolved (step
   172), and both plugins it was said to block already exist: `inventorytags` and
   `itemstats` are implemented and registered in `LitePluginManager`, and Inventory
   Tags paints through `InventoryBounds.absoluteSlotBounds`. The geometry comes
   from the client itself: slots are 32x32 with 10 and 4 px gaps (the loop in
   `Cs1ScriptRunner` step 134 quotes), and the absolute position is
   `Component.liteDrawX/Y`, which the layout pass records and which the probe
   showed valid and consistent with the fixed layout (step 171:
   `slot0 Rectangle[563,213,32,32]` on a 765-wide canvas, where 765 - 190 - 12 =
   563). `drawOrigin` still returns null before the first draw, and the value can
   belong to the previous canvas size for a frame after a resize. Original note:
   the item-index-to-slot constants were not exposed and there was no
   hover-a-component API.
