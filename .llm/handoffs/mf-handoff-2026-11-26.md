# Many Faces (`mf`) handoff

**Date:** 2026-11-26  
**Repository:** https://github.com/rtayek/mf  
**Purpose:** Cold start for the next coding agent. This document summarizes the work in the retiring ChatGPT conversation; the repository, tests, and `AGENTS.md` are authoritative.

## Cold-start procedure

1. Read `AGENTS.md` at repository root and follow its authority and permission rules.
2. Inspect `git status -sb`, `git log -5 --oneline`, and the current source before changing anything. The last GitHub commit verified when preparing this handoff was `78e99167bf27e6cf639f733b47714ab31881ff36` (`added window for showing best sequences.`, 2026-11-16 UTC). Local branch state has **not** been inspected.
3. Run `./gradlew clean check` to establish a baseline, and `./gradlew run` for GUI UAT. The user reported successful testing and pushing the latest preview feature; this handoff author did not rerun the local build.
4. Discuss the next bounded task and its definition of done before substantially changing architecture. **Do not push without explicit user authorization** (`AGENTS.md`).

## Project and environment

- **MF:** JavaFX SGF game viewer/editor, with Go/KataGo analysis; source in `src/com/tayek/mf/`, tests in `tst/com/tayek/mf/`.
- **Build:** Java 25, Gradle wrapper, JavaFX 25; JUnit Jupiter. Project uses the `src` and `tst` source roots, not conventional `src/main/java`.
- **User workflow:** Windows 11, Eclipse, Git Bash, Gradle. Prefer paste-safe shell commands, UTF-8/LF files, concise instructions and usable large/high-contrast fonts. The user is an experienced programmer; communicate as a technical peer.
- **Local KataGo installation:** Previous testing used `%USERPROFILE%/tools/katago/katago.exe`, `analysis_example.cfg`, and a `kata1-tf3-b10c512-s3203M-d5937M.bin.gz` model under `models`; `KataGoPanel.startEngine()` has machine-specific cuDNN/CUDA path assumptions. Confirm paths before changing them.

## Verified repository implementation

1. `Mf.java` provides the SGF viewer/editor, independent `Analyze Copy` game window, Home and End navigation buttons, and navigation keyboard shortcuts. The copy owns a separate `GameController` snapshot.
2. `GameController.java` handles SGF paths, variations, editing, snapshots, and navigation. Home selects the root. End follows first children from the currently selected node to the end of that continuation.
3. `KataGoPosition.java` serializes the **selected SGF move history**, setup stones, pass moves, and selected variation into a KataGo analysis query. It rejects unsupported midgame setup rather than silently changing history.
4. `KataGoAdapter.java` manages the KataGo process, asynchronous JSON requests/responses, error reporting, and cleanup; `KataGoAnalysis.java` parses candidate moves, visit counts, win rates, score leads, and principal variations.
5. `LatestAnalysis.java` coalesces navigation-triggered requests, retaining only the latest queued position. `KataGoPanel.java` manages Start Auto Analysis, Stop, Close, result display, and refresh upon navigation.
6. `BoardView.java` draws the Go board, stones, labels, marks, and optional KataGo candidate overlays. The board border and coordinate labels were enlarged using the older Many Faces of Go board as a visual reference.
7. `KataGoHeatmap.java` maps up to ten KataGo candidate moves to board coordinates. The **candidate overlay is a ranked-candidate visualization**, not a full neural-network policy probability map: green indicates higher rank; circles grow with visits. The analysis panel has a checkbox to hide it.
8. `KataGoPanel.java` has a selectable candidate list; **double-click a candidate** to open `KataGoVariationPreview.java`. That preview uses a separate `GameController.Snapshot`, converts KataGo principal variation coordinates through `KataGoVariation.java`, and has Home, Back, Play/Pause, Forward, End, Close. Playback should never modify the source SGF or analysis copy.
9. Tests include `KataGoAdapterTest`, `KataGoHeatmapTest`, `KataGoVariationTest`, `LatestAnalysisTest` and other project tests. Confirm exact current test set locally.

## User acceptance and checkpoints

- The user exercised automatic KataGo refresh while navigating moves and variations. Win-rate fluctuations initially appeared but became acceptable after increasing analysis visits (current panel requests 500).
- Home/End, Start/Stop/Close, and automatic refresh were reported working; the user reported a green Gradle build and pushed.
- The enlarged wooden margin and bold coordinates looked substantially better to the user; change committed in `3c87ea5...`.
- The candidate heat map was reported working and pushed (`195631642...`).
- The independent variation preview was reported looking good, committed, and pushed (`78e99167...`). This is the latest observed milestone.
- The conversation's patch files, rebase bookkeeping accidents, and temporary build failures are historical artifacts, **not outstanding work**. Do not reapply old patches without inspecting the current tree.

## Next steps / possible backlog

- **First priority:** A brief integrated GUI regression after fresh checkout: open SGF, Analyze Copy, start engine, navigate branch, check overlay refresh, double-click candidate, play preview, verify original and analysis-copy trees remain unchanged, close all windows, verify engine termination.
- **UX:** Evaluate overall interaction across the main game, Analysis Copy, analysis results, and variation preview windows. Avoid gratuitous architectural redesign; report actual friction first.
- **Potential extensions, not yet requested for implementation:** True full-board KataGo neural policy heat map; predicted ownership/territory overlay; configurable visit count, playback speed, and preview display size. Current candidate circles use visit rank, **not** raw policy probabilities.
- **Check GitHub issue #1:** Larger board-border/coordinate text improvement was implemented and pushed; its issue may still be open. Verify issue state before closing, and do not assume closure.
- **Review opportunities:** Preview currently reconstructs the position for each step and uses `BoardPosition.play`/`pass`; check edge cases such as passes, captures, KO, invalid KataGo lines and unexpected stage closing before making further enhancements. Treat these as review points, not confirmed defects.

## Engineering boundaries and risk reminders

- Preserve SGF as source of truth. KataGo analysis and PV playback are separate, transient state and must not mutate game data.
- Keep JavaFX UI updates on the FX thread; beware stale asynchronous result publication after navigation/Stop/Close.
- Keep the heat map visual only: board move clicks and variation selection must retain their established behavior.
- Tests first for nontrivial changes; manual GUI verification is still necessary for visualization and interaction.
- Avoid new dependencies or unnecessary documentation duplication. `AGENTS.md` remains the governing agent instruction file.

## Suggested first message in a new agent session

> Please read `AGENTS.md` and `mf-handoff-2026-11-26.md` in `rtayek/mf`, inspect the current tree and recent commits, and summarize the current state. Do not modify files yet. I want to review the next small, testable improvement to KataGo analysis and variation preview.

## Recipients

**Recommended primary implementer:** **Codex**, working in the local MF checkout, because this is a concrete Java/JavaFX/Gradle coding and testing workflow. It can inspect local files and run the build when the environment permits. **Claude** is an excellent independent code/design reviewer, especially for asynchronous state and SGF correctness. **Gemini** can provide an alternate UI/design review; **Muse** may be useful for broader ideas but should not be presumed to have repo/build access without checking its integration. Use one primary owner for code changes to reduce conflicting edits.
