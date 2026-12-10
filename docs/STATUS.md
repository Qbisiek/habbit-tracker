# Project status

Overwritten at the end of every session and when a session is interrupted (see
CLAUDE.md). It holds only the current state. History is in git. Read it at the start
of a session.

Last updated: 2026-12-10.

## Where we are

- Phase: implementation. M1 and M2 finished, merged into `main` and tagged `m1` / `m2`
  by the user. M3 in progress on `milestone/m3-export-import` (from `main` 7139b47,
  pushed to `origin`, last commit 73433c6), checked out in the repo root.
- M3 loop (`/implement-milestone M3`) PAUSED 2026-12-10 by the user (usage limit), no
  agent running:
  - `done` (squash commits): T3.9 `709dede`, T3.1 `0a8c529`, T3.2 `d3c9f2d`,
    T3.3 `73433c6`.
  - `in progress`: T3.4 - coder round 1 finished (branch `task/t3.4-format-rules`,
    commits 89e48ba, d06d868, 1478167, build green, report `T3.4-coder.md`), worktree
    `../habbit-tracker-worktrees/T3.4` kept. Next: review round 1 (new
    `code-reviewer`), then rebase, build, squash-merge.
  - Waiting: T3.5 (needs T3.4), T3.6, T3.7, T3.8.
  - Loop log and reports: `docs/reviews/code/M3/` (`loop.md`, `<task>-coder.md`,
    `<task>-review-r1.md`).
  - Notes for T3.5 (from the reviews): a test that the format version the adapter
    writes (`BackupFileV1.FORMAT_VERSION`) equals Domain's `CURRENT_FORMAT_VERSION`
    (or the adapter writes the Domain constant); Domain must map a storage failure of
    the import (thrown, rolled back) to "import failed" without naming Android
    exceptions, rethrowing `CancellationException`; a format version below 1 maps to
    "damaged"; wire the Backup file adapter in `AppContainer` and add a fake of its
    port; a failure switch for `FakeStorage`.
  - Manual-test notes for the end of M3: Binary and Duration habits of an imported
    file are stored but not shown until M7 (if all non-archived habits are such, the
    Day screen shows "all archived"); T3.8's sample file stays Numeric-only; export to
    and import from a cloud provider (e.g. Drive).
  - The Room schema is version 2: the M2 data on `emulator-5554` are gone (as planned).
- M2: tasks T2.1-T2.16 `done`, each a squash commit reviewed by `code-reviewer`.
  Bugfixes from the user's tests: T2.15 (Decision 104) and T2.16 (Decision 105: Day row
  in three lines - name; value of the day and later the indicator; controls - Binary
  in two lines; Numeric controls "+" in a filled circle, then "+ <step> <unit>"). No
  The user's emulator (`emulator-5554`) is running; the instrumented tests of T3.2
  installed debug builds of M3 on it.
- Manual test of M2 in `docs/manual_tests/M2.md`: 44 pass, 0 fail, 5 skip. The time
  zone and midnight items were checked by the AI on the emulator 2026-12-10; T2.16
  (TalkBack, font scale 2.0) by the user. Remaining skips: REQ-C2, BHV-ENTRY-R3, R4, R5,
  BHV-HABIT-R1 (not testable in M2).
- Gates: REQUIREMENTS, UX, DESIGN approved 2026-11-24; PLAN approved 2026-11-25;
  `android/CODING-GUIDELINES.md` approved 2026-11-26. Changes after the gates approved
  by the user: 2026-12-01 Decision 104, T2.15, `BHV-HABIT-R1` in T5.8 / T7.6, three
  ideas for later; 2026-12-03 Decision 105, UX section 3 (UI-DAY-ROW, UI-DAY-ACTION
  Numeric, UI-DAY-INDICATOR beside the value; content description example "Add 0.25 l
  to Water", closes T2.15 R1-1), T2.16; 2026-12-10 (from the user's review of the M2
  code) Decision 106 (separate Data operations *create habit* and *save habit*, amends
  Decision 59) in `DESIGN.md` section 3, T3.9 (rename `AppDependencies` ->
  `AppContainer`, `HabitFormPresenter.edit` -> `updateInput`), notes to T4.1 and T5.4.
- Loop reports of M2 (`docs/reviews/code/M2/`) deleted 2026-12-10 after the merge.
- Uncommitted: this file (on `milestone/m3-export-import`).
- Review of the M2 code by the user (2026-12-10), kept as is after discussion: the
  validation of the habit draft (including the "+" step) stays in Domain (the step is
  stored and used by `addPlusStep`, and import checks BHV-HABIT-R1 too); `createdAt` and
  `archivedOn` stay in `Habit` (the user sees them as metadata, but accepts them: order
  and archive rules use them); Presentation keeps observing the Room `Flow` through the
  `Habits` port (no manual refresh by the writer).
