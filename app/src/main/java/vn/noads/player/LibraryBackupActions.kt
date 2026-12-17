package vn.noads.player

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun LibraryBackupActions(library: Library) {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<LibrarySnapshot?>(null) }

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val snapshot = library.snapshot()
        busy = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    LibraryBackup.writeDocument(resolver, uri, snapshot)
                }
                status = "Đã lưu bản sao danh sách phát và video đã lưu."
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                status = "Không ghi được bản sao. Chọn một tệp khác rồi thử lại."
            } finally {
                busy = false
            }
        }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            try {
                pending = withContext(Dispatchers.IO) {
                    LibraryBackup.readDocument(resolver, uri)
                }
                status = ""
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                status = "Không đọc được bản sao hoặc định dạng chưa được hỗ trợ. Dữ liệu không đổi."
            } finally {
                busy = false
            }
        }
    }

    Row {
        TextButton(enabled = !busy, onClick = { save.launch("NoAdsNoWorries-library.json") }) {
            Text("Xuất bản sao")
        }
        TextButton(enabled = !busy, onClick = { load.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) {
            Text("Nhập bản sao")
        }
    }
    if (status.isNotBlank()) Text(status)
    pending?.let { incoming ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Nhập bản sao thư viện?") },
            text = {
                Text("Tệp có ${incoming.saved.size} video đã lưu và ${incoming.lists.size} danh sách phát. Danh sách trùng tên sẽ được gộp; không xóa dữ liệu hiện có.")
            },
            confirmButton = {
                TextButton(onClick = {
                    library.importBackup(incoming)
                    pending = null
                    status = "Đã gộp bản sao vào thư viện."
                }) { Text("Gộp thư viện") }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("Hủy") }
            },
        )
    }
}
