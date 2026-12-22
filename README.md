# Report chip · Today header (Android, Jetpack Compose)

The report icon in the Today header opens into a cream pill that says **Report Ready**, then closes back to the icon. It plays once per app visit while the user has a ready report. Tapping the chip (open or closed) opens My Reports.

- **Figma spec:** Hackfest 2026 › page "🔖 Report chip · dev handover (22 Dec)". Read the *Dev spec* section first.
- **Motion reference:** the web prototype "Report chip animation" (play, slow-mo, spec). It uses the same values as this code.

## Run the demo

This repo is a standalone Gradle project, so you can watch the animation before integrating anything:

```
./gradlew installDebug
```

One screen with the Today header and four controls: **Replay**, **Loop on** (replays every 6.5 s), **Long name (RC.2b)** and **Big balance**. Built and checked on an emulator with AGP 8.7.2, Kotlin 2.0.21, compileSdk 35, minSdk 24.

## Files

**The handover** — the only files to copy into AstroChat:

```
app/src/main/java/com/astrochat/ui/reportchip/
  ReportChip.kt          ← the component + state + timeline (drop in as is)
  TodayHeaderSample.kt   ← example header: visit trigger, no-room fallback, greeting fade
app/src/main/res/drawable/
  ic_report_book.xml     ← Figma book icon (22 dp, outline)
  ic_chat.xml            ← Figma chat icon
  ic_wallet.xml          ← Figma wallet icon, cropped to the drawing (19 × 16 dp)
  ic_wallet_plus.xml     ← Figma "+" (26 dp)
  ic_hamburger.xml       ← Figma hamburger
app/src/main/res/values/strings_report_chip.xml
```

**The demo harness** — not part of the handover, ignore it when integrating:

```
app/src/main/java/com/astrochat/MainActivity.kt
settings.gradle.kts · build.gradle.kts · app/build.gradle.kts · gradle/
```

**Dependencies:** Compose UI, Foundation, and Animation (no Material). The `@Preview` in the sample needs `ui-tooling-preview`. Change the package and `import com.astrochat.R` to match your app.

## Use

```kotlin
val chip = rememberReportChipState()

LaunchedEffect(visitId, hasReadyReport) {
    if (hasReadyReport) {
        delay(ReportChipTiming.DELAY_AFTER_TODAY_LOADS)   // 2 s after Today loads
        chip.play(showLabel = fitsInHeader)               // false → RC.2b
    }
}

ReportChip(
    state = chip,
    bookIcon = painterResource(R.drawable.ic_report_book),
    label = stringResource(R.string.report_chip_ready),
    onClick = { openMyReports() },
)

// Greeting: fade it with the chip
Modifier.graphicsLayer {
    alpha = chip.greetingAlpha.value
    translationX = -8.dp.toPx() * chip.greetingShift.value
}
```

**`visitId` means "once per app visit."** Increase it each time the app comes to the foreground, for example from `ProcessLifecycleOwner` `ON_START` in your Today ViewModel. If there is no ready report, nothing plays and the icon stays as it is.

## Rules (same as the Figma spec)

| Rule | In code |
|---|---|
| Plays on every app visit while a report is ready, 2 s after Today loads | `LaunchedEffect(visitId, hasReadyReport)` + `DELAY_AFTER_TODAY_LOADS` |
| Icon, red dot, Chat and Wallet never move; the chip grows to the left | The right group is anchored to the end. The label is revealed next to the icon. |
| Tap the chip (open or closed) → My Reports | `onClick` |
| **No room (RC.2b):** if opening would leave less than 16 dp next to the hamburger, don't open. Play the hop and sparkles on the icon only; the greeting stays. | `play(showLabel = false)`. The sample works out the space from the label width, the hamburger's end and where the right group starts. |
| The label width comes from the text, never a fixed number (languages, font size) | The label is measured at layout time |
| Reduced motion (animator duration scale 0): no hop, burst or shine; cross-fade open and close | `rememberReportChipState()` reads `ANIMATOR_DURATION_SCALE` |

## Timeline

t = 0 is when the chip starts to open, 2 s after Today loads.

| t | Step | Values |
|---|---|---|
| 0 | Chip opens · 700 ms | Label width 0 → full, cubic-bezier(.22,1,.36,1), no overshoot. Text slides 10 dp → 0. Fill and bevel fade in over 500 ms. Greeting fades out over 450 ms and slides 8 dp left. |
| +60 ms | Book hop · 820 ms | Lifts 3 dp, tilts −10°, scales 1.1, then settles with a 2° counter-tilt. Pivot at 50% / 60%. |
| +120 ms | Ring · 700 ms | 30 dp ring, #C9A86A, scale 0.6 → 2.3, fades out |
| +140 ms | Sparkles · 760 ms each | 6 pieces, 50 ms apart, cubic-bezier(.16,1,.3,1), scale 0.2 → 1 |
| +720 ms | Shine · 760 ms | 48 dp gold/white band, then a 12 dp white band 110 ms later. Skew −22°, cubic-bezier(.45,.05,.25,1). Gold glow fades in and out over 900 ms. |
| +1.1 s | Twinkle | 2 larger stars only, 600 ms apart: scale 1 ↔ 0.78, opacity 1 ↔ 0.55, 1.2 s each way |
| +2.9 s | Sparkles out · 380 ms | All fade and shrink to 85% together |
| +3.2 s | Chip closes · 600 ms | cubic-bezier(.65,0,.35,1). Fill fades over 500 ms. Greeting comes back 150 ms later. |

Every number is a constant in `ReportChipTiming` / `ReportChipTokens` at the top of `ReportChip.kt`.

## Tokens

- **Closed:** white, 1 dp #D0D5DD (Gray/300), 34 dp round.
- **Open:**
  - Fill: gradient #FFFCF5 → #F3ECE1. Border: 1 dp #EAE1D4.
  - Bevel: white highlight on top, #8C7354 at 14% on the bottom, drop shadow #8C7354 at 18%.
  - Padding: 12 dp left, 5 dp right, 7 dp between the label and the icon.
- **Label:** Inter Semi Bold 12, #BC3606. Pass your Inter `FontFamily` in `labelStyle`.
- **Sparkles:**
  - Colours: stars #C9A86A, dots #E3C98F.
  - Offsets from the icon centre, in dp (x, y, size):
    - star −15, −15, 9
    - star 3, −21, 6
    - dot −26, −3, 3
    - dot −5, −25, 2.5
    - star 19, 3, 6
    - dot 22, −16, 2.5

## Notes

- Everything animates in the layout or draw phase, so there is no recomposition per frame.
- Sparkles draw outside the chip. Don't put `clip` on the header row or the chip's parent.
- Compiled and run on an emulator from this repo. Still check it against the web prototype on a real device before shipping.
