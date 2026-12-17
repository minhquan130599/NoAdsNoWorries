package vn.noads.player

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import java.io.File
import kotlinx.coroutines.*

@Composable
private fun Strip(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun Pill(text: String, on: Boolean = false, click: () -> Unit) {
    Text(
        text,
        Modifier.glass(22, if (on) mint else ColorBase) { click() }
            .padding(horizontal = 15.dp, vertical = 12.dp),
        color = if (on) ink else androidx.compose.ui.graphics.Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
    )
}

private val ColorBase = androidx.compose.ui.graphics.Color(0x42142241)

@Composable
fun ShelfHeader(s: PlaybackService, section: String, change: (String) -> Unit, count: Int) {
    val lib = s.library
    var confirm by remember { mutableStateOf(false) }
    val name = section.removePrefix("list:")
    Row(verticalAlignment = Alignment.CenterVertically) {
        SectionTitle("Thư viện")
        Spacer(Modifier.weight(1f))
        Text("$count video", color = muted)
    }
    Spacer(Modifier.height(12.dp))
    Strip {
        Pill("Đã lưu", section == "saved") { change("saved") }
        Pill("Lịch sử", section == "history") { change("history") }
        lib.lists.keys.forEach { title ->
            Pill(title, section == "list:" + title) { change("list:" + title) }
        }
    }
    if (section != "saved")
        Row {
            TextButton(onClick = { confirm = true }) {
                Text(if (section == "history") "Xóa lịch sử" else "Xóa danh sách")
            }
        }
    Spacer(Modifier.height(12.dp))
    if (confirm)
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(if (section == "history") "Xóa lịch sử xem?" else "Xóa $name?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (section == "history") s.clearHistory() else lib.update(name, null)
                        change("saved")
                        confirm = false
                    }
                ) {
                    Text("Xóa")
                }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Hủy") } },
        )
}

