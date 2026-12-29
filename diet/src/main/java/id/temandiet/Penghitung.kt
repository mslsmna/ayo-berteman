package id.temandiet

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Penghitung waktu latihan. Patokannya jam perangkat, jadi tetap tepat walau layar sempat pindah. */
class Penghitung(private val c: Catatan, private val h: Hitung) {
    var daftar by mutableStateOf(h.susunLatihan()); private set
    var ke by mutableIntStateOf(0); private set
    /** Detik tersisa di langkah ini. Nol berarti langkahnya belum dimulai. */
    var sisa by mutableIntStateOf(0); private set
    var jalan by mutableStateOf(false); private set
    private var kunci = h.kunciLatihan
    private var akhir = 0L; private var detak = 0L
    private val tangan = Handler(Looper.getMainLooper())
    private val nada by lazy { try { ToneGenerator(AudioManager.STREAM_MUSIC, 90) } catch (e: RuntimeException) { null } }

    val selesai get() = ke >= daftar.size
    val kini get() = daftar.getOrNull(minOf(ke, daftar.lastIndex)) ?: Langkah("", "", 0)
    val tampil get() = if (selesai) 0 else if (sisa > 0) sisa else kini.detik
    val menit get() = (daftar.sumOf { it.detik } + 30) / 60
    val sudahMulai get() = ke > 0 || sisa > 0

    /** Hari atau fase berganti: susunan latihannya ikut diganti, kecuali sedang dipakai. */
    fun segarkan() { if (!jalan && kunci != h.kunciLatihan) { kunci = h.kunciLatihan; daftar = h.susunLatihan(); ke = 0; sisa = 0 } }
    fun mulaiJeda() {
        if (jalan) { jeda(); return }
        if (selesai) ke = 0
        if (sisa == 0) sisa = kini.detik
        jalan = true; detak = SystemClock.elapsedRealtime(); akhir = detak + sisa * 1000L; tangan.post(putar)
    }
    fun pindah(langkah: Int) { val tadi = jalan; jeda(); ke = (ke + langkah).coerceIn(0, daftar.size); sisa = if (selesai) 0 else kini.detik; if (tadi && !selesai) mulaiJeda() }
    fun ulang() { jeda(); ke = 0; sisa = 0 }
    private fun hitungSisa() = maxOf(0L, (akhir - SystemClock.elapsedRealtime() + 999) / 1000).toInt()
    private fun jeda() { if (jalan) sisa = hitungSisa(); jalan = false; tangan.removeCallbacks(putar) }
    private val putar = object : Runnable {
        override fun run() {
            if (!jalan) return
            val t = SystemClock.elapsedRealtime()
            // HP tertidur lebih dari 10 menit: anggap latihannya ditinggal, jadi waktunya tidak dihitung.
            if (t - detak > 600_000) { akhir += t - detak; jeda(); return }
            detak = t; var ganti = false
            while (jalan && akhir <= t) { ke++; ganti = true; if (selesai) { sisa = 0; jalan = false; c.aturGerak(true) } else akhir += kini.detik * 1000L }
            if (ganti) nada?.startTone(if (selesai) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP, if (selesai) 600 else 180)
            if (jalan) { sisa = hitungSisa(); tangan.postDelayed(this, 200) }
        }
    }
}
fun waktu(detik: Int) = "${detik / 60}:${(detik % 60).toString().padStart(2, '0')}"
