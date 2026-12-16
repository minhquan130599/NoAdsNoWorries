package vn.noads.player

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlin.math.*

val mint = Color(0xFFACF3FF)
val slate = Color(0xFF242744)
val muted = Color(0xFFCED3EC)
val ink = Color(0xFF090C20)
val lilac = Color(0xFFD0B8FF)
val ReduceGlass = compositionLocalOf { false }
private val pearl = Color.White
private val rim =
    Brush.linearGradient(
        listOf(
            Color(0xB4FFFFFF),
            Color(0x21FFFFFF),
            Color(0x55C8D4FF),
            Color(0x15FFFFFF),
            Color(0x95C6EEFF),
        )
    )
private val glaze =
    Brush.linearGradient(listOf(Color(0x27FFFFFF), Color(0x0CFFFFFF), Color(0x1DAFB9FF)))

@Composable
fun Modifier.glass(
    radius: Int = 26,
    tint: Color = Color(0x51232A54),
    action: (() -> Unit)? = null,
): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    val base = if (ReduceGlass.current && tint.alpha > 0f) tint.copy(alpha = .98f) else tint
    val layer = this.clip(shape).background(base).background(glaze).border(1.dp, rim, shape)
    return if (action == null) layer else layer.clickable(onClick = action)
}

// The wallpaper is drawn once behind all translucent surfaces. Only the glass changes on press.
@Composable
fun Aurora() {
    val quiet = ReduceGlass.current
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val w = size.width
            val h = size.height
            val sky =
                Brush.linearGradient(
                    listOf(
                        Color(0xFF1C2354),
                        Color(0xFF0B1027),
                        Color(0xFF131431),
                        Color(0xFF071223),
                    )
                )
            val light =
                Brush.radialGradient(
                    listOf(Color(0xB8773CBB), Color.Transparent),
                    Offset(w * .97f, h * .08f),
                    w * .92f,
                )
            val blue =
                Brush.radialGradient(
                    listOf(Color(0x92397FCF), Color.Transparent),
                    Offset(0f, h * .65f),
                    w * .8f,
                )
            val ribbon =
                Path().apply {
                    moveTo(-.1f * w, .55f * h)
                    cubicTo(w * .25f, h * .24f, w * .7f, h * .35f, 1.1f * w, -.09f * h)
                    lineTo(w * 1.1f, .02f * h)
                    cubicTo(.79f * w, h * .43f, .2f * w, h * .27f, -.1f * w, h * .71f)
                    close()
                }
            val silk =
                Brush.linearGradient(
                    listOf(
                        Color(0x2079CAFF),
                        Color(0xC784D6FF),
                        Color(0x72596ADD),
                        Color(0xA8F2A5FE),
                        Color(0x20430FA0),
                    ),
                    Offset(0f, 0f),
                    Offset(.64f * w, .43f * h),
                )
            val arc =
                Path().apply {
                    moveTo(-w * .2f, .55f * h)
                    cubicTo(.06f * w, h * 1.08f, .84f * w, h * .59f, 1.2f * w, h * .86f)
                    lineTo(w * 1.2f, .96f * h)
                    cubicTo(.7f * w, h * .63f, .23f * w, 1.19f * h, -.2f * w, h * .77f)
                    close()
                }
            val shine =
                Brush.linearGradient(
                    listOf(
                        Color(0x550851BD),
                        Color(0x8E836AF8),
                        Color(0x356B55D4),
                        Color(0xEE75EFFF),
                        Color(0x182F4477),
                    ),
                    Offset(.62f * w, .6f * h),
                    Offset(.8f * w, h),
                )
            onDrawBehind {
                drawRect(sky)
                if (!quiet) {
                    drawRect(light)
                    drawRect(blue)
                    drawPath(ribbon, silk, alpha = .68f)
                    drawPath(arc, shine, alpha = .72f)
                    drawPath(arc, Color.White.copy(alpha = .2f), style = Stroke(.7.dp.toPx()))
                }
            }
        }
    )
}

