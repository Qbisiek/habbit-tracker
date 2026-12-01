# Project status

Overwritten at the end of every session and when a session is interrupted (see
CLAUDE.md). It holds only the current state. History is in git. Read it at the start
of a session.

Last updated: 2026-12-01.

## Where we are

- Phase: implementation. M1 finished, merged into `main` and tagged `m1` by the user.
- M2 finished on `milestone/m2-first-habit` (pushed to `origin`, last commit `3ab1e83`):
  T2.1-T2.14 `done`, each a squash commit reviewed by `code-reviewer` (T2.12 `1bda51d`,
  T2.13 `75b8d40`, T2.14 `3ab1e83`). No worktrees, no task branches; emulator stopped.
- Debug APK of the finished M2: `android/app/build/outputs/apk/debug/app-debug.apk`
  (built 2026-12-01).
- Gates: REQUIREMENTS, UX, DESIGN approved 2026-11-24; PLAN approved 2026-11-25;
  `android/CODING-GUIDELINES.md` approved 2026-11-26.
- Loop reports (not in git): `docs/reviews/code/M2/` - `loop.md`, `<task>-coder.md`,
  `<task>-review-r<N>.md`, screenshots. Deleted when the user has seen them and nothing
  in them is open.
- Uncommitted on `milestone/m2-first-habit` (for the user to review and commit):
  this file and the dashboard change (see "Implementation tooling").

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
upgrade needs a newer plugin or a replacement). Suggested by the AI, not decided: a
manual pass on an API 33 emulator before the Play release (M9).

## Implementation tooling (decided by the user, 2026-11-26)

- Coding rules, branch model (section 9) and Definition of Done (section 10):
  `android/CODING-GUIDELINES.md`. Commit format `<type>: <task ID> - <summary>`.
- `main` is protected by the PreToolUse hook `.claude/scripts/guard_main.py`; the merge
  of a milestone into `main` and its tag are done by the user.
- The AI may push `task/*` and `milestone/*` to `origin`, never force push.
- `/implement-task <ID>` with gate 1 (plan of the task) and gate 2 (report). Rule C4
  (user request 2026-11-26): when a UI layout does not work, step back and question the
  approach, prototype two or three alternatives and propose them.
- Statuses in `docs/PLAN.md` change only on the milestone branch; the dashboard is
  regenerated after every change (roadmap at the top; the "Waits on · blocks" column
  counts open tasks of the whole chain, user request 2026-11-26).
- From M2 on: the implementation loop `/implement-milestone <M>` (committed by the user
  2026-11-27, first run on M2). Settings: no gates inside a milestone; at most 3 review
  rounds (Blocking after round 3 -> `blocked`); Non-blocking findings by the coder's
  judgment, one last pass without a new review; the orchestrator rebases and
  squash-merges; at most 2 tasks in parallel in worktrees
  (`../habbit-tracker-worktrees/<id>`); at most 1 task uses the device.
- Lessons of the first run, not yet in the skill (to add, user to approve):
  `clean build --no-build-cache` (a plain clean build reused cached compile results and
  hid warnings); `git worktree remove` fails with "Filename too long" on build outputs -
  delete the folder with PowerShell `Remove-Item -LiteralPath '\\?\<path>'`, then
  `git worktree prune`; rebase before the review when a conflict is expected (T2.8);
  one merge build failed while another worktree was building (cause not captured,
  rerun green) - consider serializing the final builds; the 5-hour usage limit stopped
  a coder mid-task and `SendMessage` resumed it with nothing lost; the emulator refuses
  a time zone change from adb (a real day change is a manual check).
- Emulator without Android Studio (tested 2026-11-27): `emulator -avd
  Medium_Phone_API_37.0 -no-window -no-snapshot-save -no-audio` in the background
  boots in about 30 s; `wm dismiss-keyguard`, `screencap` and `uiautomator dump`
  work headless; `adb emu kill` stops it. A new worktree needs
  `android/local.properties` copied (not in git).
- Blocked reasons in the plan (user request 2026-12-01, uncommitted): a blocked task
  gets a line `**<id> blocked:** <reason>` in the notes under its milestone's table;
  the dashboard shows it in the task's details ("Blocked because") and as a tooltip,
  and reports a blocked task without it. Changed: `plan_dashboard.py` (also fixed:
  notes in the middle of a line and notes over several lines were lost),
  `plan_dashboard.html`, `/implement-milestone` (writes and deletes the line),
  `plan-interview` (format).
- Worktree removal: `git worktree remove` fails with "Filename too long"; the
  PowerShell tool deletes the folder only with a literal `\?\<path>` (a variable in the
  path is refused), then `git worktree prune`.

## Environment (2026-11-26)

- Android Studio Rabbit 2 (2026.2.2); the user opens `android/` (not the repo root).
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
  `settings put system font_scale` simulate other phones (reset them afterwards). There
  is no Node on the machine (the dashboard JS cannot be syntax-checked).

## Open

- Tooling: `.claude/scripts/guard_main.py` blocks every Bash command that contains the
  word `main` (also read-only ones such as `git tag --list` while on `main`, or a Python
  script that edits a file and mentions `main`); `git log --decorate` works. Possibly
  narrow the hook to writing git commands (user to decide).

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
`docs-reviewer` review of `docs/PLAN.md`.

## Next steps (the user gates every step)

1. Review and commit the dashboard / skill change and this file.
2. M2 manual test on the APK: the checklist of PLAN M2 (incl. the Polish order of
   habits), plus the manual checks in the squash commits of T2.10-T2.14 (day change
   across midnight, units in Polish, 24-hour clock, large font, TalkBack, landscape
   with the keyboard, edit of an entry after today).
3. The user merges `milestone/m2-first-habit` into `main` and tags `m2`; then the
   reports in `docs/reviews/code/M2/` can be deleted.
4. Optionally: add the lessons of the loop runs to `/implement-milestone`
   ("Implementation tooling").
5. Then M3 (the user starts it).
