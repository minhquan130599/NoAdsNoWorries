package vn.noads.player

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import kotlin.math.*
import kotlin.random.Random

private fun DrawScope.stars(seed: Int, count: Int) {
    val random = Random(seed)
    repeat(count) {
        val o = Offset(random.nextFloat() * size.width, random.nextFloat() * size.height)
        val r = (.35f + random.nextFloat() * .65f).times(density)
        drawCircle(Color.White.copy(alpha = random.nextFloat() * .63f + .14f), r, o)
        if (it % 19 == 0) {
            drawLine(
                Color.White.copy(alpha = .7f),
                o - Offset(r * 3, 0f),
                o + Offset(r * 3, 0f),
                r * .6f,
            )
            drawLine(
                Color.White.copy(alpha = .7f),
                o - Offset(0f, r * 4),
                o + Offset(0f, r * 4),
                r * .55f,
            )
        }
    }
}

private fun DrawScope.hills(color: Color, base: Float, phase: Float, rough: Float) {
    val w = size.width
    val h = size.height
    val path =
        Path().apply {
            moveTo(0f, h)
            for (i in 0..110) {
                val t = i / 110f
                val y =
                    base +
                        .09f * sin(7 * t + phase) +
                        .035f * sin(t * 16 + phase) +
                        rough * (.02f * sin(t * 61) + .01f * sin(t * 240))
                lineTo(t * w, h * y)
            }
            lineTo(w, h)
            close()
        }
    drawPath(path, color)
}

@Composable
fun RecordCover(modifier: Modifier) {
    val theme = LocalGlassTheme.current
    val original = theme == GlassTheme.Aurora
    val low = theme.background
    val high = Color(theme.second)
    val mid = Color(theme.first)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w * .805f, h * .47f)
        val r = min(h * .60f, w * .335f)
        drawRect(
            Brush.linearGradient(
                if (original) listOf(Color(0xFF312760), Color(0xFF624DAB), Color(0xFFFFA4C2))
                else listOf(low, lerp(low, mid, .58f), high)
            )
        )
        drawRect(
            Brush.radialGradient(
                if (original) listOf(Color(0xFFFFBEAC), Color(0xFFBD7DC3), Color.Transparent)
                else listOf(theme.accent, lerp(mid, high, .54f), Color.Transparent),
                Offset(.55f * w, h * .75f),
                .95f * h,
            )
        )
        stars(11, 70)
        hills(if (original) Color(0x8F834798) else mid.copy(.6f), .65f, 3.2f, .55f)
        hills(if (original) Color(0xFF483784) else lerp(low, mid, .45f), .79f, 1.5f, .35f)
        hills(if (original) Color(0xFF231D54) else low, .92f, 2.8f, .1f)
        drawRect(
            Brush.horizontalGradient(
                listOf(if (original) Color(0x9E100C38) else low.copy(.83f), Color.Transparent),
                endX = w * .68f,
            )
        )
        drawCircle(Color(0x54290E58), r * 1.015f, center + Offset(-.035f * r, .062f * r))
        val iris =
            listOf(
                    0xFF10142D,
                    0xFF424472,
                    0xFFA6BBF8,
                    0xFF544B96,
                    0xFF171735,
                    0xFF060919,
                    0xFF282341,
                    0xFF7974A7,
                    0xFFECB5D0,
                    0xFF493E7B,
                    0xFF10152C,
                    0xFF080A1B,
                    0xFF10142D,
                )
                .map { Color(it) }
        drawCircle(Brush.sweepGradient(iris, center), r, center)
        for (i in 0..60) drawCircle(
            if (i % 8 == 0) Color(0x88101528) else Color(0x50080920),
            r * (.36f + i * .01055f),
            center,
            style = Stroke(r * .0048f),
        )
        drawCircle(Color(0xC9D2E0FF), r, center, style = Stroke(1.dp.toPx()))
        drawCircle(Color(0xFF101331), r * .36f, center)
        drawCircle(
            Brush.linearGradient(
                if (original) listOf(Color(0xFFFAECCF), Color(0xFFFFA1B7), Color(0xFF9C66F5))
                else listOf(theme.accent, high, mid),
                center - Offset(.3f * r, .3f * r),
                center + Offset(.3f * r, .3f * r),
            ),
            r * .34f,
            center,
        )
        drawCircle(Color(0x77FFFFFF), r * .285f, center, style = Stroke(.7.dp.toPx()))
        drawCircle(Color(0xFF191531), r * .058f, center)
        drawCircle(Color.White, r * .058f, center, style = Stroke(.7.dp.toPx()))
    }
}

