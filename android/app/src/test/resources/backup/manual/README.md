# Backup files for the manual tests

Files for the manual test of a milestone (`docs/PLAN.md`, "Manual test"). They are
checked by `ManualTestBackupFilesTest` (app unit tests), so they stay valid for the
format and the rules of the app; the counts below are pinned there too. Later
milestones extend the files (T4.8, T5.11, T6.8, T7.10, T8.8) together with this README
and that test.

- `test-data.json` - test data to import in both modes: 6 numeric habits that build a
  habit (Water, Steps, Fruit, Reading, Running, Push-ups; Fruit has a custom unit,
  Reading, Running and Push-ups a "+" step of their own) with 218 entries from 17 Nov
  to 20 Dec 2026 (the last ones on 20 Dec), exported on 20 Dec 2026. No goals, no quit
  habits, no archived habits, no Binary or Duration habits yet: the app shows them
  only in later milestones.
- `rejected-invalid-entry.json` - a complete file whose last entry has the value 0
  (BHV-IMPORT-R4): rejected as damaged.
- `rejected-newer-version.json` - a file of format version 99: rejected as a file of
  a newer version.

## Copy them to the device

```
adb push test-data.json rejected-invalid-entry.json rejected-newer-version.json /sdcard/Download/
```

(in Git Bash prefix the command with `MSYS_NO_PATHCONV=1`), or copy them through a
cloud drive. Import is in the menu "More options" of the Habits screen.

## Manual test of M3

1. Import `test-data.json`. The summary shows "Exported on Dec 20, 2026", 6 habits,
   218 entries, and a line about habits with the same name only if the app has
   habits with these names.
2. Choose *Replace all*, then Replace. Message "Imported 6 habits and 218 entries";
   the Habits screen lists exactly the 6 habits. On the Day screen go back to 20 Dec
   (e.g. Steps 8,890 steps) and earlier days.
3. Import `test-data.json` again and choose *Add to existing*. The summary says "6
   habits have the same name as existing ones"; afterwards the Habits screen lists 12
   habits (each name twice) and the Day screen of 20 Dec shows both copies with the
   same values.
4. Export (menu "More options"), then import the exported file: the summary shows the
   export date of today and the counts of the data in the app (12 habits, 436
   entries after step 3).
5. Import `rejected-invalid-entry.json`: "This file cannot be imported: it is damaged."
   Import `rejected-newer-version.json`: "... it is from a newer version of the app."
   After each, the Habits list and the Day screen are unchanged.
