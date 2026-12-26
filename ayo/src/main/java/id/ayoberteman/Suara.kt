package id.ayoberteman

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Memutar rekaman kalimat. Rekaman keluarga didahulukan, sisanya memakai rekaman bawaan di assets/suara.
 * Semua kalimat dalam satu giliran bicara disambung jadi satu aliran, jadi jedanya selalu sama dan tidak ada yang terpotong.
 */
class Suara(private val ctx: Context, private val k: Kemajuan) {
    private val utama = Handler(Looper.getMainLooper())
    private val studio = Executors.newSingleThreadExecutor { Thread(it, "suara").apply { priority = Thread.MAX_PRIORITY } }
    private val folder = File(ctx.filesDir, "rekaman").apply { mkdirs() }
    @Volatile private var giliran = 0
    private var nadaHabis = 0L
    private var kini: List<String>? = null
    private var ulangNanti: Pair<Float, List<String>>? = null
    private var tinggiKini = 1f
    var bicara by mutableStateOf(false); private set
    /** Kalimat yang sedang terdengar. Dipakai supaya mulut tokoh yang bicara ikut bergerak. */
    var kalimat by mutableStateOf<String?>(null); private set
    /** Bukaan mulut 0 sampai 1, mengikuti keras suara yang sedang keluar. */
    @Volatile var mulut = 0f; private set
    /** Berapa kali aliran suaranya sempat kosong. Hanya untuk uji. */
    @Volatile var tersendat = 0; private set
    /** Berapa kalimat yang sudah benar-benar terdengar. Hanya untuk uji. */
    @Volatile var diputar = 0; private set
    /** Naik tiap kali rekaman keluarga berubah, supaya daftarnya digambar ulang. */
    var versiRekaman by mutableIntStateOf(0); private set
    var sedangMerekam by mutableStateOf<String?>(null); private set

    private val rekamanBawaan by lazy { ctx.assets.list("suara")?.toHashSet() ?: hashSetOf() }
    /** Ada rekamannya, bawaan atau buatan keluarga. */
    fun ada(teks: String) = kunci(teks) + ".mp3" in rekamanBawaan || berkas(teks).exists()
    fun ucap(vararg teks: String) = ucapTinggi(1f, *teks)
    /** Tinggi suara diatur untuk hewan: gajah berat, semut melengking. */
    fun ucapTinggi(tinggi: Float, vararg teks: String) {
        val isi = teks.filter { it.isNotEmpty() }; if (isi.isEmpty()) return
        diam(); kini = isi; tinggiKini = tinggi; bicara = true
        val nomor = giliran; val tunggu = maxOf(0L, nadaHabis - SystemClock.uptimeMillis())
        studio.execute { try { mainkan(isi, nomor, tunggu, tinggi) } catch (e: Exception) {}; utama.post { if (nomor == giliran) { bicara = false; kini = null; kalimat = null; mulut = 0f } } }
    }
    fun diam() { giliran++; bicara = false; kini = null; ulangNanti = null; kalimat = null; mulut = 0f }
    /** Aplikasi ditinggal di tengah kalimat: berhenti, lalu diulang waktu kembali. */
    fun tinggalkan() { val x = kini?.let { tinggiKini to it }; berhentiRekam(); diam(); ulangNanti = x }
    fun kembali() { ulangNanti?.let { (tinggi, isi) -> ucapTinggi(tinggi, *isi.toTypedArray()) } }

    /* ---- aliran suara ---- */
    /** Satu kalimat di dalam aliran: letaknya, dan keras suaranya tiap LANGKAH contoh. */
    private class Bagian(val teks: String, val awal: Int, val panjang: Int, val keras: FloatArray)