- Explainer page of the create-habit data flow (claude.ai artifact, private, for the
  user): https://claude.ai/artifact/6NQAWiKochrRzok4GW4h7M.

## M2 decisions of the user

Q1-Q10 answered and done. Q9 (2026-12-01): a "+" step equal to the new unit's default
after a unit change counts as unset (kept as is). Q10 (2026-12-01): animal-sniffer
checks `domain` against API 33, because the app is meant for Google Play (T2.14).
Notes for later tasks: T4.1 shares the trimming of create/edit and decides
`createHabit` vs `saveHabit`; T7.1 creates the undo offer only when the stored entry
existed and reuses `CurrentUndoOffer.withdrawIfConflictingWith`; T7.8 decides whether
the Numeric date and time fields become hand-editable like Duration (T2.12 R1-3); M4:
"+" on a habit deleted while its row is shown crashes (BHV-HABIT-R3); T3.2 is the
first schema change and must increase the Room `version`. Left open: T2.12 R1-1 the
entry form re-checks "not after now" only on actions (Domain checks again on Save);
T2.14 R1-2 animal-sniffer 2.0.1 uses Gradle APIs removed in Gradle 10/11 (a Gradle 10
upgrade needs a newer plugin or a replacement). T2.16 R1-1 closed (user checked
TalkBack, 2026-12-10). 2026-12-10: at font scale 2.0 the end of the date in the numeric
entry form runs over the field border - accepted for v1, no bugfix task. The Day row of
a binary habit at font scale 2.0 is to be checked once binary habits can be created.
Suggested by the AI, not decided: a manual pass on an API 33 emulator before the Play
release (M9).

## Implementation tooling (decided by the user)

- Coding rules, branch model (section 9) and Definition of Done (section 10):
  `android/CODING-GUIDELINES.md`. Commit format `<type>: <task ID> - <summary>`.
- `main` is protected by the PreToolUse hook `.claude/scripts/guard_main.py`. Narrowed
  2026-12-01 (user decision): it checks only real git invocations (simple commands whose
  first word is `git`, parsed with quotes; heredoc and here-string bodies ignored), so
  text that only mentions git or `main` passes; `git tag` on `main` is blocked only
  when it creates or deletes a tag. Merge of a milestone into `main` and its tag: user.
- The AI may push `task/*` and `milestone/*` to `origin`, never force push.
- App version (2026-12-01): `0.<N>.0`, `versionCode` N (milestone number), raised by the
  AI at the end of a milestone before the APK (`CODING-GUIDELINES.md` section 9); debug
  builds add `-debug+<short hash>` (`.dirty` with uncommitted changes).
- `/implement-task <ID>` with gate 1 (plan of the task) and gate 2 (report). Rule C4
  (user request 2026-11-26): when a UI layout does not work, step back and question the
  approach, prototype two or three alternatives and propose them.
- Statuses in `docs/PLAN.md` change only on the milestone branch; the dashboard is
  regenerated after every change.
- Dashboard (2026-12-01): in an open milestone, "Requirements covered and manual test"
  is a tree (Manual test sentences `M<N>-MT<n>`, REQ-*, then sections 7.x with rules
  and scenarios, each opening to its full text); a state "partial" when open tasks of
  other milestones cover the ID too. Manual test results: pass / fail / skip with notes
  and "Other findings", written by the page to `docs/manual_tests/M<N>.md` (in git)
  through the File System Access API once the user connects the folder (Edge / Chrome;
  the handle is kept in IndexedDB); a file changed on disk is reloaded, never
  overwritten. Tasks titled `Bugfix: ...` are marked and counted (plan-interview format).
- From M2 on: the implementation loop `/implement-milestone <M>`. Settings: no gates
  inside a milestone; at most 3 review rounds (Blocking after round 3 -> `blocked`);
  Non-blocking findings by the coder's judgment, one last pass without a new review;
  the orchestrator rebases and squash-merges; at most 2 tasks in parallel in worktrees
  (`../habbit-tracker-worktrees/<id>`); at most 1 task uses the device. Blocked tasks
  get a `**<id> blocked:** <reason>` line under the milestone's table.
- Lessons of the loop runs, not yet in the skill (to add, user to approve):
  `clean build --no-build-cache` (a plain clean build reused cached compile results and
  hid warnings); worktree removal: `git worktree remove` fails with "Filename too
  long" - the PowerShell tool deletes the folder only with a literal
  `Remove-Item -LiteralPath '\\?\<path>'` (a variable in the path is refused), then
  `git worktree prune`; rebase before the review when a conflict is expected (T2.8);
  one merge build failed while another worktree was building (cause not captured,
  rerun green) - consider serializing the final builds; the 5-hour usage limit stopped
  a coder mid-task and `SendMessage` resumed it with nothing lost; the emulator refuses
  a time zone change from adb; on the user's emulator a coder must not clear app data
  or run `connectedAndroidTest` (it uninstalls the app) - in T2.15 the coder backed up
  the app database with run-as and restored it after its check (identical files).
