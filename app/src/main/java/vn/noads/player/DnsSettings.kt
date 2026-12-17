package vn.noads.player

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

internal object DnsSettings {
    const val hostname = "dns.adguard-dns.com"
    fun supported(api: Int) = api >= Build.VERSION_CODES.P

    /** Launches a system UI only. Never reads or writes the user's DNS configuration. */
    fun openNetworkSettings(context: Context): Boolean {
        if (!supported(Build.VERSION.SDK_INT)) return false
        for (action in listOf(Settings.ACTION_WIRELESS_SETTINGS, Settings.ACTION_SETTINGS)) {
            try {
                context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            } catch (_: ActivityNotFoundException) {
                // Some OEMs do not expose the network settings action.
            } catch (_: SecurityException) {
                // Fall back to the system Settings home if the action is restricted.
            }
        }
        return false
    }

    fun copyHostname(context: Context): Boolean {
        val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return false
        return try {
            clipboard.setPrimaryClip(ClipData.newPlainText("DNS riêng tư", hostname))
            true
        } catch (_: SecurityException) {
            false
        }
    }
}

@Composable
internal fun PrivateDnsCard() {
    val context = LocalContext.current
    var feedback by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxWidth().glass().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Lọc tên miền bằng DNS", style = MaterialTheme.typography.titleMedium)
        if (!DnsSettings.supported(Build.VERSION.SDK_INT)) {
            Text("DNS riêng tư trong Android cần Android 9 trở lên. Ứng dụng không thay đổi mạng trên máy này.")
            return@Column
        }
        Text("Tùy chọn DNS riêng tư của Android. Không chạy VPN. Khi bật, yêu cầu DNS của hệ thống sẽ được gửi tới AdGuard DNS; ứng dụng này không ghi lại truy vấn.")
        Text("Vào Mạng và Internet → DNS riêng tư → Tên máy chủ của nhà cung cấp. Dán địa chỉ bên dưới rồi bấm Lưu. Tên mục có thể khác theo hãng.")
        SelectionContainer { Text(DnsSettings.hostname) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = {
                feedback = if (DnsSettings.copyHostname(context)) "Đã sao chép địa chỉ DNS."
                    else "Không sao chép được. Bạn có thể chọn địa chỉ ở trên."
            }) { Text("Sao chép") }
            TextButton(onClick = {
                feedback = if (DnsSettings.openNetworkSettings(context)) ""
                    else "Không mở được Cài đặt. Bạn có thể tìm “DNS riêng tư” trong Cài đặt Android."
            }) { Text("Mở cài đặt") }
        }
        if (feedback.isNotEmpty()) Text(feedback)
        Text("Chỉ lọc theo tên miền; không chặn được quảng cáo chen trong video YouTube. Một số ứng dụng dùng DNS riêng có thể không chịu bộ lọc.")
        Text("Nếu mất mạng hoặc muốn hoàn tác, vào lại DNS riêng tư và khôi phục lựa chọn trước đó. Ứng dụng không xác nhận DNS đã bật.")
    }
}