    private fun mainkan(isi: List<String>, nomor: Int, tunggu: Long, tinggi: Float) {
        if (nomor != giliran) return
        terdengar = null
        val ukuran = maxOf(AudioTrack.getMinBufferSize(LAJU, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT), LAJU)
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(LAJU).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(ukuran).setTransferMode(AudioTrack.MODE_STREAM).build()
        try {
            val laju = k.tempo / NORMAL
            if (laju !in 0.98f..1.02f || tinggi != 1f) try { t.playbackParams = PlaybackParams().setSpeed(laju).setPitch(tinggi) } catch (e: Exception) {}
            val bagian = ArrayList<Bagian>(); var tertulis = 0; var mulai = false
            fun tulis(pcm: ShortArray): Boolean {
                var i = 0
                while (i < pcm.size) {
                    if (nomor != giliran) return false
                    val n = t.write(pcm, i, min(LANGKAH, pcm.size - i)); if (n < 0) return false
                    i += n; tertulis += n; ikuti(t, bagian, nomor)
                    // Diputar setelah kalimat pertama siap, supaya awalnya tidak tersendat.
                    if (!mulai && tertulis * 2 >= ukuran * 3 / 4) { t.play(); mulai = true }
                }
                return true
            }
            if (!tulis(ShortArray((LAJU * (AWAL + tunggu) / 1000).toInt()))) return
            isi.forEach { x ->
                val pcm = bunyi(x) ?: return@forEach
                if (bagian.isNotEmpty() && !tulis(ShortArray(LAJU * JEDA_KALIMAT / 1000))) return
                bagian += Bagian(x, tertulis, pcm.size, FloatArray(pcm.size / LANGKAH + 1) { n -> var puncak = 0; for (s in n * LANGKAH until min(pcm.size, (n + 1) * LANGKAH) step 8) puncak = maxOf(puncak, abs(pcm[s].toInt())); puncak / 32768f })
                if (!tulis(pcm)) return
            }
            // Android baru mulai memutar kalau penampungnya penuh, jadi kalimat pendek ditambah diam di belakangnya.
            if (bagian.isEmpty() || !tulis(ShortArray(maxOf(LAJU * EKOR / 1000, ukuran / 2 - tertulis + LANGKAH)))) return
            if (!mulai) t.play()
            val akhir = bagian.last().let { it.awal + it.panjang }; val batas = SystemClock.uptimeMillis() + (ukuran / 2 * 1000L / LAJU / laju).toLong() + 1_200
            while (nomor == giliran && t.playbackHeadPosition < akhir && SystemClock.uptimeMillis() < batas) { ikuti(t, bagian, nomor); Thread.sleep(16) }
            if (nomor == giliran) Thread.sleep(EKOR.toLong())
            tersendat += t.underrunCount
        } finally {
            // Dipotong di tengah: volumenya diturunkan dulu supaya tidak berbunyi "tek".
            if (nomor != giliran) for (v in floatArrayOf(.6f, .3f, .1f, 0f)) { t.setVolume(v); Thread.sleep(9) }
            try { t.pause(); t.flush() } catch (e: Exception) {}
            t.release()
        }
    }
    private fun ikuti(t: AudioTrack, bagian: List<Bagian>, nomor: Int) {
        val kepala = t.playbackHeadPosition; val b = bagian.lastOrNull { kepala >= it.awal }
        val x = if (b != null && kepala < b.awal + b.panjang) b else null
        if (nomor != giliran) return
        mulut = if (x == null) 0f else min(1f, x.keras[min(x.keras.lastIndex, (kepala - x.awal) / LANGKAH)] * 1.9f)
        if (x?.teks != terdengar) { terdengar = x?.teks; if (x != null) diputar++; val y = terdengar; utama.post { if (nomor == giliran) kalimat = y } }
    }
    private var terdengar: String? = null

