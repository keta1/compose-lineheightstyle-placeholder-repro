# Compose `LineHeightStyle` placeholder repro

**Component:** Jetpack Compose > Text

**LineHeightStyle: a tall InlineTextContent placeholder changes the height of other lines**

Three problems with the same setup:

1. `Mode.PerLine`, soft-wrapped paragraph: every line after the placeholder line is as tall as the placeholder line.
2. `Mode.Minimum`, placeholder on line 1: every line is as tall as the placeholder line.
3. `Mode.Fixed`, placeholder on line 1: the first and the last line get taller.

2 and 3 happen with `\n` lines and with soft wrap.

- **Version:** `androidx.compose.ui:ui-text` 1.14.0-alpha02 (AGP 9.5.3, Kotlin 2.5.0)
- **Devices:** API 37 emulator

## Steps

1. Use `BasicText` with `fontSize = 16.sp`, `lineHeight = 24.sp` and
   `lineHeightStyle = LineHeightStyle(Alignment.Center, Trim.None, mode)`.
2. The text is 300dp wide and has 5 lines, split with `\n` or soft-wrapped. Line 1 or line 2 has an
   `InlineTextContent` with `Placeholder(48.sp, 48.sp, TextCenter)`.
3. Read the height of each line from `TextLayoutResult` (`getLineBottom(i) - getLineTop(i)`).

```kotlin
BasicText(
    text = buildAnnotatedString {
        append("Alpha beta gamma ")
        appendInlineContent("box")
        append(" delta epsilon zeta eta theta iota kappa lambda mu nu xi omicron pi rho sigma tau …")
    },
    style = TextStyle(
        fontSize = 16.sp,
        lineHeight = 24.sp,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None,
            mode = LineHeightStyle.Mode.PerLine, // also Minimum, Fixed
        ),
    ),
    inlineContent = mapOf(
        "box" to InlineTextContent(
            Placeholder(
                width = 48.sp,
                height = 48.sp,
                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
            ),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Red)
            )
        },
    ),
    onTextLayout = { layout ->
        val lineHeights = (0 until layout.lineCount).map {
            layout.getLineBottom(it) - layout.getLineTop(it)
        }
    },
)
```

## Result

`lineHeight` 24dp, placeholder 48dp. All images are real Compose layouts, the line height is next to each line.

### 1. `PerLine`: soft wrap makes every line after the placeholder line tall

Expected is the same lines split with `\n`, which is laid out correctly.

| Placeholder | Expected | Actual |
|---|---|---|
| Line 1 | ![](images/perline-line1-expected.png) | ![](images/perline-line1-actual.png) ❌ |
| Line 2 | ![](images/perline-line2-expected.png) | ![](images/perline-line2-actual.png) ❌ |

Compose Multiplatform desktop (Skiko) handles the soft-wrapped `PerLine` case correctly.

**Possible cause:** the per-line path of `LineHeightStyleSpan.chooseHeight` reads `FontMetricsInt` values that
StaticLayout carries over from the previous line in the same paragraph. After the placeholder line has made those
metrics bigger, they stay big for the rest of the paragraph.

### 2. `Minimum`: a placeholder on line 1 makes every line tall

Expected: the lines without the placeholder are 24dp, as they are when the placeholder is on line 2. When it is on
line 1, every line is 48dp. Soft wrap does not matter here. (With the placeholder on line 2, the placeholder line
does not grow either.)

| Placeholder | `\n` lines | Soft wrap |
|---|---|---|
| Line 1 | ![](images/minimum-newlines-line1.png) ❌ | ![](images/minimum-softwrap-line1.png) ❌ |
| Line 2 | ![](images/minimum-newlines-line2.png) ✅ | ![](images/minimum-softwrap-line2.png) ✅ |

### 3. `Fixed`: a placeholder on line 1 makes the first and the last line taller

Expected: every line is 24dp and the placeholder overflows, as it does when it is on line 2. When it is on line 1,
the first and the last line each get 12dp more, half of the placeholder's extra height. The last line has nothing to
do with the placeholder. Soft wrap does not matter here.

| Placeholder | `\n` lines | Soft wrap |
|---|---|---|
| Line 1 | ![](images/fixed-newlines-line1.png) ❌ | ![](images/fixed-softwrap-line1.png) ❌ |
| Line 2 | ![](images/fixed-newlines-line2.png) ✅ | ![](images/fixed-softwrap-line2.png) ✅ |

## Run

```bash
./gradlew installDebug                # line heights are logged with tag LineHeightRepro
./gradlew connectedDebugAndroidTest   # LineHeightTest: the 6 tests marked BUG fail, the 3 controls pass
```

The images are drawn by `ReadmeImages`:

```bash
./gradlew installDebug installDebugAndroidTest
adb shell am instrument -w -e class repro.lineheight.ReadmeImages repro.lineheight.test/androidx.test.runner.AndroidJUnitRunner
adb exec-out run-as repro.lineheight tar -c -C files/readme . | tar -x -C images
```
