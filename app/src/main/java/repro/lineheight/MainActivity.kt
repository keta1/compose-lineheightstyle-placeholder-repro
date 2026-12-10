package repro.lineheight

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

const val TAG = "LineHeightRepro"

data class Variant(val name: String, val style: TextStyle)

private val base = TextStyle(fontSize = 16.sp, color = Color.Black)

private fun lineHeight24(mode: LineHeightStyle.Mode) = base.copy(
    lineHeight = 24.sp,
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
        mode = mode,
    ),
)

val perLine = Variant("Mode.PerLine", lineHeight24(LineHeightStyle.Mode.PerLine))
val minimum = Variant("Mode.Minimum", lineHeight24(LineHeightStyle.Mode.Minimum))
val fixed = Variant("Mode.Fixed", lineHeight24(LineHeightStyle.Mode.Fixed))

val variants = listOf(
    perLine,
    minimum,
    fixed,
    Variant("no lineHeight", base),
)

private const val BOX = "box"

/** Width of every repro text, so that the soft-wrapped texts break at the same place on every device. */
val TEXT_WIDTH = 300.dp

/** 5 lines split with '\n'; line 1 has a 48.sp (= 2 × lineHeight) placeholder. */
val newlinesLine1 = buildAnnotatedString {
    append("Line 1: tall placeholder ")
    appendInlineContent(BOX)
    append(" here\n")
    append("Line 2: plain text\n")
    append("Line 3: plain text\n")
    append("Line 4: plain text\n")
    append("Line 5: plain text")
}

/** Like [newlinesLine1], but the placeholder is on line 2. */
val newlinesLine2 = buildAnnotatedString {
    append("Line 1: plain text\n")
    append("Line 2: tall placeholder ")
    appendInlineContent(BOX)
    append(" here\n")
    append("Line 3: plain text\n")
    append("Line 4: plain text\n")
    append("Line 5: plain text")
}

/** One paragraph that soft-wraps at [TEXT_WIDTH]; the placeholder is on line 1. */
val softWrapLine1 = buildAnnotatedString {
    append("Alpha beta gamma ")
    appendInlineContent(BOX)
    append(" delta epsilon zeta eta theta iota kappa lambda mu nu xi omicron pi rho sigma tau upsilon phi chi psi omega alpha beta gamma delta epsilon zeta eta theta")
}

/** Like [softWrapLine1], but the placeholder is on line 2. */
val softWrapLine2 = buildAnnotatedString {
    append("Alpha beta gamma delta epsilon zeta eta ")
    appendInlineContent(BOX)
    append(" theta iota kappa lambda mu nu xi omicron pi rho sigma tau upsilon phi chi psi omega alpha beta gamma delta epsilon zeta eta theta")
}

/** Every repro text, by name. */
val texts = listOf(
    "\\n lines, placeholder on line 1" to newlinesLine1,
    "\\n lines, placeholder on line 2" to newlinesLine2,
    "soft wrap, placeholder on line 1" to softWrapLine1,
    "soft wrap, placeholder on line 2" to softWrapLine2,
)

private val placeholderColor = Color(0xFFE91E63)

private val inlineContent = mapOf(
    BOX to InlineTextContent(
        placeholder = Placeholder(
            width = 48.sp,
            height = 48.sp,
            placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
        ),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(placeholderColor)
        )
    }
)

fun TextLayoutResult.lineHeightsPx(): List<Float> =
    (0 until lineCount).map { getLineBottom(it) - getLineTop(it) }

private val bands = listOf(Color(0x3342A5F5), Color(0x3366BB6A))

/** [text] rendered with [variant], each line shaded in alternating colours. */
@Composable
fun LineBandsText(
    variant: Variant,
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    onLayout: (TextLayoutResult) -> Unit = {},
) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    BasicText(
        text = text,
        style = variant.style,
        inlineContent = inlineContent,
        modifier = modifier.drawBehind {
            val l = layout ?: return@drawBehind
            for (i in 0 until l.lineCount) {
                val top = l.getLineTop(i)
                drawRect(
                    color = bands[i % 2],
                    topLeft = Offset(0f, top),
                    size = Size(size.width, l.getLineBottom(i) - top),
                )
            }
        },
        onTextLayout = {
            layout = it
            onLayout(it)
        },
    )
}

/** [LineBandsText] with a header that shows the line heights, which are also logged. */
@Composable
fun ReproText(
    variant: Variant,
    textName: String,
    text: AnnotatedString,
    onLayout: (TextLayoutResult) -> Unit = {},
) {
    var heights by remember { mutableStateOf<List<Float>?>(null) }
    Column(Modifier.padding(vertical = 8.dp)) {
        val heightsText = heights?.joinToString { "%.0f".format(it) } ?: "…"
        BasicText(
            text = "${variant.name}  —  line heights px: [$heightsText]",
            style = TextStyle(fontSize = 12.sp, color = Color.DarkGray),
        )
        LineBandsText(variant, text, Modifier.width(TEXT_WIDTH)) {
            heights = it.lineHeightsPx()
            Log.i(TAG, "${variant.name}, $textName: line heights px = $heights")
            onLayout(it)
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.i(TAG, "density=${resources.displayMetrics.density}")
        setContent {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                texts.forEach { (name, text) ->
                    BasicText(
                        text = "— $name —",
                        style = TextStyle(fontSize = 14.sp),
                    )
                    variants.forEach { ReproText(it, name, text) }
                }
            }
        }
    }
}
