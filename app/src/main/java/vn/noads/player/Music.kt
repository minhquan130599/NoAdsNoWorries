package vn.noads.player

import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest

@Composable
fun artworkColor(clip: Clip?): Color {
    val ctx = LocalContext.current
    val default = LocalGlassTheme.current.accent
    var shade by remember(clip?.image) { mutableStateOf<Color?>(null) }
    LaunchedEffect(clip?.image) {
        val url = clip?.image?.takeIf { it.startsWith("https://") } ?: return@LaunchedEffect
        val request = ImageRequest.Builder(ctx).data(url).size(32).allowHardware(false).build()
        val bitmap =
            (ctx.imageLoader.execute(request).drawable as? BitmapDrawable)?.bitmap
                ?: return@LaunchedEffect
        var total = 0f
        var red = 0f
        var green = 0f
        var blue = 0f
        for (y in 0 until bitmap.height step 2) for (x in 0 until bitmap.width step 2) {
            val c = Color(bitmap.getPixel(x, y))
            val weight = .02f + maxOf(c.red, c.green, c.blue) - minOf(c.red, c.green, c.blue)
            total += weight
            red += c.red * weight
            green += c.green * weight
            blue += c.blue * weight
        }
        if (total > 0)
            shade =
                Color(
                    (red / total).coerceIn(0f, 1f),
                    (green / total).coerceIn(0f, 1f),
                    (blue / total).coerceIn(0f, 1f),
                )
    }
    return shade?.let { lerp(it, default, .18f) } ?: default
}

@Composable
fun Album(clip: Clip?, playing: Boolean) {
    val shade = artworkColor(clip)
    val base = ink
    var angle by remember(clip?.id) { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        if (playing) {
            var last = withFrameMillis { it }
            while (true) withFrameMillis { now ->
                angle = (angle + (now - last).coerceAtMost(100) * .024f) % 360
                last = now
            }
        }
    }
    Box(
        Modifier.fillMaxSize().background(Brush.linearGradient(listOf(base, shade, base))),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxHeight(.84f)
                .aspectRatio(1f)
                .graphicsLayer { rotationZ = angle }
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        listOf(Color.Black, Color.DarkGray, base, Color.Black, shade, Color.Black)
                    )
                )
                .border(1.dp, Color.White.copy(.4f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                repeat(14) {
                    drawCircle(
                        Color.White.copy(.13f),
                        size.minDimension * (.31f + it * .013f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(1f),
                    )
                }
            }
            AsyncImage(
                clip?.image,
                null,
                Modifier.fillMaxSize(.58f).clip(CircleShape).background(shade),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier.size(12.dp)
                    .background(base, CircleShape)
                    .border(1.dp, Color.White, CircleShape)
            )
        }
    }
}