@Composable
fun Options(s: PlaybackService, clip: Clip, enterFocus: (() -> Unit)?) {
    var panel by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    val lib = s.library
    Strip {
        Pill("＋ Danh sách") { panel = "Danh sách phát" }
        Pill("Tốc độ · ${s.speed}×") { panel = "Tốc độ" }
        Pill(
            if (s.timer == 0) "Hẹn giờ" else "%02d:%02d".format(s.timer / 60, s.timer % 60),
            s.timer > 0,
        ) {
            panel = "Hẹn giờ tắt"
        }
    }
    Strip {
        if (enterFocus != null) Pill("Chỉ xem", click = enterFocus)
        Pill("Chỉ nghe", s.soundOnly) { s.audioOnly(!s.soundOnly) }
        if (s.soundOnly) Pill("Lặp bài", s.loop) { s.loopTrack(!s.loop) }
        if (Plan.adjacent(s.queue, clip.id, -1) != null) Pill("Trước") { s.advance(-1) }
        if (Plan.adjacent(s.queue, clip.id, 1) != null) Pill("Tiếp") { s.advance() }
        if (s.queue.isNotEmpty()) Pill("Hàng đợi · ${s.queue.size}") { panel = "Hàng đợi" }
    }
    if (panel.isNotEmpty())
        AlertDialog(
            onDismissRequest = { panel = "" },
            title = { Text(panel) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    when (panel) {
                        "Tốc độ" ->
                            listOf(.25f, .5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f).forEach {
                                v ->
                                TextButton(
                                    onClick = {
                                        s.rate(v)
                                        panel = ""
                                    }
                                ) {
                                    Text("$v×")
                                }
                            }
                        "Hẹn giờ tắt" ->
                            listOf(0, 5, 15, 30, 45, 60, 90).forEach { v ->
                                TextButton(
                                    onClick = {
                                        s.sleep(v)
                                        panel = ""
                                    }
                                ) {
                                    Text(if (v == 0) "Tắt hẹn giờ" else "$v phút")
                                }
                            }
                        "Hàng đợi" ->
                            s.queue.forEachIndexed { i, c ->
                                TextButton(
                                    onClick = {
                                        val offset = i - s.queue.indexOfFirst { it.id == clip.id }
                                        if (offset != 0) s.advance(offset)
                                        panel = ""
                                    }
                                ) {
                                    Text((if (c.id == clip.id) "▶ " else "") + c.title)
                                }
                            }
                        else -> {
                            OutlinedTextField(
                                name,
                                { name = it.take(48) },
                                singleLine = true,
                                label = { Text("Tên danh sách mới") },
                            )
                            TextButton(
                                enabled = name.isNotBlank() && name.trim() !in lib.lists,
                                onClick = {
                                    lib.update(name.trim(), listOf(clip))
                                    name = ""
                                    panel = ""
                                },
                            ) {
                                Text("Tạo và thêm video")
                            }
                            lib.lists.forEach { (title, clips) ->
                                val exists = clips.any { it.id == clip.id }
                                TextButton(
                                    onClick = {
                                        lib.update(
                                            title,
                                            if (exists) clips.filterNot { it.id == clip.id }
                                            else clips + clip,
                                        )
                                        panel = ""
                                    }
                                ) {
                                    Text((if (exists) "− Bỏ khỏi " else "＋ Thêm vào ") + title)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { panel = "" }) { Text("Đóng") } },
        )
}

@Composable
fun Preferences(s: PlaybackService) {
    val lib = s.library
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("local", 0) }
    var auto by remember { mutableStateOf(prefs.getBoolean("updates", false)) }
    var status by remember { mutableStateOf("") }
    var release by remember { mutableStateOf<Release?>(null) }
    var apk by remember { mutableStateOf<File?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var check by remember { mutableIntStateOf(if (auto) 1 else 0) }
    LaunchedEffect(check) {
        if (check > 0) {
            busy = true
            apk = null
            release = null
            status = "Đang kiểm tra…"
            try {
                release = Updates.latest()
                status =
                    release?.let { "Đã có ${it.tag} · ${it.size/1048576} MB" }
                        ?: "Không có phiên bản ổn định mới hơn"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status =
                    if (e is IllegalArgumentException) "Bản mới thiếu APK hoặc SHA-256 hợp lệ"
                    else "Không kết nối được GitHub"
            } finally {
                busy = false
            }
        }
    }
    Column(Modifier.fillMaxWidth().glass()) {
        SettingLine(Glyph.Music, "Dynamic Glass", "Đổi màu giao diện theo ảnh video", s.dynamic) {
            s.dynamic = it
            prefs.edit().putBoolean("dynamic", it).apply()
        }
        SettingLine(Glyph.List, "Tự phát tiếp", "Theo thứ tự kết quả hoặc danh sách", s.autoplay) {
            s.autoplay = it
            prefs.edit().putBoolean("autoplay", it).apply()
        }
        SettingLine(
            Glyph.Shield,
            "Riêng tư",
            "Không ghi lịch sử hoặc vị trí xem mới",
            lib.privateMode,
        ) {
            lib.privacy(it)
        }
        SettingLine(Glyph.Arrow, "Kiểm tra cập nhật", "Liên hệ GitHub khi mở Cài đặt", auto) {
            auto = it
            prefs.edit().putBoolean("updates", it).apply()
            if (it && !busy) check++
        }
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                "Đã tua qua ${s.skipped/60000} phút ${s.skipped/1000%60} giây tài trợ",
                color = mint,
            )
            if (status.isNotBlank()) Text(status, fontSize = 13.sp)
            release?.let { item ->
                val file = apk
                if (!busy)
                    Button(
                        onClick = {
                            busy = true
                            scope.launch {
                                try {
                                    if (file == null) {
                                        status = "Đang tải…"
                                        apk =
                                            Updates.download(ctx, item) { status = "Đang tải $it%" }
                                        status = "Đã xác minh ${item.tag} và chữ ký APK"
                                    } else if (!ctx.packageManager.canRequestPackageInstalls()) {
                                        status =
                                            "Cấp quyền cài ứng dụng, sau đó quay lại và nhấn Cài đặt."
                                        ctx.startActivity(
                                            Intent(
                                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                                Uri.parse("package:" + ctx.packageName),
                                            )
                                        )
                                    } else {
                                        withContext(Dispatchers.IO) {
                                            Updates.verify(ctx, file, item)
                                        }
                                        ctx.startActivity(Updates.installer(ctx, file))
                                    }
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    apk = null
                                    status =
                                        if (e is IllegalArgumentException)
                                            "Từ chối APK • Kiểm tra SHA-256, mã gói, phiên bản hoặc chữ ký thất bại."
                                        else "Không tải hoặc mở được APK. Hãy thử lại."
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    ) {
                        Text(if (file == null) "Tải APK ${item.tag}" else "Cài đặt ${item.tag}")
                    }
            }
            Strip {
                TextButton(enabled = !busy, onClick = { check++ }) { Text("Kiểm tra ngay") }
                TextButton(
                    onClick = {
                        runCatching {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(repo)))
                            }
                            .onFailure { status = "Không có trình duyệt" }
                    }
                ) {
                    Text("Xem GitHub")
                }
            }
        }
    }
}
