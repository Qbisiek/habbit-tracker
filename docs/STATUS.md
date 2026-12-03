# Project status

Overwritten at the end of every session and when a session is interrupted (see
CLAUDE.md). It holds only the current state. History is in git. Read it at the start
of a session.

Last updated: 2026-12-01.

## Where we are

- Phase: implementation. M1 finished, merged into `main` and tagged `m1` by the user.
- M2 on `milestone/m2-first-habit` (pushed to `origin`, last commit `ba08e3d`):
  T2.1-T2.15 `done`, each a squash commit reviewed by `code-reviewer`. T2.15 is the first
  bugfix task, from the user's manual test (Decision 104: the Day row step button
  "+ <step> <unit>", a "+" icon for the entry form), merged as `ba08e3d`.
  No worktrees, no task branches. The user's emulator (`emulator-5554`) is running.
- App version `0.2.0` (`versionCode` 2). Debug APK of M2 with T2.15:
  `android/app/build/outputs/apk/debug/app-debug.apk`, version name
  `0.2.0-debug+ba08e3d` (built 2026-12-01; installed on `emulator-5554` with
  `adb install -r`, data kept). The user tested T2.15 on it and wants more changes of
  the Day row (see "Agreed, not yet in the documents"); results not recorded in
  `docs/manual_tests/M2.md`.
- Manual test of M2 recorded in `docs/manual_tests/M2.md` (committed by the user in
  `82dc3ca`): 38 pass, 0 fail, 11 skip. Its "Other findings" are handled: icons ->
  T2.15; "done" for partly delivered requirements -> the dashboard shows "partial";
  day history across habits -> REQUIREMENTS "Ideas for later".
- Gates: REQUIREMENTS, UX, DESIGN approved 2026-11-24; PLAN approved 2026-11-25;
  `android/CODING-GUIDELINES.md` approved 2026-11-26. Changes after the gates, approved
  by the user 2026-12-01: Decision 104 and UX section 3 (UI-DAY-ACTION Numeric), T2.15,
  `BHV-HABIT-R1` added to the Covers of T5.8 and T7.6, two ideas for later (version
  shown in the app, day history), and a third idea for later the same day (layouts of
  the Day row to choose from).
- Loop reports (not in git): `docs/reviews/code/M2/` - `loop.md`, `<task>-coder.md`,
  `<task>-review-r<N>.md`, screenshots. Deleted when the user has seen them and nothing
  in them is open.
- Uncommitted: this file and `docs/REQUIREMENTS.md` (the idea of Day row layouts).

## Agreed, not yet in the documents (user, 2026-12-01, test of T2.15)

The user wants the Day row of a numeric habit changed again. Next session: write a
Decision 105 (amends 104 and Decision 99), update `docs/UX.md` section 3 (UI-DAY-ROW,
UI-DAY-ACTION Numeric), add a `Bugfix: ` task T2.16 to M2 in `docs/PLAN.md`; the user
approves, then `/implement-milestone M2`.
1. The line under the habit name holds only the accumulated value of the day, no
   controls (later also the goal progress bar). The add controls go to the next line.
2. The "+" icon of the entry form gets its filled circle back (as the old
   `FilledTonalIconButton` "+" before T2.15), so it clearly reads as a button.
3. Order from the left: first the "+" icon (entry form), then "+ <step> <unit>"
   (the reverse of T2.15).
To clarify with the user before writing: does point 1 apply to numeric rows only or
also to binary and duration rows; where the small progress indicator goes (now beside
the name); the wrapping at large font. Different row layouts for the user to choose
are an idea for later (REQUIREMENTS section 8).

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
upgrade needs a newer plugin or a replacement); T2.15 R1-1 `docs/UX.md` section 3 gives
"Add 0.25 l" as the content description example, the app says "Add 0.25 l to Water"
(user to decide whether to align UX). Suggested by the AI, not decided: a manual pass
on an API 33 emulator before the Play release (M9).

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

- T2.15 R1-1 (see "M2 decisions"): align the content description example in UX.md or not.
- T2.15 tested visually by the user; changes agreed (section above). Still to check
  after T2.16: TalkBack reads the step button once and can activate it; the "+" icon at
  font scale 2.0.
- Skipped items of the M2 manual test that can be checked in the emulator's Settings
  (manual date / time and time zone): BHV-DAY-R1, DAY-1, DAY-2 (midnight), BHV-ENTRY-R2,
  ENTRY-4, ENTRY-21a (time zone).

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

1. Review and commit this file and `docs/REQUIREMENTS.md`.
2. Next session: clarify the open points of "Agreed, not yet in the documents", write
   Decision 105, the UX change and T2.16 (user approves), then `/implement-milestone M2`.
3. Install the new APK, check T2.16 and the skipped items above; record the results
   in the dashboard (`docs/manual_tests/M2.md`).
4. The user merges `milestone/m2-first-habit` into `main` and tags `m2`; then the
   reports in `docs/reviews/code/M2/` can be deleted.
5. Optionally: add the lessons of the loop runs to `/implement-milestone`.
6. Then M3 (the user starts it).
