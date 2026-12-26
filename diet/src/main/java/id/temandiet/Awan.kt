package id.temandiet

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDateTime
import java.util.concurrent.Executors

/**
 * Cadangan otomatis ke berkas pilihan pemakai, misalnya di Google Drive. Tidak ada akun atau server milik aplikasi:
 * Android yang memberi izin menulis ke satu berkas itu saja, dan aplikasi penyimpanannya yang mengunggah.
 */
object Awan {
    var keadaan by mutableStateOf(""); private set
    var aktif by mutableStateOf(false); private set
    private val kerja = Executors.newSingleThreadExecutor(); private val utama = Handler(Looper.getMainLooper()); private var tunda: Runnable? = null
    private fun simpanan(ctx: Context) = ctx.getSharedPreferences("awan", Context.MODE_PRIVATE)
    private fun tujuan(ctx: Context) = simpanan(ctx).getString("berkas", null)?.let { Uri.parse(it) }
    fun siapkan(ctx: Context) { aktif = tujuan(ctx) != null; keadaan = simpanan(ctx).getString("kapan", "") ?: "" }
    fun pilih(ctx: Context, u: Uri, isi: String) { try { ctx.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) } catch (e: SecurityException) { }; simpanan(ctx).edit().putString("berkas", u.toString()).apply(); aktif = true; tulis(ctx, isi) }
    fun matikan(ctx: Context) { simpanan(ctx).edit().remove("berkas").remove("kapan").apply(); aktif = false; keadaan = "" }
    /** Ditulis beberapa detik setelah perubahan terakhir, supaya satu rangkaian ketukan jadi satu kali unggah. */
    fun berubah(ctx: Context, isi: () -> String) { if (!aktif) return; tunda?.let { utama.removeCallbacks(it) }; tunda = Runnable { tunda = null; tulis(ctx, isi()) }.also { utama.postDelayed(it, 6_000) } }
    /** Aplikasi ditinggal: yang masih menunggu langsung ditulis. */
    fun tuntaskan() { tunda?.let { utama.removeCallbacks(it); it.run() } }
    fun tulis(ctx: Context, isi: String) { val u = tujuan(ctx) ?: return
        kerja.execute { val hasil = try { ctx.contentResolver.openOutputStream(u, "wt")!!.use { it.write(isi.toByteArray()) }; LocalDateTime.now().let { "${it.dayOfMonth} ${it.toLocalDate().bulan}, ${"%02d.%02d".format(it.hour, it.minute)}" } } catch (e: Exception) { "gagal, buka lagi berkasnya" }
            utama.post { keadaan = hasil; simpanan(ctx).edit().putString("kapan", hasil).apply() } } }
    fun baca(ctx: Context, u: Uri): String? = try { ctx.contentResolver.openInputStream(u)!!.use { it.readBytes().toString(Charsets.UTF_8) } } catch (e: Exception) { null }
}