    private val simpanan = object : LruCache<String, ShortArray>(6 * 1024) { override fun sizeOf(k: String, v: ShortArray) = v.size / 512 + 1 }
    /** Isi rekaman satu kalimat, sudah dibersihkan dari diam di kedua ujungnya. Null kalau tidak ada. */
    private fun bunyi(teks: String): ShortArray? {
        val milik = berkas(teks); val nama = if (milik.exists()) milik.path + milik.lastModified() else kunci(teks)
        simpanan.get(nama)?.let { return it }
        val pcm = try { if (milik.exists()) dekode { it.setDataSource(milik.path) } else ctx.assets.openFd("suara/${kunci(teks)}.mp3").use { f -> dekode { it.setDataSource(f.fileDescriptor, f.startOffset, f.length) } } } catch (e: Exception) { return null }
        var a = 0; var z = pcm.size; while (a < z && abs(pcm[a].toInt()) < 130) a++; while (z > a && abs(pcm[z - 1].toInt()) < 130) z--
        if (z - a < LAJU / 20) return null
        a = maxOf(0, a - LAJU / 100); z = min(pcm.size, z + LAJU / 50); val r = pcm.copyOfRange(a, z); val f = min(LAJU / 200, r.size / 2)
        for (i in 0 until f) { r[i] = (r[i] * i / f).toShort(); r[r.size - 1 - i] = (r[r.size - 1 - i] * i / f).toShort() }
        simpanan.put(nama, r); return r
    }
    /** Isi satu berkas bunyi utuh, untuk dicampur dengan bunyi lain. Kosong kalau gagal dibaca. */
    fun muatPcm(aset: String): ShortArray = try { ctx.assets.openFd(aset).use { f -> dekode { it.setDataSource(f.fileDescriptor, f.startOffset, f.length) } } } catch (e: Exception) { ShortArray(0) }
    private fun dekode(buka: (MediaExtractor) -> Unit): ShortArray {
        val e = MediaExtractor(); val isi = ByteArrayOutputStream(); var laju: Int; var kanal: Int
        try {
            buka(e); val nomor = (0 until e.trackCount).first { e.getTrackFormat(it).getString(MediaFormat.KEY_MIME)!!.startsWith("audio/") }; val f = e.getTrackFormat(nomor); e.selectTrack(nomor)
            laju = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); kanal = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val c = MediaCodec.createDecoderByType(f.getString(MediaFormat.KEY_MIME)!!)
            try {
                c.configure(f, null, null, 0); c.start(); val info = MediaCodec.BufferInfo(); var masuk = false; val batas = SystemClock.uptimeMillis() + 8_000
                while (SystemClock.uptimeMillis() < batas) {
                    if (!masuk) { val i = c.dequeueInputBuffer(2_000); if (i >= 0) { val n = e.readSampleData(c.getInputBuffer(i)!!, 0)
                        if (n < 0) { c.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); masuk = true } else { c.queueInputBuffer(i, 0, n, e.sampleTime, 0); e.advance() } } }
                    val o = c.dequeueOutputBuffer(info, 2_000)
                    if (o >= 0) { val b = c.getOutputBuffer(o)!!; val x = ByteArray(info.size); b.position(info.offset); b.get(x); isi.write(x); c.releaseOutputBuffer(o, false); if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break }
                    else if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { laju = c.outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE); kanal = c.outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT) }
                }
            } finally { c.release() }
        } finally { e.release() }
        val x = isi.toByteArray(); val n = x.size / 2 / kanal
        val satu = ShortArray(n) { i -> var j = 0; for (q in 0 until kanal) { val p = (i * kanal + q) * 2; j += (x[p + 1].toInt() shl 8) or (x[p].toInt() and 255) }; (j / kanal).toShort() }
        if (laju == LAJU) return satu
        return ShortArray((n.toLong() * LAJU / laju).toInt()) { i -> val p = i.toDouble() * laju / LAJU; val a = p.toInt().coerceAtMost(n - 1); val b = min(a + 1, n - 1); (satu[a] + (satu[b] - satu[a]) * (p - a)).toInt().toShort() }
    }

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
        /** Diam di awal supaya pengeras suara sempat menyala, di antara kalimat, dan di akhir. Dalam milidetik. */
        private const val AWAL = 80L
        private const val JEDA_KALIMAT = 340
        private const val EKOR = 60
        private const val LAJU = 44100
        private const val LANGKAH = 1024
        val BENAR = intArrayOf(660, 880, 1175); val LEMBUT = intArrayOf(392, 330); val KETUK = intArrayOf(520); val MENANG = intArrayOf(523, 659, 784, 1047)
        /** Nama berkas rekaman dari teksnya. Harus sama dengan key() di versi web. */
        fun kunci(t: String): String { var h = 5381; for (c in t) h = (h * 33) xor c.code; return "r" + h.toUInt().toString(36) }
    }
}
