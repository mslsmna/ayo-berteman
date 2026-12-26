package id.ayoberteman

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/** Alat musik tiap hewan. Panjang semuanya sama, jadi digabung bagaimana pun tetap pas. */
private val ALAT = listOf("gendang" to "Gendang", "bas" to "Bas", "marimba" to "Marimba", "tepuk" to "Tepuk", "petik" to "Gitar", "suling" to "Suling", "kwek" to "Kwek", "meong" to "Nyanyi")

/** Mencampur beberapa putaran lagu jadi satu aliran, sehingga semuanya selalu mulai di ketukan yang sama. */
private class Campuran(private val putaran: List<ShortArray>) {
    private val panjang = putaran.minOf { it.size }; val nyala = BooleanArray(putaran.size); @Volatile private var jalan = true; @Volatile var ketukan = 0f; private set; private val keras = FloatArray(putaran.size)
    private val alir = thread(name = "konser", priority = Thread.MAX_PRIORITY) { val laju = 44_100; val ukuran = maxOf(AudioTrack.getMinBufferSize(laju, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT), laju / 5)
        try { val t = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()).setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(laju).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).setBufferSizeInBytes(ukuran).setTransferMode(AudioTrack.MODE_STREAM).build()
            t.play(); val blok = ShortArray(512); var n = 0L
            try { while (jalan) { for (i in blok.indices) { val p = ((n + i) % panjang).toInt(); var x = 0f; for (q in putaran.indices) if (keras[q] > 0f || nyala[q]) { keras[q] += ((if (nyala[q]) 1f else 0f) - keras[q]) * .0012f; if (!nyala[q] && keras[q] < .002f) keras[q] = 0f; x += putaran[q][p] * keras[q] }; val y = x / 32768f * .62f; blok[i] = (y / (1 + abs(y) * .45f) * 32000).toInt().coerceIn(-32768, 32767).toShort() }; n += blok.size; if (t.write(blok, 0, blok.size) < 0) break; ketukan = ((t.playbackHeadPosition.toLong() and 0xffffffffL) % panjang) / panjang.toFloat() * 16 } } finally { try { t.pause(); t.flush() } catch (e: Exception) {}; t.release() }
        } catch (e: Exception) {} }
    fun berhenti() { jalan = false; alir.join(400) }
}

