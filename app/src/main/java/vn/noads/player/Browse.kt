package vn.noads.player

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage

@Composable
fun Wordmark() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.noads), null, Modifier.size(40.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            "NoAdsNoWorries",
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-.65).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SearchField(value: String, edit: (String) -> Unit, submit: () -> Unit, clear: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .glass(32, refract = true)
            .padding(start = 18.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Mark(Glyph.Search, 22, mint)
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = value,
            onValueChange = edit,
            singleLine = true,
            modifier =
                Modifier.weight(1f).heightIn(min = 46.dp).semantics {
                    contentDescription = "Tìm kiếm video"
                },
            textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 15.sp),
            cursorBrush = SolidColor(mint),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submit() }),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty())
                        Text(
                            "Tìm video hoặc dán link",
                            color = muted,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    inner()
                }
            },
        )
        if (value.isNotEmpty())
            IconButton(
                onClick = clear,
                modifier = Modifier.semantics { contentDescription = "Xóa từ khóa" },
            ) {
                Mark(Glyph.Close, 18)
            }
        Orb(Glyph.Arrow, "Tìm kiếm", submit, true)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text,
        fontSize = 23.sp,
        lineHeight = 30.sp,
        letterSpacing = (-.55).sp,
        fontWeight = FontWeight.Bold,
    )
}

private val genreNames = listOf("Acoustic", "Du lịch", "Vũ trụ", "Thiên nhiên")
private val queries =
    listOf("Nhạc acoustic Việt", "Du lịch Việt Nam", "Khám phá vũ trụ", "Âm thanh thiên nhiên")

