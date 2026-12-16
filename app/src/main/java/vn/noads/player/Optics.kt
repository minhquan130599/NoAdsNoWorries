package vn.noads.player

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.unit.*
import kotlin.math.*

val LocalScene = staticCompositionLocalOf { Scene() }

class Scene {
    var field by mutableStateOf<Field?>(null)
}

// Keep a small opaque texture of the wallpaper only. Video, text and icons stay sharp.
class Field(val bounds: IntSize) {
    val w = min(620, bounds.width)
    val h = (w.toFloat() * bounds.height / bounds.width).roundToInt().coerceIn(1, 1500)
    private val pixels = IntArray(w * h)
    val texture: ImageBitmap

    init {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        c.scale(w / 400f, h / 860f)
        c.drawColor(0xff09132e.toInt())
        fun glow(x: Float, y: Float, r: Float, color: Long) {
            paint.shader =
                RadialGradient(
                    x,
                    y,
                    r,
                    color.toInt(),
                    (color and 0xffffff).toInt(),
                    Shader.TileMode.CLAMP,
                )
            c.drawCircle(x, y, r, paint)
        }
        glow(337f, 65f, 341f, 0xff6140b5)
        glow(0f, 397f, 260f, 0xff2176aa)
        glow(383f, 604f, 335f, 0xff362378)
        glow(33f, 860f, 220f, 0xff225694)
        fun wave(y: Float, tilt: Float, bend: Float, thick: Float, colors: List<Long>) {
            c.save()
            c.translate(0f, y)
            c.skew(0f, tilt)
            // Nested contours keep highlights parallel to the flowing edge.
            for (i in 0..100) {
                val t = i / 100f
                val s = t * (colors.size - 1)
                val k = min(s.toInt(), colors.size - 2)
                val channels =
                    intArrayOf(16, 8, 0).map { shift ->
                        val a = (colors[k].toInt() shr shift) and 255
                        val b2 = (colors[k + 1].toInt() shr shift) and 255
                        (a + (b2 - a) * (s - k)).roundToInt()
                    }
                val shade = android.graphics.Color.rgb(channels[0], channels[1], channels[2])
                val p = Path()
                val dy = t * thick
                p.moveTo(-5f, dy)
                p.cubicTo(180f, bend + dy * 1.5f, 234f, -bend + dy * .5f, 405f, dy)
                val next = if (i == 100) dy + thick else dy + 4f
                p.lineTo(405f, next)
                p.cubicTo(234f, -bend + next * .5f, 180f, bend + next * 1.5f, -5f, next)
                p.close()
                paint.shader = null
                paint.color = shade
                c.drawPath(p, paint)
            }
            c.restore()
        }
        wave(
            231f,
            -.63f,
            60f,
            79f,
            listOf(0xfff7cdff, 0xffea82e7, 0xff9252de, 0xff4c32ae, 0xff221e65, 0xff111835),
        )
        wave(
            194f,
            -.27f,
            99f,
            86f,
            listOf(0xff92edff, 0xff429cfa, 0xff364abc, 0xff1e235b, 0xff101735),
        )
        wave(
            622f,
            .4f,
            208f,
            115f,
            listOf(0xffa088ff, 0xff764bee, 0xff4030ad, 0xff221f62, 0xff101436),
        )
        wave(
            711f,
            .32f,
            207f,
            82f,
            listOf(0xffb1ffff, 0xff29c4ef, 0xff126bd1, 0xff23389b, 0xff101633),
        )
        glow(378f, 775f, 193f, 0x998244ff)
        glow(56f, 154f, 225f, 0x77202361)
        b.getPixels(pixels, 0, w, 0, 0, w, h)
        texture = b.asImageBitmap()
    }

    // A rounded lens bends wallpaper samples along the surface normal near its rim.
    fun lens(pos: IntOffset, box: IntSize, radius: Float): ImageBitmap {
        val sx = w.toFloat() / bounds.width
        val sy = h.toFloat() / bounds.height
        val width = max(1, (box.width * sx).roundToInt())
        val height = max(1, (box.height * sy).roundToInt())
        val r = min(radius * sx, min(width, height) / 2f)
        val out = IntArray(width * height)
        val edge = max(1f, r * .56f)
        for (j in 0 until height) for (i in 0 until width) {
            val x = i + .5f - width * .5f
            val y = j + .5f - height * .5f
            val dx = max(0f, abs(x) - width * .5f + r)
            val dy = max(0f, abs(y) - height * .5f + r)
            val len = sqrt(dx * dx + dy * dy)
            val t = (1f - (r - len) / edge).coerceIn(0f, 1f)
            val shift = t * t * r * .82f / max(.01f, len)
            val u =
                (pos.x * sx + i - sign(x) * dx * shift - x * .045f).roundToInt().coerceIn(0, w - 1)
            val v =
                (pos.y * sy + j - sign(y) * dy * shift - y * .045f).roundToInt().coerceIn(0, h - 1)
            val blur = (r * .085f).roundToInt().coerceIn(1, 6)
            var red = 0
            var green = 0
            var blue = 0
            for (a in -1..1) for (b in -1..1) {
                val col =
                    pixels[
                        (v + a * blur).coerceIn(0, h - 1) * w + (u + b * blur).coerceIn(0, w - 1)]
                red += (col shr 16) and 255
                green += (col shr 8) and 255
                blue += col and 255
            }
            out[j * width + i] = android.graphics.Color.rgb(red / 9, green / 9, blue / 9)
        }
        return Bitmap.createBitmap(out, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
    }
}

@Composable
fun Aurora() {
    val scene = LocalScene.current
    val quiet = ReduceGlass.current
    Box(
        Modifier.fillMaxSize()
            .onSizeChanged {
                if (it.width > 0 && it.height > 0 && scene.field?.bounds != it)
                    scene.field = Field(it)
            }
            .drawBehind {
                if (!quiet)
                    scene.field?.let {
                        drawImage(
                            it.texture,
                            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                        )
                    }
            }
    )
}

@Composable
fun Modifier.lens(radius: Int): Modifier {
    val scene = LocalScene.current
    var origin by remember { mutableStateOf(IntOffset.Zero) }
    return this.then(
        remember(scene, radius) {
            Modifier.onGloballyPositioned { origin = it.positionInRoot().round() }
                .drawWithCache {
                    val box = IntSize(size.width.roundToInt(), size.height.roundToInt())
                    val img = scene.field?.lens(origin, box, radius.dp.toPx())
                    onDrawBehind { if (img != null) drawImage(img, dstSize = box) }
                }
        }
    )
}
