package repro.lineheight

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The placeholder is 2 × lineHeight tall. It must not change the height of the other lines. */
class LineHeightTest {
    @get:Rule
    val rule = createComposeRule()

    // 1. PerLine: in a soft-wrapped paragraph every line from the placeholder line on is 2 × lineHeight.

    /** Control: passes. */
    @Test
    fun perLine_newlines() {
        assertLineHeights(perLine, newlinesLine2) { line ->
            if (line == 1) 2 else 1
        }
    }

    /** BUG */
    @Test
    fun perLine_softWrap_placeholderOnLine1() {
        assertLineHeights(perLine, softWrapLine1) { line ->
            if (line == 0) 2 else 1
        }
    }

    /** BUG */
    @Test
    fun perLine_softWrap_placeholderOnLine2() {
        assertLineHeights(perLine, softWrapLine2) { line ->
            if (line == 1) 2 else 1
        }
    }

    // 2. Minimum: a placeholder on line 1 makes every line 2 × lineHeight. The placeholder line itself is not checked.

    /** Control: passes. */
    @Test
    fun minimum_softWrap_placeholderOnLine2() {
        assertLineHeights(minimum, softWrapLine2) { line ->
            if (line == 1) null else 1
        }
    }

    /** BUG */
    @Test
    fun minimum_newlines_placeholderOnLine1() {
        assertLineHeights(minimum, newlinesLine1) { line ->
            if (line == 0) null else 1
        }
    }

    /** BUG */
    @Test
    fun minimum_softWrap_placeholderOnLine1() {
        assertLineHeights(minimum, softWrapLine1) { line ->
            if (line == 0) null else 1
        }
    }

    // 3. Fixed: a placeholder on line 1 makes the first and the last line 1.5 × lineHeight.

    /** Control: passes. */
    @Test
    fun fixed_softWrap_placeholderOnLine2() {
        assertLineHeights(fixed, softWrapLine2) {
            1
        }
    }

    /** BUG */
    @Test
    fun fixed_newlines_placeholderOnLine1() {
        assertLineHeights(fixed, newlinesLine1) {
            1
        }
    }

    /** BUG */
    @Test
    fun fixed_softWrap_placeholderOnLine1() {
        assertLineHeights(fixed, softWrapLine1) {
            1
        }
    }

    /** Asserts that each line is `multiple(line)` × lineHeight (24.sp) tall; `null` skips the line. */
    private fun assertLineHeights(
        variant: Variant,
        text: AnnotatedString,
        multiple: (line: Int) -> Int?,
    ) {
        var layout: TextLayoutResult? = null
        rule.setContent {
            LineBandsText(variant, text, Modifier.width(TEXT_WIDTH)) { layout = it }
        }
        rule.waitForIdle()

        val actual = layout!!.lineHeightsPx()
        val lineHeight = with(rule.density) { 24.sp.toPx() }
        val expected = actual.indices.map { multiple(it)?.let { m -> m * lineHeight } }
        actual.zip(expected).forEach { (a, e) ->
            if (e != null) {
                assertEquals("${variant.name}: expected $expected, actual $actual", e, a, 1f)
            }
        }
    }
}