- Emulator without Android Studio (tested 2026-11-27): `emulator -avd
  Medium_Phone_API_37.0 -no-window -no-snapshot-save -no-audio` in the background
  boots in about 30 s; `wm dismiss-keyguard`, `screencap` and `uiautomator dump`
  work headless; `adb emu kill` stops it. A new worktree needs
  `android/local.properties` copied (not in git).
- Time and time zone on the emulator (2026-12-10): `adb shell cmd time_zone_detector
  set_time_zone_state_for_tests --zone_id <Olson ID> --user_should_confirm_id false`
  changes the zone (`suggest_manual_time_zone` / `suggest_manual_time` are refused to
  the shell). The clock is set by hand in Settings > Date & time (auto time off with
  `cmd time_detector set_auto_detection_enabled false`; with `settings put system
  time_12_24 24` the text input of the time picker needs no AM/PM). Afterwards: auto
  time and zone back on, `settings delete system time_12_24`. The app database was
  backed up and restored with run-as (identical checksums).

## Environment (2026-11-26)

- Android Studio Rabbit 2 (2026.2.2); the user opens `android/` (not the repo root).
  Its built-in terminal throws an IDE exception from command completion
  (`TerminalCommandCompletionTypingListener`); a command typed there may not run - use
  a separate PowerShell window.
- SDK in `%LOCALAPPDATA%\Android\Sdk` (platforms 37.0 and 37.2, build-tools 36.0.0,
  emulator API 37, AVD "Medium_Phone_API_37.0"). JDK: the JetBrains Runtime 25 of
  Android Studio; the daemon JVM is fixed by `android/gradle/gradle-daemon-jvm.properties`
  (in git; keeping it is the AI's recommendation, not confirmed by the user).
- Avast HTTPS scanning was switched off by the user: with it on, Java and git (OpenSSL)
  reject the certificates and Gradle cannot download anything.
- The AI adds files to commits by name, not with `git add -A`.
- Emulator checks by the AI: adb with `uiautomator dump` and screenshots work; in Git
  Bash set `MSYS_NO_PATHCONV=1` for device paths; `am kill` did not kill the process,
  `adb shell run-as kubisp.habittracker kill -9 <pid>` did; `wm density` and
  `settings put system font_scale` simulate other phones (reset them afterwards). An
  app installed by Android Studio "Run" has the `TEST_ONLY` flag; `adb install -r` of
  the Gradle APK replaces it and keeps the data. No Node on the machine; JS of the
  dashboard is checked with headless Edge (`msedge --headless=new --dump-dom` /
  `--screenshot`).

## Open

Questions for the user from the M3 loop (to answer at the end of the loop):
- T3.1 review R1-7: write the half-open midnight boundary into `docs/DESIGN.md`
  (section 3 Entries port or the G8 note in section 8)? A Duration entry ending at
  00:00 is not part of the next day; FakeStorage and the Room query of T3.2 already
  follow it (tested).
- T3.9 review R1-1: rename `NumericEntryFormPresenter.edit` (and maybe its `update`)
  like `HabitFormPresenter.edit` -> `updateInput`, in a small follow-up task?

## Deferred (consciously, by the user)

From the review of the second design loop (report deleted):
- M4 placeholders in Decisions 73, 76, 79, 81.
- M5 diagram arrow App -> GUI / Platform services "creates".
- M8 Map by topic in DESIGN has no Language entry.
- S1 split the Domain tests sentence of DESIGN 8 by topic with BHV IDs.
- S2 shorten "Resolved" 22-26 in DESIGN 10.
- Decision 92 bundles several decisions in one row (cosmetic).
(M7, UX 8 item 4, was resolved by T1.8.)
Tooling, optional, later: a convergence rule for `/design-loop`; links for IDs
(`BHV-*`, `Decision N`, `UI-*`) as Markdown anchors with a script; an optional
`docs-reviewer` review of `docs/PLAN.md`; a link from scenarios to their parent rule
and REQ (variant B of the requirements tree, if grouping by section is not enough).

## Next steps (the user gates every step)

1. Review and commit this file (on `milestone/m3-export-import`).
2. Resume the loop: `/implement-milestone M3` (it resumes the T3.4 worktree; T3.4
   needs review round 1).
3. Answer the questions in "Open" when the loop reports.
