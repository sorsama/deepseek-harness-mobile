# Drawer date headings: before and after

Branch `t3/fix-drawer-repeated-date-headers`, on top of main 73c48ef7 (PR #171 included).

Device: AVD `DSH_Verify`, API 30, 1080x2340 at 440 dpi, dark theme, en-US, gesture nav. App: the debug
build (`com.labteto.dshmobile.debug`). Harness: `mock-harness --ci-fixtures` (demo harness, port 3190 through
`adb reverse`), with the local patch in `fixture/demo-harness-local.patch` (not committed): the demo's
12 sessions are spread over 9-hour steps (so Today, Yesterday, Nov 27 ... Nov 24), the two projects get
every other session (so each project holds a run of days of its own, as real projects do), and
`demo-03` is pinned. Nothing else differs between the two runs: same harness, same data, same phone.

## Before (main + 73c48ef7, `apk/before.apk`), Manual order

`before/manual-top.png`, `before/manual-bottom.png`

PINNED, TODAY, YESTERDAY, NOV 27, NOV 26, NOV 25 for the first project, then YESTERDAY, NOV 27, NOV 26,
NOV 25, NOV 24 for the second: four dates named twice down one list.

## After (`apk/after.apk`)

- Manual order (the default): `after/manual-top.png`, `after/manual-bottom.png`. No date headings. The rows
  are in the harness's order, each with its own age (13min, 18h, 1d, 2d, 3d ...). PINNED is followed by a
  SESSIONS heading so the rest of the list does not read as more pinned sessions.
- Sort by last update: `after/updated-top.png`, `after/updated-bottom.png`. PINNED, TODAY, YESTERDAY,
  NOV 27, NOV 26, NOV 25, NOV 24: each day once, in order.
- Move session still works as before: `after/manual-hold-menu.png` (the hold menu offers Move session),
  `after/manual-move-lifted.png` (the row lifts, "Moving within mobile-app" and Done). The mock harness has
  no `workspace/insertSessionBefore`, so a drop is refused and the row goes back; the drop itself is covered
  by the existing reorder tests and was not changed.

## Gates

`./gradlew :mock-harness:test :sharedUi:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`
passes. `:core:jvmTest` has one failure here that is not from this change:
`EventTypeClassificationTest` compares against a local harness checkout (`G:/LAB/deepseek-harness`, dated
Nov 11) that lacks three newer event types (`job/registered`, `job/settled`, `working-directory/change`);
it skips on CI, where there is no checkout.
