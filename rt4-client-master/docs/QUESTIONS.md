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