@Composable
fun Discovery(
    submit: (String) -> Unit,
    last: Clip?,
    open: (String) -> Unit,
    picks: List<Clip>,
    playPick: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).clickable(
                onClickLabel = "Tìm nhạc Lofi"
            ) {
                submit("Nhạc Lofi Việt thư giãn")
            }
        ) {
            RecordCover(Modifier.matchParentSize())
            Column(
                Modifier.fillMaxWidth()
                    .heightIn(min = 184.dp)
                    .glass(30, Color.Transparent)
                    .padding(21.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Mark(Glyph.List, 16, mint)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        "GỢI Ý HÔM NAY",
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.6.sp,
                    )
                }
                Text(
                    "Lofi thư giãn",
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-.8).sp,
                    modifier = Modifier.fillMaxWidth(.64f).padding(vertical = 10.dp),
                )
                Row(
                    Modifier.glass(26, Color(0x4208112D))
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Khám phá", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Spacer(Modifier.width(8.dp))
                    Mark(Glyph.Open, 15)
                }
            }
        }
        Spacer(Modifier.height(25.dp))
        if (last != null) {
            Row(
                Modifier.fillMaxWidth().glass(20, action = { open(last.id) }).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Mark(Glyph.Music, 22, mint)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text("Xem tiếp", color = mint, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(last.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Mark(Glyph.Arrow)
            }
            if (last.channel.isNotBlank())
                TextButton(onClick = { submit(last.channel) }) {
                    Text("Thêm từ " + last.channel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            Spacer(Modifier.height(12.dp))
        }
        if (picks.isNotEmpty()) {
            SectionTitle("Dành cho bạn")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
            ) {
                items(picks, key = { it.id }) { clip ->
                    Column(
                        Modifier.width(184.dp)
                            .glass(18, action = { playPick(clip.id) })
                            .padding(8.dp)
                    ) {
                        AsyncImage(
                            clip.image,
                            null,
                            Modifier.fillMaxWidth()
                                .aspectRatio(16f / 9)
                                .clip(RoundedCornerShape(12.dp))
                                .background(slate),
                            contentScale = ContentScale.Crop,
                        )
                        Text(
                            clip.title,
                            Modifier.padding(top = 8.dp),
                            maxLines = 2,
                            minLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            clip.channel,
                            color = muted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        SectionTitle("Theo chủ đề")
        Spacer(Modifier.height(14.dp))
        repeat(2) { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) { col ->
                    val i = row * 2 + col
                    Box(
                        Modifier.weight(1f)
                            .aspectRatio(1.5f)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { submit(queries[i]) }
                    ) {
                        GenreCover(i, Modifier.matchParentSize())
                        Box(
                            Modifier.matchParentSize()
                                .border(
                                    1.dp,
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xACFFFFFF),
                                            Color(0x21FFFFFF),
                                            Color(0x60FFFFFF),
                                        )
                                    ),
                                    RoundedCornerShape(22.dp),
                                )
                        )
                        Text(
                            genreNames[i],
                            Modifier.align(Alignment.BottomStart)
                                .padding(horizontal = 15.dp, vertical = 12.dp),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun Results(
    clips: List<Clip>,
    saved: List<Clip>,
    state: LazyListState,
    open: (String) -> Unit,
    toggle: (Clip) -> Unit,
) {
    LazyColumn(
        state = state,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 12.dp),
    ) {
        items(clips, key = { it.id }) { c ->
            val marked = saved.any { it.id == c.id }
            Row(
                Modifier.fillMaxWidth()
                    .glass(23, action = { open(c.id) })
                    .padding(start = 10.dp, top = 11.dp, bottom = 11.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.fillMaxWidth(.32f)
                        .aspectRatio(1.6f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(slate),
                    contentAlignment = Alignment.Center,
                ) {
                    Mark(Glyph.List, 22, muted)
                    AsyncImage(
                        c.image,
                        null,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        c.title,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        c.channel,
                        color = muted,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = { toggle(c) },
                    modifier =
                        Modifier.semantics {
                            contentDescription = if (marked) "Bỏ lưu" else "Lưu video"
                        },
                ) {
                    Mark(if (marked) Glyph.Check else Glyph.Save, 20, if (marked) mint else muted)
                }
            }
        }
    }
}

@Composable
fun SettingLine(
    icon: Glyph,
    title: String,
    description: String,
    enabled: Boolean,
    change: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).glass(19), contentAlignment = Alignment.Center) {
            Mark(icon, 19, mint)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
            Text(description, fontSize = 12.sp, lineHeight = 17.sp, color = muted)
        }
        Switch(
            checked = enabled,
            onCheckedChange = change,
            modifier = Modifier.semantics { contentDescription = title },
        )
    }
}

@Composable
fun SettingsPane(
    service: PlaybackService,
    sponsor: Boolean,
    sponsorChange: (Boolean) -> Unit,
    reduceChange: (Boolean) -> Unit,
    themeChange: (GlassTheme) -> Unit,
) {
    val scroll = rememberScrollState()
    Column(
        Modifier.fillMaxSize().verticalScroll(scroll),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionTitle("Cài đặt")
        ThemePicker(themeChange)
        Preferences(service)
        PrivateDnsCard()
        Column(
            Modifier.fillMaxWidth()
                .glass(
                    tint = Color(0x93121939),
                    refract = !scroll.canScrollForward && !scroll.canScrollBackward,
                )
        ) {
            SettingLine(
                Glyph.Spark,
                "Giảm độ trong suốt",
                "Tăng độ tương phản của nền và chữ.",
                ReduceGlass.current,
                reduceChange,
            )
            HorizontalDivider(
                Modifier.padding(horizontal = 18.dp),
                color = Color.White.copy(alpha = .14f),
            )
            SettingLine(
                Glyph.Shield,
                "SponsorBlock",
                "Tua qua đoạn tài trợ. Khi bật, mã video được gửi đến sponsor.ajay.app.",
                sponsor,
                sponsorChange,
            )
        }
        Column(
            Modifier.fillMaxWidth()
                .glass(
                    tint = Color(0x93121939),
                    refract = !scroll.canScrollForward && !scroll.canScrollBackward,
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Mở video từ YouTube", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Text(
                "Chọn Chia sẻ → NoAdsNoWorries, hoặc sao chép liên kết rồi nhấn nút dán ở góc trên màn hình Khám phá.",
                fontSize = 14.sp,
                color = muted,
            )
            Text("Quyền riêng tư", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Text(
                "Video đã lưu và vị trí xem nằm trên máy. Từ khóa và yêu cầu phát được gửi đến YouTube. Không cần đăng nhập.",
                color = muted,
                fontSize = 14.sp,
            )
        }
        Text(
            "NoAdsNoWorries ${BuildConfig.VERSION_NAME}",
            fontSize = 12.sp,
            color = muted,
            modifier = Modifier.padding(8.dp),
        )
    }
}
