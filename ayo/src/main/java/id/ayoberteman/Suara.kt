package id.ayoberteman

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** Memutar rekaman kalimat. Rekaman keluarga didahulukan, sisanya memakai rekaman bawaan di assets/suara. */
class Suara(private val ctx: Context, private val k: Kemajuan) {
    private val utama = Handler(Looper.getMainLooper())
    private val folder = File(ctx.filesDir, "rekaman").apply { mkdirs() }
    private var giliran = 0
    private var pemutar: MediaPlayer? = null
    private var nadaHabis = 0L
    private var kini: List<String>? = null
    private var ulangNanti: List<String>? = null
    var bicara by mutableStateOf(false); private set
    /** Naik tiap kali rekaman keluarga berubah, supaya daftarnya digambar ulang. */
    var versiRekaman by mutableIntStateOf(0); private set
    var sedangMerekam by mutableStateOf<String?>(null); private set

    private val rekamanBawaan by lazy { ctx.assets.list("suara")?.toHashSet() ?: hashSetOf() }
    /** Ada rekamannya, bawaan atau buatan keluarga. */
    fun ada(teks: String) = kunci(teks) + ".mp3" in rekamanBawaan || berkas(teks).exists()
    fun ucap(vararg teks: String) {
        val isi = teks.filter { it.isNotEmpty() }; if (isi.isEmpty()) return
        diam(); kini = isi; bicara = true
        val nomor = giliran
        utama.postDelayed({ putar(isi, 0, nomor) }, maxOf(0L, nadaHabis - SystemClock.uptimeMillis()))
    }
    private fun putar(isi: List<String>, i: Int, nomor: Int) {
        if (nomor != giliran) return
        if (i >= isi.size) { bicara = false; kini = null; return }
        fun lanjut() { utama.postDelayed({ putar(isi, i + 1, nomor) }, if (i + 1 < isi.size) JEDA_KALIMAT else 0L) }
        val m = MediaPlayer(); pemutar = m
        try {
            m.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            val milik = berkas(isi[i])
            if (milik.exists()) m.setDataSource(milik.path)
            else ctx.assets.openFd("suara/${kunci(isi[i])}.mp3").use { m.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            m.setOnPreparedListener {
                if (nomor != giliran) { it.release(); return@setOnPreparedListener }
                val laju = k.tempo / NORMAL
                it.start()
                if (!milik.exists() && laju !in 0.98f..1.02f) try { it.playbackParams = it.playbackParams.setSpeed(laju) } catch (e: Exception) {}
            }
            m.setOnCompletionListener { it.release(); if (pemutar === it) pemutar = null; if (nomor == giliran) lanjut() }
            m.setOnErrorListener { it2, _, _ -> it2.release(); if (pemutar === it2) pemutar = null; if (nomor == giliran) lanjut(); true }
            m.prepareAsync()
        } catch (e: Exception) { m.release(); if (pemutar === m) pemutar = null; lanjut() }
    }
    fun diam() {
        giliran++; bicara = false; kini = null; ulangNanti = null
        pemutar?.let { try { it.release() } catch (e: Exception) {} }; pemutar = null
    }
    /** Aplikasi ditinggal di tengah kalimat: berhenti, lalu diulang waktu kembali. */
    fun tinggalkan() { val x = kini; berhentiRekam(); diam(); ulangNanti = x }
    fun kembali() { ulangNanti?.let { ucap(*it.toTypedArray()) } }

    /* ---- bunyi kecil ---- */
    fun nada(n: IntArray) {
        if (!k.bunyi) return
        val total = n.size * 90 + 180; nadaHabis = SystemClock.uptimeMillis() + n.size * 90 + 160
        val pcm = ShortArray(LAJU * total / 1000)
        n.forEachIndexed { i, hz ->
            val awal = LAJU * i * 90 / 1000
            for (s in 0 until min(LAJU * 240 / 1000, pcm.size - awal)) {
                val t = s.toDouble() / LAJU; val keras = min(1.0, t / 0.02) * exp(-t * 14)
                pcm[awal + s] = (pcm[awal + s] + sin(2 * PI * hz * t) * keras * 4200).toInt().coerceIn(-32768, 32767).toShort()
            }
        }
        try {
            val a = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(LAJU).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(pcm.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
            a.write(pcm, 0, pcm.size); a.play()
            utama.postDelayed({ a.release() }, total + 200L)
        } catch (e: Exception) {}
    }

    /* ---- rekaman keluarga ---- */
    private var perekam: MediaRecorder? = null
    private fun berkas(teks: String) = File(folder, kunci(teks) + ".m4a")
    fun adaRekaman(teks: String) = berkas(teks).exists()
    fun hapusRekaman(teks: String) { berkas(teks).delete(); versiRekaman++ }
    fun mulaiRekam(teks: String): Boolean {
        berhentiRekam(); diam()
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else @Suppress("DEPRECATION") MediaRecorder()
        return try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC); r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44100); r.setAudioEncodingBitRate(96000); r.setMaxDuration(30_000)
            r.setOutputFile(File(folder, "sementara.m4a").path); r.prepare(); r.start()
            perekam = r; sedangMerekam = teks; true
        } catch (e: Exception) { r.release(); false }
    }
    fun berhentiRekam() {
        val r = perekam ?: return; val teks = sedangMerekam; perekam = null; sedangMerekam = null
        // Berhenti terlalu cepat membuat berkasnya rusak, jadi rekaman lama dibiarkan.
        val utuh = try { r.stop(); true } catch (e: RuntimeException) { false }
        r.release()
        val s = File(folder, "sementara.m4a"); if (utuh && teks != null) s.renameTo(berkas(teks)) else s.delete()
        versiRekaman++
    }

    companion object {
        const val NORMAL = 0.9f
        private const val JEDA_KALIMAT = 380L
        private const val LAJU = 44100
        val BENAR = intArrayOf(660, 880, 1175); val LEMBUT = intArrayOf(392, 330); val KETUK = intArrayOf(520); val MENANG = intArrayOf(523, 659, 784, 1047)
        /** Nama berkas rekaman dari teksnya. Harus sama dengan key() di versi web. */
        fun kunci(t: String): String { var h = 5381; for (c in t) h = (h * 33) xor c.code; return "r" + h.toUInt().toString(36) }
    }
}