/** Panggung hewan: ketuk hewannya, dia ikut main musik. Tidak ada benar atau salah. */
@Composable
fun MainKonser(terjeda: Boolean, lanjut: () -> Unit) { val k = LokalKemajuan.current; val s = LokalSuara.current; val b = LokalBunyi.current; val ctx = LocalContext.current; val hp = LokalUkuran.current == Ukuran.HP
    val pemain = remember { val p = k.pemain.shuffled(); List(ALAT.size) { p.getOrNull(it) ?: (Isi.hewan.map { x -> x.id } - p.toSet())[it] } }; val nyala = remember { mutableStateListOf<Boolean>().apply { repeat(ALAT.size) { add(false) } } }; var campur by remember { mutableStateOf<Campuran?>(null) }; val tik = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { b.musik(null) }
    // Lagunya disiapkan di belakang layar, dan dilepas waktu layarnya ditinggalkan.
    DisposableEffect(terjeda) { var c: Campuran? = null; var batal = false; if (!terjeda) thread { val isi = ALAT.map { s.muatPcm("bunyi/konser_${it.first}.ogg") }; if (!batal && isi.all { it.isNotEmpty() }) { c = Campuran(isi).also { x -> nyala.forEachIndexed { i, y -> x.nyala[i] = y } }; campur = c } }; onDispose { batal = true; campur = null; c?.let { x -> thread { x.berhenti() } } } }
    LaunchedEffect(Unit) { while (true) withFrameNanos { tik.longValue = it } }
    fun atur(i: Int, ya: Boolean) { nyala[i] = ya; campur?.nyala?.set(i, ya) }
    UcapSaatMuncul(Unit, "Ketuk hewannya, bikin lagumu!")
    Box(Modifier.fillMaxSize().background(Color(0xFF2B2350))) {
        Canvas(Modifier.fillMaxSize()) { val t = tik.longValue / 1e9f; val y = size.height * .74f; listOf(0xFFE5533D, 0xFFFFC93C, 0xFF3E9B63, 0xFF4B93C9).forEachIndexed { i, c -> val x = size.width * (.14f + i * .24f); val g = sin(t * .7f + i * 1.7f) * size.width * .06f; drawPath(Path().apply { moveTo(x - 14, 0f); lineTo(x + 14, 0f); lineTo(x + size.width * .1f + g, y); lineTo(x - size.width * .1f + g, y); close() }, Color(c), alpha = if (nyala.any { it }) .26f else .1f) }; drawRect(Color(0xFF5A3A7E), Offset(0f, y), Size(size.width, size.height - y)); drawRect(Color(0xFF7A55A0), Offset(0f, y), Size(size.width, 10.dp.toPx())) }
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars).padding(if (hp) 10.dp else 18.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            Teks("Ketuk hewannya, bikin lagumu!", 30, tebal = true, warna = Color.White, rata = TextAlign.Center)
            pemain.indices.chunked(if (hp) 3 else 4).forEach { baris -> Row(horizontalArrangement = Arrangement.spacedBy(if (hp) 8.dp else 22.dp)) { baris.forEach { i -> val ya = nyala[i]; val terang by animateFloatAsState(if (ya) 1f else 0f, label = "terang"); val d = if (hp) 104.dp else 158.dp
                Column(Modifier.background(Color.White.copy(alpha = .08f + .2f * terang), RoundedCornerShape(26.dp)).clickable(remember { MutableInteractionSource() }, null) { atur(i, !nyala[i]) }.semantics { contentDescription = "${ALAT[i].second}: ${Isi.hewan(pemain[i]).nama}" + if (ya) ", main" else "" }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(d)) { Lukisan("hewan_${pemain[i]}", Modifier.fillMaxSize().graphicsLayer { tik.longValue; val q = campur?.ketukan ?: 0f; val p = if (ya) abs(sin(q * PI.toFloat() * if (i == 3 || i == 6) 1f else .5f * 2)) else 0f; transformOrigin = TransformOrigin(.5f, 1f); translationY = -p * size.height * .1f; scaleY = 1 + p * .06f; rotationZ = if (ya) sin(q * PI.toFloat() + i) * 6 else 0f; alpha = .45f + .55f * terang })
                        if (ya) Canvas(Modifier.fillMaxSize()) { val t = tik.longValue / 1e9f; for (n in 0..1) { val f = (t * .6f + n * .5f + i * .13f) % 1f; val x = size.width * (.78f + .12f * sin(t * 3 + n * 2)); val y = size.height * (.5f - f * .5f); val r = size.width * .045f; val w = listOf(Warna.Kuning, Color(0xFFF27FA5), Color(0xFF8FCBB4))[(i + n) % 3]; drawOval(w, Offset(x - r * 1.2f, y - r), Size(r * 2.4f, r * 1.8f), alpha = 1 - f); drawLine(w, Offset(x + r, y), Offset(x + r, y - r * 4.4f), r * .5f, StrokeCap.Round, alpha = 1 - f) } } }
                    Teks(ALAT[i].second, 18, tebal = true, warna = Color.White) } } } }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Tombol("Kejutan", { val m = List(ALAT.size) { Random.nextFloat() < .5f }; m.forEachIndexed { i, x -> atur(i, x) }; if (m.none { it }) atur(0, true) }, warna = Warna.Kuning, tepi = Warna.KuningTepi, tinta = Warna.Gelap); if (nyala.any { it }) Tombol("Diam", { nyala.indices.forEach { atur(it, false) } }, warna = Color.White); Tombol("Selesai", { s.diam(); lanjut() }, utama = true) }
        } } }