enum class Glyph(val data: String) {
    Search("M17 10.5a6.5 6.5 0 1 1 -13 0a6.5 6.5 0 1 1 13 0 M15.5 15.5 L21 21"),
    Save("M6 21V5Q6 3 8 3H16Q18 3 18 5V21L12 17Z"),
    Sliders(
        "M3 6H8 M14 6H21 M3 18H12 M18 18H21 M14 6a3 3 0 1 1 -6 0a3 3 0 1 1 6 0 M18 18a3 3 0 1 1 -6 0a3 3 0 1 1 6 0"
    ),
    Arrow("M5 12H19M13 6L19 12L13 18"),
    Open("M6 18L18 6M7 6H18V17"),
    Down("M5 9L12 16L19 9"),
    Full("M4 10V4H10M14 4H20V10M4 14V20H10M14 20H20V14"),
    Mini("M3 5H21V19H3ZM12 12H18V16H12Z"),
    Close("M6 6L18 18M18 6L6 18"),
    Check("M4 12L10 18L20 6"),
    Music("M9 17V6L20 3V15M9 17a3 3 0 1 1 -6 0a3 3 0 1 1 6 0 M20 15a3 3 0 1 1 -6 0a3 3 0 1 1 6 0"),
    List("M4 9V15M8 5V19M12 8V16M16 3V21M20 7V17"),
    Shield("M12 3L20 6V11Q20 18 12 22Q4 18 4 11V6ZM8 12L11 15L16 9"),
    Paste("M9 5H6Q4 5 4 7V19Q4 21 6 21H18Q20 21 20 19V7Q20 5 18 5H15M9 3H15V7H9ZM8 12H16M8 16H13"),
    Spark("M11 3Q12 11 20 12Q12 13 11 21Q10 13 2 12Q10 11 11 3ZM19 2V7M16.5 4.5H21.5"),
}

@Composable
fun Mark(g: Glyph, sizeDp: Int = 22, color: Color = Color.White) {
    val path = remember(g) { PathParser().parsePathString(g.data).toPath() }
    Canvas(Modifier.size(sizeDp.dp)) {
        scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) {
            drawPath(
                path,
                color,
                style = Stroke(1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
fun Orb(g: Glyph, label: String, click: () -> Unit, active: Boolean = false) {
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val zoom by animateFloatAsState(if (down) .91f else 1f, label = "press")
    Box(
        Modifier.size(48.dp)
            .scale(zoom)
            .glass(25, if (active) Color(0xFFAAF1FE) else Color(0x4621294B))
            .semantics { contentDescription = label }
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = click,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Mark(g, 21, if (active) ink else Color.White)
    }
}

@Composable
fun Dock(tab: Int, choose: (Int) -> Unit) {
    val labels = listOf("Khám phá", "Đã lưu", "Cài đặt")
    val symbols = listOf(Glyph.Search, Glyph.Save, Glyph.Sliders)
    val slide by
        animateFloatAsState(
            tab.toFloat(),
            spring(dampingRatio = .83f, stiffness = 420f),
            label = "navigation",
        )
    Box(
        Modifier.fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp)
            .glass(38, Color(0x92151B3B))
            .padding(5.dp)
    ) {
        Box(
            Modifier.matchParentSize().drawBehind {
                val wid = size.width / 3
                val origin = Offset(slide * wid, 0f)
                val r = CornerRadius(size.height / 2)
                val shine =
                    Brush.linearGradient(
                        listOf(Color(0x7AB5E7FF), Color(0x458F85EF), Color(0x47D7FEFF)),
                        origin,
                        origin + Offset(wid, size.height),
                    )
                drawRoundRect(shine, origin, Size(wid, size.height), r)
                drawRoundRect(
                    Color(0x72F5FFFF),
                    origin,
                    Size(wid, size.height),
                    r,
                    style = Stroke(.8.dp.toPx()),
                )
            }
        )
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            labels.forEachIndexed { i, label ->
                val active = tab == i
                val tone = if (active) Color.White else muted
                Column(
                    Modifier.weight(1f)
                        .clip(CircleShape)
                        .semantics { selected = active }
                        .clickable(role = Role.Tab) { choose(i) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Mark(symbols[i], 22, tone)
                    Text(
                        label,
                        color = tone,
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                        maxLines = 1,
                        fontWeight =
                            if (active) androidx.compose.ui.text.font.FontWeight.Bold
                            else androidx.compose.ui.text.font.FontWeight.Medium,
                    )
                }
            }
        }
    }
}
