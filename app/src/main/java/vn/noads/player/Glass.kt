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

val LocalArt = compositionLocalOf { Color.Transparent }

@Composable
private fun tintByArt(base: Color, amount: Float): Color {
    val art = LocalArt.current
    return if (art.alpha == 0f) base
    else lerp(base, art.copy(alpha = base.alpha), art.alpha * amount)
}

val mint: Color
    @Composable get() = tintByArt(LocalGlassTheme.current.accent, .35f)
val slate = Color(0xFF242744)
val muted = Color(0xFFCED3EC)
val ink: Color
    @Composable get() = tintByArt(LocalGlassTheme.current.background, .085f)
val lilac = Color(0xFFD0B8FF)
val ReduceGlass = compositionLocalOf { false }
private val rimForGlass =
    Brush.linearGradient(
        0f to Color.White,
        .16f to Color(0x99E6FFFF),
        .34f to Color(0x32EEFAFF),
        .66f to Color(0x40DDDFFF),
        .89f to Color(0xC4E8FFFF),
        1f to Color.White,
    )

@Composable
fun Modifier.glass(
    radius: Int = 26,
    tint: Color = Color(0x51232A54),
    refract: Boolean = false,
    action: (() -> Unit)? = null,
): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    val quiet = ReduceGlass.current
    val theme = LocalGlassTheme.current
    val original =
        if (theme == GlassTheme.Aurora || tint.alpha == 0f || tint.alpha == 1f) tint
        else lerp(theme.background, Color(theme.first), .16f).copy(alpha = tint.alpha)
    val toned = if (original.alpha == 1f || quiet) original else tintByArt(original, .27f)
    val base = if (quiet && toned.alpha > 0f) toned.copy(alpha = .99f) else toned
    val start =
        if (refract && !quiet) this.shadow(10.dp, shape, clip = false).clip(shape).lens(radius)
        else this.clip(shape)
    val layer =
        start
            .background(base)
            .drawWithCache {
                val h = size.height
                val w = size.width
                val polish =
                    Brush.verticalGradient(
                        0f to Color(0x74FFFFFF),
                        .055f to Color(0x36FFFFFF),
                        .22f to Color(0x12FFFFFF),
                        .56f to Color(0x07FFFFFF),
                        .8f to Color(0x16AADEFF),
                        .965f to Color(0x42DEF6FF),
                        1f to Color(0x16FFFFFF),
                    )
                val glint =
                    Brush.radialGradient(
                        listOf(Color(0x60FFFFFF), Color.Transparent),
                        Offset(w * .15f, -h * .12f),
                        min(h * .48f, w * .23f),
                    )
                val r = min(radius.dp.toPx(), min(w, h) / 2f)
                val edge = 1.35.dp.toPx()
                val bevel =
                    Brush.linearGradient(
                        listOf(
                            Color(0x46FFFFFF),
                            Color.Transparent,
                            Color(0x397DCBFF),
                            Color(0x55FFFFFF),
                        )
                    )
                onDrawWithContent {
                    if (!quiet) {
                        drawRect(polish, alpha = if (h > 100.dp.toPx()) .42f else .9f)
                        drawRect(glint, alpha = if (h > 100.dp.toPx()) .28f else .76f)
                    }
                    drawContent()
                    if (!quiet && w > 6 * edge && h > 6 * edge) {
                        val d = edge * 1.65f
                        drawRoundRect(
                            bevel,
                            Offset(d, d),
                            Size(w - 2 * d, h - 2 * d),
                            CornerRadius(max(0f, r - d)),
                            style = Stroke(edge * 1.7f),
                        )
                    }
                }
            }
            .border(if (quiet) .7.dp else 1.2.dp, rimForGlass, shape)
    return if (action == null) layer else layer.clickable(onClick = action)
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
            .glass(25, if (active) mint else Color(0x4621294B), refract = g == Glyph.Paste)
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
    val theme = LocalGlassTheme.current
    val labels = listOf("Khám phá", "Thư viện", "Cài đặt")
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
            .glass(38, Color(0x84151B3B), refract = true)
            .padding(5.dp)
    ) {
        Box(
            Modifier.matchParentSize().drawBehind {
                val extra = abs(slide - slide.roundToInt()) * size.height * .37f
                val wid = size.width / 3 + extra
                val origin = Offset(slide * size.width / 3 - extra / 2f, 0f)
                val r = CornerRadius(size.height / 2)
                val shine =
                    Brush.linearGradient(
                        if (theme == GlassTheme.Aurora)
                            listOf(Color(0x8089EBFF), Color(0x525FABF6), Color(0x70B4FAFF))
                        else
                            listOf(
                                theme.accent.copy(.52f),
                                Color(theme.first).copy(.4f),
                                theme.accent.copy(.44f),
                            ),
                        origin,
                        origin + Offset(wid, size.height),
                    )
                drawRoundRect(shine, origin, Size(wid, size.height), r)
                drawRoundRect(
                    Brush.verticalGradient(
                        0f to Color(0xAEFFFFFF),
                        .13f to Color(0x24FFFFFF),
                        .68f to Color(0x04012A64),
                        1f to Color(0x65D8FBFF),
                    ),
                    origin,
                    Size(wid, size.height),
                    r,
                )
                drawRoundRect(
                    rimForGlass,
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