@Composable
fun GenreCover(index: Int, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        when (index) {
            0 -> {
                drawRect(
                    Brush.linearGradient(
                        listOf(Color(0xFF722D65), Color(0xFFDD5781), Color(0xFFFFBA80))
                    )
                )
                for (i in 0..20) {
                    val n = i / 20f
                    val len =
                        h *
                            (.04f +
                                .52f * abs(sin(8 * n + .1f)) * (.23f + .77f * n) +
                                .06f * cos(33 * n))
                    val x = w * (.02f + .049f * i)
                    drawLine(
                        Color(0xFFFECEB5).copy(alpha = .2f + n * .75f),
                        Offset(x, h * .38f - len * .5f),
                        Offset(x, h * .38f + len * .5f),
                        w * .025f,
                        StrokeCap.Round,
                    )
                }
            }
            1 -> {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF60568C), Color(0xFFFFB07D), Color(0xFFCF746E))
                    )
                )
                drawCircle(Color(0xFFFFE9BE), h * .19f, Offset(w * .7f, h * .35f))
                hills(Color(0xFFD57576), .48f, 3.6f, 1f)
                hills(Color(0xFF834771), .6f, 1.4f, 1f)
                hills(Color(0xFF462A59), .74f, 4f, .9f)
                hills(Color(0xFF241D47), .88f, 1f, .7f)
            }
            2 -> {
                drawRect(
                    Brush.linearGradient(
                        listOf(Color(0xFF141B55), Color(0xFF635BC2), Color(0xFFA36ED1))
                    )
                )
                stars(89, 50)
                val c = Offset(w * .65f, h * .41f)
                val r = .32f * h
                rotate(-20f, c) {
                    val origin = c - Offset(1.78f * r, .36f * r)
                    val diam = Size(3.56f * r, .72f * r)
                    drawOval(Color(0xB8A6EAFF), origin, diam, style = Stroke(.085f * r))
                    drawCircle(
                        Brush.radialGradient(
                            listOf(
                                Color(0xFFE9F4FF),
                                Color(0xFFA7ACEF),
                                Color(0xFF634DB8),
                                Color(0xFF252057),
                            ),
                            c - Offset(.67f * r, .78f * r),
                            2 * r,
                        ),
                        r,
                        c,
                    )
                    drawArc(
                        Color(0xFFE8DEFF),
                        0f,
                        180f,
                        false,
                        origin,
                        diam,
                        style = Stroke(.095f * r),
                    )
                    drawArc(
                        Color(0xFFB8B5F3),
                        0f,
                        180f,
                        false,
                        origin - Offset(.08f * r, .07f * r),
                        Size(diam.width + .16f * r, diam.height + .14f * r),
                        style = Stroke(.02f * r),
                    )
                }
            }
            else -> {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF14768A), Color(0xFFA5EFDF), Color(0xFF17454D))
                    )
                )
                hills(Color(0xFF3E9B9B), .39f, 2.8f, .9f)
                hills(Color(0xFF26677B), .56f, 3f, .9f)
                val rand = Random(55)
                repeat(50) {
                    val x = w * rand.nextFloat()
                    val base = h * (.85f + rand.nextFloat() * .23f)
                    val len = h * (.3f + rand.nextFloat() * .54f)
                    repeat(4) { j ->
                        val y = base - len + j * len * .14f
                        val half = (.075f + j * .033f) * len
                        drawPath(
                            Path().apply {
                                moveTo(x, y)
                                lineTo(x - half, y + .35f * len)
                                lineTo(x + half, y + .35f * len)
                                close()
                            },
                            if (it < 20) Color(0xFF185569) else Color(0xFF0A3743),
                        )
                    }
                }
            }
        }
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color(0xBC090B24)), startY = h * .30f)
        )
    }
}
