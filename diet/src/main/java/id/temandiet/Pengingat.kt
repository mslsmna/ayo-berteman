package id.temandiet

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Pengingat harian. Hanya satu alarm yang dipasang, yaitu untuk hal berikutnya, lalu dipasang lagi sesudah berbunyi.
 * Yang sudah dicentang tidak diingatkan.
 */
object Pengingat {
    /** Yang bisa diingatkan, dan jenis tugasnya. */
    val MACAM = listOf(Triple("malam", "Pindahkan lauk ke kulkas", setOf(Jenis.MALAM)), Triple("belanja", "Belanja dan isi plastik", setOf(Jenis.BELANJA, Jenis.SIAPKAN)), Triple("masak", "Waktunya masak", setOf(Jenis.MAKAN, Jenis.BEKAL)), Triple("latihan", "Latihan", setOf(Jenis.LATIHAN)), Triple("timbang", "Timbang pagi", setOf(Jenis.TIMBANG)))
    private const val SALURAN = "harian"; private const val NOMOR = 21
    var pilihan by mutableStateOf(emptySet<String>()); private set
    private fun simpanan(ctx: Context) = ctx.getSharedPreferences("pengingat", Context.MODE_PRIVATE)
    fun muat(ctx: Context) { pilihan = simpanan(ctx).getStringSet("pilihan", emptySet())!!.toSet() }
    fun boleh(ctx: Context) = Build.VERSION.SDK_INT < 33 || ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    fun atur(ctx: Context, id: String, ya: Boolean) { pilihan = if (ya) pilihan + id else pilihan - id; simpanan(ctx).edit().putStringSet("pilihan", pilihan).apply(); pasang(ctx) }

    /** Yang diingatkan sesudah waktu ini, hari ini atau besok. Masak diingatkan waktu mulai masak, bukan waktu makan. */
    fun berikut(h: Hitung, dari: LocalDateTime = jam()): Pair<LocalDateTime, Tugas>? { val jenis = MACAM.filter { it.first in pilihan }.flatMap { it.third }.toSet()
        return (0L..1L).map { dari.toLocalDate().plusDays(it) }.flatMap { t -> Harian(h).tugas(t).filter { it.jenis in jenis && !it.selesai && it.akhir > it.mulai && (it.jenis != Jenis.MAKAN || it.masak) }.map { waktu(t, it) to it } }.filter { it.first > dari }.minByOrNull { it.first } }
    private fun waktu(t: LocalDate, x: Tugas): LocalDateTime = t.atStartOfDay().plusMinutes((x.jam * 60 + .5f).toLong() - x.menit)

    fun pasang(ctx: Context) { val app = ctx.applicationContext; val m = (app as Aplikasi).milik; val alarm = app.getSystemService(AlarmManager::class.java); val nanti = niat(app, "bunyi", 0)
        alarm.cancel(nanti); val (kapan, _) = m?.takeIf { pilihan.isNotEmpty() && boleh(app) }?.let { berikut(it.hitung) } ?: return
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, kapan.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), nanti) }
    private fun niat(ctx: Context, apa: String, nomor: Int, kunci: String = "") = PendingIntent.getBroadcast(ctx, nomor, Intent(ctx, Penerima::class.java).setAction(apa).putExtra("kunci", kunci).putExtra("tanggal", "${hariIni()}"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Alarmnya boleh meleset beberapa menit, jadi yang ditampilkan adalah yang jamnya baru lewat dan belum dikerjakan. */
    fun bunyi(ctx: Context) { val m = (ctx.applicationContext as Aplikasi).milik ?: return; val kini = jam(); val jenis = MACAM.filter { it.first in pilihan }.flatMap { it.third }.toSet()
        Harian(m.hitung).tugas().filter { it.jenis in jenis && !it.selesai && it.akhir > it.mulai && (it.jenis != Jenis.MAKAN || it.masak) && waktu(hariIni(), it).let { w -> w <= kini.plusMinutes(1) && w > kini.minusMinutes(40) } }.maxByOrNull { it.jam }?.let { tampil(ctx, it) } }
    fun tampil(ctx: Context, x: Tugas) { if (!boleh(ctx)) return; val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(SALURAN, "Pengingat harian", NotificationManager.IMPORTANCE_DEFAULT))
        val judul = if (x.masak) "Masak ${x.judul.replaceFirstChar { it.lowercase() }}" else x.judul; val ket = if (x.masak) "${x.menit} menit. ${x.ket}" else x.ket
        val b = Notification.Builder(ctx, SALURAN).setSmallIcon(R.drawable.ikon_satu).setContentTitle(judul).setContentText(ket).setStyle(Notification.BigTextStyle().bigText(ket)).setAutoCancel(true).setColor(0xFF2D6A4D.toInt())
            .setContentIntent(PendingIntent.getActivity(ctx, 1, Intent(ctx, MainActivity::class.java).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("buka", "hari"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        if (x.jenis == Jenis.MALAM || x.jenis == Jenis.LATIHAN) b.addAction(Notification.Action.Builder(null, "Sudah", niat(ctx, "sudah", 2, x.kunci)).build())
        nm.notify(NOMOR, b.build()) }
    fun hapus(ctx: Context) = ctx.getSystemService(NotificationManager::class.java).cancel(NOMOR)
}

/** Alarm berbunyi, tombol "Sudah" di pemberitahuan, HP baru menyala, atau aplikasinya baru diperbarui. */
class Penerima : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        val m = (ctx.applicationContext as Aplikasi).milik
        when (i.action) {
            "bunyi" -> Pengingat.bunyi(ctx)
            "sudah" -> { Pengingat.hapus(ctx); if (m != null && i.getStringExtra("tanggal") == "${hariIni()}") when (i.getStringExtra("kunci")?.substringBefore(':')) { Jenis.MALAM.name -> m.catatan.aturCek(Harian(m.hitung).kunciMalam(hariIni()), true); Jenis.LATIHAN.name -> m.catatan.aturGerak(true) } }
        }
        Pengingat.pasang(ctx)
    }
}
