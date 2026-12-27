package id.ayoberteman

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/**
 * Hewan yang mendengar. Mikrofon hanya dipakai untuk mengukur seberapa keras suara di depan tablet.
 * Bunyinya dibaca ke memori 50 milidetik demi 50 milidetik lalu langsung dibuang:
 * tidak pernah ditulis ke berkas, tidak disimpan, dan tidak dikirim ke mana pun.
 */
object Dengar {
    private fun p(ctx: Context) = ctx.getSharedPreferences("dengar", Context.MODE_PRIVATE)
    /** Orang tua bisa mematikannya. Kalau mati, tombol "Sudah kubilang" tetap ada seperti biasa. */
    fun nyala(ctx: Context) = p(ctx).getBoolean("nyala", true)
    fun aturNyala(ctx: Context, v: Boolean) = p(ctx).edit().putBoolean("nyala", v).apply()
    fun boleh(ctx: Context) = ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    /** Izin mikrofon hanya ditanyakan sekali dari dalam permainan. Sesudah itu lewat menu orang tua. */
    fun sudahDitanya(ctx: Context) = p(ctx).getBoolean("ditanya", false)
    fun tandaiDitanya(ctx: Context) = p(ctx).edit().putBoolean("ditanya", true).apply()

    /**
     * Menunggu sampai terdengar orang bicara kira-kira sepertiga detik. True kalau terdengar,
     * false kalau mikrofonnya tidak bisa dipakai. Selama [diam] bernilai true (aplikasinya sendiri
     * sedang bicara), suara diabaikan. [tingkat] menerima keras suara 0 sampai 1.
     */
    @SuppressLint("MissingPermission")
    suspend fun tunggu(ctx: Context, diam: () -> Boolean, tingkat: (Float) -> Unit): Boolean = withContext(Dispatchers.IO) {
        if (!boleh(ctx)) return@withContext false
        val laju = 16000
        val min = AudioRecord.getMinBufferSize(laju, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (min <= 0) return@withContext false
        val mik = try { AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, laju, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, laju)) } catch (e: Exception) { return@withContext false }
        try {
            if (mik.state != AudioRecord.STATE_INITIALIZED) return@withContext false
            mik.startRecording()
            val potong = ShortArray(laju / 20)
            var dasar = 0f; var contoh = 0; var keras = 0; var sepi = 0
            while (isActive) {
                val n = mik.read(potong, 0, potong.size)
                if (n < 0) return@withContext false
                if (n == 0) continue
                var jumlah = 0.0
                for (i in 0 until n) { val v = potong[i].toDouble(); jumlah += v * v }
                val rms = sqrt(jumlah / n).toFloat()
                if (diam()) { keras = 0; sepi = 0; tingkat(0f); continue }
                // Bunyi latar diukur dulu, jadi musik atau kipas angin tidak dianggap bicara.
                if (contoh < 8) { dasar = if (contoh == 0) rms else dasar * .7f + rms * .3f; contoh++; tingkat(0f); continue }
                val batas = maxOf(900f, dasar * 2.6f)
                tingkat(((rms - dasar) / (batas * 2f)).coerceIn(0f, 1f))
                if (rms > batas) { keras++; sepi = 0; if (keras >= 7) return@withContext true }
                else { sepi++; if (sepi > 4) keras = 0; dasar = dasar * .96f + rms * .04f }
            }
            false
        } catch (e: Exception) { false } finally {
            try { mik.stop() } catch (e: Exception) {}
            mik.release(); tingkat(0f)
        }
    }
}

/**
 * Tombol "Sudah kubilang" yang juga mendengar. Begitu anak bicara, apa pun ucapannya, hewannya langsung
 * menanggapi seperti tombolnya ditekan. Kalau mikrofon ditolak atau dimatikan, tombolnya tetap bisa ditekan.
 */
@Composable
fun TombolBilang(kalimat: String, tekan: () -> Unit, modifier: Modifier = Modifier, ukuran: Int = 22, tinggi: Dp = 64.dp) {
    val ctx = LocalContext.current; val s = LokalSuara.current; val tekanKini by rememberUpdatedState(tekan)
    var boleh by remember { mutableStateOf(Dengar.boleh(ctx)) }
    var sudah by remember(kalimat) { mutableStateOf(false) }
    var tingkat by remember { mutableFloatStateOf(0f) }
    val izin = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { boleh = it }
    LaunchedEffect(Unit) { if (!boleh && Dengar.nyala(ctx) && !Dengar.sudahDitanya(ctx)) { Dengar.tandaiDitanya(ctx); izin.launch(Manifest.permission.RECORD_AUDIO) } }
    val dengar = boleh && Dengar.nyala(ctx) && !sudah
    LaunchedEffect(dengar, kalimat) {
        if (!dengar) return@LaunchedEffect
        delay(500)
        if (Dengar.tunggu(ctx, { s.bicara }, { tingkat = it }) && !sudah) { sudah = true; tekanKini() }
    }
    val besar by animateFloatAsState(1f + tingkat * .7f, spring(dampingRatio = .6f, stiffness = Spring.StiffnessMedium), label = "dengar")
    Row(modifier, Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        if (dengar) Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(tinggi).semantics { contentDescription = "Hewannya mendengarkan" }, Alignment.Center) {
                Box(Modifier.size(tinggi).graphicsLayer { scaleX = besar; scaleY = besar; alpha = .35f + tingkat * .4f }.background(Warna.Kuning, CircleShape))
                Box(Modifier.size(tinggi * .72f).background(Color.White, CircleShape), Alignment.Center) { Ikon("mic", tinggi * .4f, Warna.Gelap) }
            }
        }
        Tombol("Sudah kubilang", { sudah = true; tekan() }, utama = true, ikon = "mic", ukuran = ukuran, tinggi = tinggi)
    }
}
