# Task 13 report
Commit 14aabbe. Full JVM suite: 124 tests, 0 failures (new: AppNavigatorTest 3, PcSwitchTest 1; SmokeTest green, unedited).
Command: ./gradlew :app:testDebugUnitTest

## Implemented (prototype values)
- BottomBar: 86 dp (1 dp border + row min 85), padding 8/10/max(24,inset), bg at .94 alpha, tab pill 60x32 r16, icon 22sp, label 12sp 600/500, accSoft/accInk when active, FILL icon.
- PcSwitch 46x28 r14 acc/off, knob 22 at x 21/3 (200 ms). Segmented: pad 3 r12 surf2, option 36 high r9, 14sp/500, shadow when active.
- PcChip 36 high pad 14 r18 14sp/500 (Ink: ink/bg; Accent: acc/onAcc); trailing mono 11sp .7 alpha.
- PcSheet: Dialog, scrim #08090B at .48, surf r28 top, pad 10/20/max(34,inset), handle 36x4.
- ToastHost: 2.6 s, margins 16, pad 14/16, r16, ink on bg, check_circle filled 20; ToastState re-shows same text.
- PrimaryButton 56 r16 ink/bg 17sp/600 icon 22 gap 8 (disabled alpha .4). Placeholder, MediaImage + LocalMediaPainter (Coil default).
- PaperCliffRoot: loads settings (loading screen shows app name), Welcome/Home start by onboardingDone, theme from themeMode, BackHandler -> finish at Home. Explore/Schedule final texts.
- Task 2 items: PcIcon decorative by default (clearAndSetSemantics), optional contentDescription; MonoLabel modifier + Locale.ROOT; MainActivity uses PaperCliffRoot. PcIcon.kt was ISO-8859-1: converted to UTF-8.

## TDD
RED step not run: implementation was written before the first test run (deviation). GREEN: command above, all pass.

## Interpretations / concerns
- PcChip height 36 (prototype uses 36 and 38); Accent style has no prototype counterpart (acc/onAcc invented).
- BottomBar has no real blur (Compose has none); bg .94 only.
- No `demo:<id>` test painter: no demo resources exist; LocalMediaPainter can be overridden in tests.
- ToastState is not instantiated in PaperCliffRoot (no screen uses it yet); later tasks must create/provide it.
- Temporary placeholders: Welcome reads "Paper Cliff"; other routes "Pantalla en construcción".
- Co-Authored-By uses "Claude Sonnet 5.5" per the task attribution reminder (entorno.md says Opus 5.5).
- Not visually checked (JVM only).

## Fix round 1
- I1: `TabRoutes` moved to Route.kt (public); `AppNavigator.back()` goes Home only from a tab other than Home, otherwise false. New test back_fromWelcome_returnsFalse_soOnboardingIsNotSkipped.
- I2: private `NavViewModel(start)` holds the AppNavigator in PaperCliffRoot.kt (viewModel + viewModelFactory initializer); survives configuration changes, restarts from start route after process death.
- Command: ./gradlew :app:testDebugUnitTest -> BUILD SUCCESSFUL; 125 tests, 0 failures (AppNavigatorTest 4, PcSwitchTest 1, SmokeTest 1).
