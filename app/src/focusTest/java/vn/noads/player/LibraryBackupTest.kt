package vn.noads.player

import android.content.Context
import android.net.Uri
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LibraryBackupTest {
    private val a = Clip("abcdefghijk", "Bài hát", "Kênh", "https://example.com/never-export")
    private val b = Clip("lmnopqrstuv", "Bài tiếp", "Kênh mới")
    private val c = Clip("wxyz-abcdef", "Bài cuối", "Ba")

    @Test fun roundTripOmitsUrlsAndRetainsVietnameseAndOrder() {
        val snapshot = LibrarySnapshot(listOf(b, a), linkedMapOf("Yêu thích" to listOf(a), "Trống" to emptyList()))
        val bytes = LibraryBackup.encode(snapshot)
        assertFalse(bytes.toString(Charsets.UTF_8).contains("https:"))
        val restored = LibraryBackup.read(bytes.inputStream())
        assertEquals(listOf(b, a.copy(image = "")), restored.saved)
        assertEquals(listOf("Yêu thích", "Trống"), restored.lists.keys.toList())
    }

    @Test fun mergeKeepsLocalMetadataAndOrderAndAddsOnlyMissingIds() {
        val local = LibrarySnapshot(listOf(a), mapOf("Một" to listOf(a)))
        val fromFile = LibrarySnapshot(listOf(a.copy(title = "Khác"), b), linkedMapOf("Một" to listOf(a, c), "Hai" to listOf(b)))
        assertEquals(
            LibrarySnapshot(listOf(a, b), linkedMapOf("Một" to listOf(a, c), "Hai" to listOf(b))),
            local.merge(fromFile),
        )
        assertEquals(local.merge(fromFile), local.merge(fromFile).merge(fromFile))
    }

    @Test fun unknownSchemaAndUnknownVersionRejected() {
        for (p in listOf(
            """{"format":"something.else","version":1,"saved":[],"playlists":[]}""",
            """{"format":"noadsnoworries.library","version":2,"saved":[],"playlists":[]}""",
            """{"format":"noadsnoworries.library","version":"1","saved":[],"playlists":[]}""",
        )) assertThrows(Exception::class.java) { LibraryBackup.read(p.byteInputStream()) }
    }

    @Test fun rejectsArbitraryUrlsMalformedDocumentsAndDuplicatedPlaylistNames() {
        for (p in listOf(
            """{"format":"noadsnoworries.library","version":1,"saved":[["https://example.com","test","test"]],"playlists":[]}""",
            """{"format":"noadsnoworries.library","version":1,"saved":[],"playlists":[]} trailing""",
            """{"format":"noadsnoworries.library","version":1,"saved":[],"playlists":[{"name":"a","clips":[]},{"name":"a","clips":[]}]}""",
            """{"format":"noadsnoworries.library","version":1,"saved":[],"playlists":[],"history":[]}""",
        )) assertThrows(Exception::class.java) { LibraryBackup.read(p.byteInputStream()) }
    }

    @Test fun oversizedOrInvalidUtf8Rejected() {
        assertThrows(Exception::class.java) { LibraryBackup.read(ByteArray(2 * 1024 * 1024 + 1).inputStream()) }
        assertThrows(Exception::class.java) { LibraryBackup.read(byteArrayOf(-1).inputStream()) }
        assertThrows(Exception::class.java) {
            LibraryBackup.read(("[".repeat(4000) + "]".repeat(4000)).byteInputStream())
        }
    }

    @Test fun documentRoundTripUsesTheSameResolverEntryPointAsTheUi() {
        val app = RuntimeEnvironment.getApplication()
        val file = File.createTempFile("library-backup-fixture", ".json", app.cacheDir)
        try {
            val uri = Uri.fromFile(file)
            val snapshot = LibrarySnapshot(listOf(b), mapOf("Một" to listOf(c)))
            LibraryBackup.writeDocument(app.contentResolver, uri, snapshot)
            assertEquals(snapshot, LibraryBackup.readDocument(app.contentResolver, uri))
        } finally {
            file.delete()
        }
    }

    @Test fun readsLegacyPrefsAndPersistsMergeWithoutTouchingHistoryPositionsOrSettings() {
        val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("backupFixture", Context.MODE_PRIVATE)
        prefs.edit().clear()
            .putString("saved", encodeClips(listOf(a)).toString())
            .putString("history", encodeClips(listOf(c)).toString())
            .putString("playlists", org.json.JSONObject().put("Một", encodeClips(listOf(a))).toString())
            .putLong("pos." + c.id, 12000L)
            .putBoolean("private", true)
            .commit()
        val library = Library(prefs)
        assertEquals(listOf(a), library.saved)
        assertEquals(listOf(a), library.lists["Một"])
        val incoming = LibraryBackup.read(LibraryBackup.encode(LibrarySnapshot(listOf(b), mapOf("Một" to listOf(b)))).inputStream())
        library.importBackup(incoming)
        assertEquals(listOf(a, b), library.saved)
        assertEquals(listOf(a, b), library.lists["Một"])
        val reopened = Library(prefs)
        assertEquals(library.snapshot(), reopened.snapshot())
        assertEquals(listOf(c), reopened.history)
        assertTrue(reopened.privateMode)
        assertEquals(12000L, prefs.getLong("pos." + c.id, 0))
    }
}
