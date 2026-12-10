package repro.lineheight

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test

/**
 * Draws the README images. The PNGs are written to the app's `files/readme` dir; see README.
 *
 * - PerLine: `perline-line<n>-actual.png` is the soft-wrapped paragraph with the placeholder on line n,
 *   `perline-line<n>-expected.png` the same lines split with '\n', which is laid out correctly.
 * - Minimum / Fixed: `<mode>-<newlines|softwrap>-line<n>.png`.
 */
class ReadmeImages {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun perLineLine1() {
        drawPerLine(softWrapLine1, "perline-line1")
    }

    @Test
    fun perLineLine2() {
        drawPerLine(softWrapLine2, "perline-line2")
    }

    private fun drawPerLine(text: AnnotatedString, name: String) {
        var lines by mutableStateOf<AnnotatedString?>(null)
        rule.setContent {
            Column {
                Image("actual", perLine, text) { layout ->
                    lines = layout.splitIntoLines(text)
                }
                lines?.let {
                    Image("expected", perLine, it)
                }
            }
        }
        rule.waitForIdle()

        save("actual", "$name-actual.png")
        save("expected", "$name-expected.png")
    }

    @Test
    fun minimum() {
        drawAllTexts(minimum, "minimum")
    }

    @Test
    fun fixed() {
        drawAllTexts(fixed, "fixed")
    }

    private fun drawAllTexts(variant: Variant, name: String) {
        val images = listOf(
            "newlines-line1" to newlinesLine1,
            "newlines-line2" to newlinesLine2,
            "softwrap-line1" to softWrapLine1,
            "softwrap-line2" to softWrapLine2,
        )
        rule.setContent {
            Column {
                images.forEach { (tag, text) ->
                    Image(tag, variant, text)
                }
            }
        }
        rule.waitForIdle()

        images.forEach { (tag, _) ->
            save(tag, "$name-$tag.png")
        }
    }

    private fun save(tag: String, file: String) {
        val bitmap = rule.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.filesDir.resolve("readme")
        dir.mkdirs()
        dir.resolve(file).outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}

/** [text] with a '\n' at each line break of this layout. */
private fun TextLayoutResult.splitIntoLines(text: AnnotatedString) = buildAnnotatedString {
    for (i in 0 until lineCount) {
        if (i > 0) append("\n")
        append(text.subSequence(getLineStart(i), getLineEnd(i, visibleEnd = true)))
    }
}

/** [LineBandsText] with the height of each line next to it. */
@Composable
private fun Image(
    tag: String,
    variant: Variant,
    text: AnnotatedString,
    onLayout: (TextLayoutResult) -> Unit = {},
) {
    val density = LocalDensity.current
    var heights by remember { mutableStateOf(emptyList<Dp>()) }
    Row(
        Modifier
            .testTag(tag)
            .background(Color.White)
            // Room for a placeholder that overflows line 1, as it does with Mode.Fixed.
            .padding(vertical = 12.dp)
    ) {
        LineBandsText(
            variant = variant,
            text = text,
            modifier = Modifier.width(TEXT_WIDTH),
            onLayout = { layout ->
                heights = layout.lineHeightsPx().map { with(density) { it.toDp() } }
                onLayout(layout)
            },
        )
        Column(Modifier.width(48.dp)) {
            heights.forEach { h ->
                Box(
                    modifier = Modifier
                        .height(h)
                        .padding(start = 6.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicText(
                        text = "%.0fdp".format(h.value),
                        style = TextStyle(fontSize = 12.sp, color = Color.DarkGray),
                    )
                }
            }
        }
    }
}
