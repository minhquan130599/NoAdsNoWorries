package vn.noads.player

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

enum class GlassTheme(
    val key: String,
    val title: String,
    val dark: Long,
    val first: Long,
    val second: Long,
    val light: Long,
    val curve: Float,
) {
    Aurora("aurora", "Cực quang", 0xff090c20, 0xff8946e9, 0xff238eff, 0xffacf3ff, 1f),
    Ocean("ocean", "Đại dương", 0xff03152a, 0xff1263ea, 0xff08bfcd, 0xff91fff4, -.64f),
    Rose("rose", "Anh đào", 0xff230e20, 0xffa94094, 0xffff7689, 0xffffc5d9, .52f),
    Sunset("sunset", "Hoàng hôn", 0xff241118, 0xffe2503b, 0xffffab32, 0xffffdf99, -.96f),
    Jade("jade", "Ngọc bích", 0xff051e20, 0xff009b87, 0xff88cf59, 0xffbaffca, .83f),
    Carbon("carbon", "Than chì", 0xff090a0d, 0xff565e70, 0xff939daa, 0xffedf3ff, -.45f);

    val accent
        get() = Color(light)

    val background
        get() = Color(dark)

    companion object {
        fun resolve(key: String?) = entries.firstOrNull { it.key == key } ?: Aurora
    }
}

val LocalGlassTheme = staticCompositionLocalOf { GlassTheme.Aurora }

@Composable
fun ThemePicker(onSelect: (GlassTheme) -> Unit) {
    val current = LocalGlassTheme.current
    Column(
        Modifier.fillMaxWidth().glass(tint = Color(0xA8121939)).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Mark(Glyph.Spark, 20, current.accent)
            Spacer(Modifier.width(8.dp))
            Text(
                "Liquid Glass",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text(
                current.title,
                fontSize = 13.sp,
                color = current.accent,
                fontWeight = FontWeight.SemiBold,
            )
        }
        BoxWithConstraints(Modifier.fillMaxWidth().selectableGroup()) {
            val n =
                if (
                    maxWidth < 286.dp ||
                        androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.18f
                )
                    2
                else 3
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTheme.entries.chunked(n).forEach { group ->
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        group.forEach { theme ->
                            val selected = theme == current
                            val shape = RoundedCornerShape(17.dp)
                            val texture =
                                remember(theme) { Field(IntSize(220, 160), theme).texture }
                            Column(
                                Modifier.weight(1f)
                                    .clip(shape)
                                    .background(theme.background)
                                    .border(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) theme.accent else Color.White.copy(.25f),
                                        shape,
                                    )
                                    .selectable(selected, role = Role.RadioButton) {
                                        onSelect(theme)
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(Modifier.fillMaxWidth().height(65.dp)) {
                                    Image(
                                        texture,
                                        null,
                                        Modifier.matchParentSize(),
                                        contentScale = ContentScale.FillBounds,
                                    )
                                    if (selected)
                                        Box(
                                            Modifier.align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(22.dp)
                                                .background(theme.accent, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Mark(Glyph.Check, 16, theme.background)
                                        }
                                }
                                Text(
                                    theme.title,
                                    Modifier.padding(vertical = 6.dp),
                                    color = if (selected) theme.accent else Color.White,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
