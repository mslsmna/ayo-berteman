package id.bersama

import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Pembaruan otomatis: GitHub membangun APK tiap kode berubah dan menaruhnya di Releases.
 * Aplikasi membaca versi.json di sana, mengunduh APK, mencocokkan sidik jarinya, lalu memasangnya
 * saat aplikasi tidak sedang dipakai. Android sendiri menolak APK yang tanda tangannya berbeda.
 */
object Pembaruan {
    enum class Keadaan { TERBARU, MEMERIKSA, MENGUNDUH, SIAP, PERLU_IZIN, PERLU_SETUJU, GAGAL }
    var keadaan by mutableStateOf(Keadaan.TERBARU)
    var versiBaru by mutableStateOf("")
    /** Jendela persetujuan Android, dibuka dari menu orang tua kalau perangkat memintanya. */
    var setuju: Intent? = null
    @Volatile var layarTerbuka = false

    private var repo = ""; private var saluran = ""; private var terpasang = 0
    /** Dipanggil sekali di Application.onCreate. Repo kosong berarti dibangun di luar GitHub, jadi tidak mencari versi baru. */
    fun siapkan(ctx: Context, repo: String, saluran: String, terpasang: Int) { this.repo = repo; this.saluran = saluran; this.terpasang = terpasang; jadwalkan(ctx) }

    private val kerja = Executors.newSingleThreadExecutor()
    private val sibuk = AtomicBoolean(false)
    private val utama = Handler(Looper.getMainLooper())
    private fun atur(k: Keadaan) { utama.post { keadaan = k } }
    private fun berkas(ctx: Context) = File(ctx.cacheDir, "pembaruan.apk")
    private fun catatan(ctx: Context) = ctx.getSharedPreferences("pembaruan", Context.MODE_PRIVATE)

    private fun jadwalkan(ctx: Context) {
        val j = ctx.getSystemService(JobScheduler::class.java)
        if (j.getPendingJob(NOMOR_TUGAS) == null) j.schedule(
            JobInfo.Builder(NOMOR_TUGAS, ComponentName(ctx, TugasPembaruan::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(6 * 60 * 60 * 1000L).setPersisted(true).build())
    }
    fun bolehMemasang(ctx: Context) = ctx.packageManager.canRequestPackageInstalls()
    fun mintaIzin(ctx: Context) = ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    fun periksa(ctx: Context, sesudah: () -> Unit = {}) {
        val c = ctx.applicationContext
        if (repo.isEmpty() || !sibuk.compareAndSet(false, true)) { sesudah(); return }
        kerja.execute {
            try { jalankan(c) } catch (e: Exception) { atur(Keadaan.GAGAL) } finally { sibuk.set(false); utama.post(sesudah) }
        }
    }
    private fun jalankan(ctx: Context) {
        atur(Keadaan.MEMERIKSA)
        val j = JSONObject(buka("$rumah/versi.json").inputStream.bufferedReader().use { it.readText() })
        val nomor = j.getInt("nomor"); val sidik = j.getString("sha256")
        if (nomor <= terpasang) { berkas(ctx).delete(); atur(Keadaan.TERBARU); return }
        utama.post { versiBaru = j.getString("nama") }
        val f = berkas(ctx)
        if (!f.exists() || sidikJari(f) != sidik) {
            atur(Keadaan.MENGUNDUH)
            val t = File(ctx.cacheDir, "pembaruan.unduh")
            // Alamat disusun sendiri dari nomor versi, jadi berkas hanya bisa datang dari repo ini.
            buka("$rumah/$saluran-$nomor.apk").inputStream.use { i -> t.outputStream().use { i.copyTo(it) } }
            if (sidikJari(t) != sidik) { t.delete(); atur(Keadaan.GAGAL); return }
            t.renameTo(f)
        }
        catatan(ctx).edit().putInt("siap", nomor).apply()
        atur(if (bolehMemasang(ctx)) Keadaan.SIAP else Keadaan.PERLU_IZIN)
        if (!layarTerbuka) pasang(ctx)
    }
    private fun buka(alamat: String) = (URL(alamat).openConnection() as HttpURLConnection).apply {
        connectTimeout = 20_000; readTimeout = 60_000; instanceFollowRedirects = true
        if (responseCode != 200) { disconnect(); throw java.io.IOException("HTTP $responseCode") }
    }
    private fun sidikJari(f: File): String {
        val d = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { i -> val b = ByteArray(65536); while (true) { val n = i.read(b); if (n < 0) break; d.update(b, 0, n) } }
        return d.digest().joinToString("") { "%02x".format(it) }
    }

    /** Dipanggil saat aplikasi ditinggal, supaya latihan anak tidak terputus. */
    fun pasangKalauSiap(ctx: Context) {
        val c = ctx.applicationContext
        if (catatan(c).getInt("siap", 0) > terpasang && berkas(c).exists()) kerja.execute { if (!layarTerbuka) try { pasang(c) } catch (e: Exception) {} }
    }
    fun pasangSekarang(ctx: Context) = kerja.execute { try { pasang(ctx.applicationContext) } catch (e: Exception) { atur(Keadaan.GAGAL) } }
    private fun pasang(ctx: Context) {
        val f = berkas(ctx); if (!f.exists() || !bolehMemasang(ctx)) return
        val pi = ctx.packageManager.packageInstaller
        pi.mySessions.forEach { try { pi.abandonSession(it.sessionId) } catch (e: Exception) {} }
        val s = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(ctx.packageName); setSize(f.length())
            if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        pi.openSession(pi.createSession(s)).use { sesi ->
            sesi.openWrite("$saluran.apk", 0, f.length()).use { o -> f.inputStream().use { it.copyTo(o) }; sesi.fsync(o) }
            val bendera = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            sesi.commit(PendingIntent.getBroadcast(ctx, 0, Intent(ctx, HasilPasang::class.java), bendera).intentSender)
        }
    }
    private const val NOMOR_TUGAS = 7
    /** Tiap aplikasi punya satu rilis tetap di repo ini; isinya diganti tiap ada versi baru. */
    private val rumah get() = "https://github.com/$repo/releases/download/$saluran"
}

class TugasPembaruan : JobService() {
    override fun onStartJob(p: JobParameters): Boolean { Pembaruan.periksa(this) { jobFinished(p, false) }; return true }
    override fun onStopJob(p: JobParameters) = true
}

class HasilPasang : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        when (i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                Pembaruan.setuju = if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java) else @Suppress("DEPRECATION") i.getParcelableExtra(Intent.EXTRA_INTENT)
                Pembaruan.keadaan = Pembaruan.Keadaan.PERLU_SETUJU
                if (Pembaruan.layarTerbuka) Pembaruan.setuju?.let { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            PackageInstaller.STATUS_SUCCESS -> Pembaruan.keadaan = Pembaruan.Keadaan.TERBARU
            else -> Pembaruan.keadaan = Pembaruan.Keadaan.GAGAL
        }
    }
}
