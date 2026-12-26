package id.ayoberteman

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * Permainan cepat. Semuanya dimainkan lewat gambar dan suara, jadi anak yang belum lancar membaca tetap bisa.
 * Tidak ada yang salah total: jawaban yang belum pas selalu boleh dicoba lagi, dan tidak ada batas waktu.
 */

private val WARNA_BALON = listOf(0xFFE5533D, 0xFF3E7CB8, 0xFF3E9B63, 0xFFE0A526, 0xFF8A4F9C, 0xFFE77FA0, 0xFF2F96A8).map { Color(it) }
fun kataRasa(id: String) = Isi.perasaan.first { it.first == id }.second.lowercase()

/** Pecahan kertas warna yang jatuh sebentar. Dipakai waktu menang dan waktu kotak kejutan terbuka. */
@Composable
fun Kertas(modifier: Modifier = Modifier, banyak: Int = 70) {
    val t = remember { Animatable(0f) }; LaunchedEffect(Unit) { t.animateTo(1f, tween(2600, easing = LinearEasing)) }
    val butir = remember { List(banyak) { floatArrayOf(Random.nextFloat(), Random.nextFloat() * .5f, .5f + Random.nextFloat() * .8f, Random.nextFloat() * 360, (Random.nextInt(WARNA_BALON.size)).toFloat(), Random.nextFloat() - .5f) } }
    if (t.value < 1f) Canvas(modifier.fillMaxSize()) { butir.forEach { (x, tunda, laju, sudut, warna, geser) -> val u = ((t.value * 1.5f - tunda) * laju).coerceAtLeast(0f); if (u > 0) { val o = Offset(size.width * (x + geser * .12f * sin(u * 7)), size.height * (u * 1.15f - .06f)); val l = 11.dp.toPx()
        drawContext.canvas.save(); drawContext.transform.rotate(sudut + u * 540, o); drawRoundRect(WARNA_BALON[warna.toInt()], Offset(o.x - l / 2, o.y - l * .3f), Size(l, l * .6f), CornerRadius(3f), alpha = (1.4f - t.value * 1.4f).coerceIn(0f, 1f)); drawContext.canvas.restore() } } }
}
private operator fun FloatArray.component6() = this[5]

/* ---------- ikuti gerakan ---------- */
@Composable
fun MainGerak(daftar: List<Pair<String, String>>, bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; var r by remember { mutableIntStateOf(0) }; val habis = r >= daftar.size; val (id, teks) = daftar[minOf(r, daftar.lastIndex)]
    LaunchedEffect(r) { if (r == 0) s.ucap("Ayo gerak! Ikuti Kak Lia, ya.", teks) else if (habis) s.ucap("Seru! Badanmu jadi segar.") else s.ucap(teks) }
    val putaran = rememberInfiniteTransition(label = "gerak"); val u by putaran.animateFloat(0f, 1f, infiniteRepeatable(tween(when (id) { "putar" -> 1700; "tepuk" -> 480; "kepiting", "renang" -> 2400; "kaki", "besar", "senyum" -> 1800; else -> 1000 }, easing = LinearEasing)), label = "gerak")
    val g = Modifier.graphicsLayer {
        val x = sin(u * 2 * PI.toFloat()); val naik = abs(sin(u * PI.toFloat())); val j = size.height
        if (!habis) when (id) {
            "lompat", "tos" -> { translationY = -naik * j * .2f; scaleY = 1 - (1 - naik) * .04f }
            "lambai" -> rotationZ = x * 5; "putar" -> { rotationY = u * 360; cameraDistance = 16 * density }; "goyang" -> { rotationZ = x * 9; translationX = x * j * .05f }
            "kepiting" -> { translationX = x * j * .24f; translationY = -abs(sin(u * 8 * PI.toFloat())) * j * .02f }; "terbang" -> { translationY = -(.5f + x / 2) * j * .16f; rotationZ = cos(u * 2 * PI.toFloat()) * 6 }
            "renang" -> { translationX = x * j * .16f; rotationZ = 8 + x * 6; translationY = -abs(x) * j * .03f }; "tepuk" -> { scaleX = 1 + naik * .05f; scaleY = 1 - naik * .03f }
            "senyum", "besar" -> { scaleX = 1 + naik * .09f; scaleY = 1 + naik * .07f }; "kaki" -> { rotationZ = -5 + x * 2.5f }
        } else translationY = -naik * j * .08f
    }
    Box(Modifier.fillMaxSize()) {
        Buku("lapangan", Gambar.anak("lia"), tokohGerak = g) {
            if (habis) { Teks("Seru!", 44, tebal = true); Teks("Badanmu jadi segar.", 24); Tombol("Lanjut", lanjut, utama = true) }
            else { Teks("${r + 1} dari ${daftar.size}", 20); Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { TombolSuara("Dengar") { s.ucap(teks) }; Teks(teks, 38, Modifier.weight(1f), tebal = true) }
                Tombol("Sudah!", { bintang(); s.nada(Suara.BENAR); r++ }, Modifier.fillMaxWidth(), utama = true, ukuran = 28, tinggi = 84.dp) }
        }
        if (habis) Kertas()
    }
}

/* ---------- pecahkan balon ---------- */
private class Balonan(val orang: String, val rasa: String, val lajur: Int, val mulai: Float, val laju: Float, val warna: Color) { var berhenti by mutableStateOf<Float?>(null); var goyang by mutableIntStateOf(0) }
@Composable
fun MainBalon(rasa: List<String>, bintang: () -> Unit, lanjut: () -> Unit) { var r by remember { mutableIntStateOf(0) }; key(r) { SatuBalon(rasa[r], r, rasa.size, bintang) { if (r + 1 < rasa.size) r++ else lanjut() } } }
@Composable
private fun SatuBalon(rasa: String, ke: Int, dari: Int, bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; val hp = LokalUkuran.current == Ukuran.HP; val kalimat = "Pecahkan balon yang mukanya ${kataRasa(rasa)}!"; val lajurnya = if (hp) 4 else 7
    val balon = remember { val lain = Isi.perasaan.map { it.first } - rasa; val orang = Isi.teman.keys.shuffled(); val isi = (List(3) { rasa } + List(4) { lain[it % lain.size] }).shuffled(); val letak = (0 until 7).map { it % lajurnya }.shuffled()
        isi.mapIndexed { i, x -> Balonan(orang[i], x, letak[i], i / 7f, .075f + Random.nextFloat() * .012f, WARNA_BALON[i]) } }
    val waktu = remember { mutableFloatStateOf(0f) }; LaunchedEffect(Unit) { var lalu = 0L; while (true) withFrameNanos { t -> if (lalu != 0L) waktu.floatValue += minOf((t - lalu) / 1e9f, .1f); lalu = t } }
    val pecah = balon.count { it.berhenti != null }; val habis = pecah == 3; var tampil by remember { mutableStateOf(false) }
    UcapSaatMuncul(Unit, kalimat); LaunchedEffect(habis) { if (habis) { delay(500); s.nada(Suara.MENANG); s.ucap("Pop! Semua balonnya pecah."); tampil = true } }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) { val lebar = maxWidth; val tinggi = maxHeight; val d = min(lebar / (if (hp) 3.6f else 6.4f), tinggi / 3.4f)
        Tempat("pantai", Modifier.fillMaxSize(), Alignment.Center)
        balon.forEach { b -> Balon(b, d, lebar, tinggi, lajurnya, { waktu.floatValue }) { if (b.berhenti == null) { if (b.rasa == rasa) { b.berhenti = waktu.floatValue; bintang(); s.nada(Suara.BENAR) } else { b.goyang++; s.nada(Suara.LEMBUT); s.ucap("Bukan yang itu. Lihat mukanya baik-baik.") } } } }
        Row(Modifier.align(Alignment.TopCenter).padding(16.dp).background(Color.White, RoundedCornerShape(24.dp)).padding(16.dp, 10.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { TombolSuara("Dengar") { s.ucap(kalimat) }; Teks("Mukanya ${kataRasa(rasa)}", if (hp) 25 else 30, tebal = true, warna = Warna.Gelap); Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(3) { Ikon("star", if (hp) 24.dp else 34.dp, if (it < pecah) null else Color(0xFFD2E0E3)) } } }
        if (tampil) { Kertas(); Column(Modifier.align(Alignment.Center).background(Color.White, RoundedCornerShape(28.dp)).padding(36.dp, 26.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) { Teks("Pop! Semua pecah.", 36, tebal = true, warna = Warna.Gelap); Tombol(if (ke + 1 < dari) "Berikutnya" else "Lanjut", lanjut, utama = true) } }
    }
}
@Composable
private fun Balon(b: Balonan, d: Dp, lebar: Dp, tinggi: Dp, lajur: Int, waktu: () -> Float, sentuh: () -> Unit) {
    val ledak by animateFloatAsState(if (b.berhenti != null) 1f else 0f, tween(420), label = "ledak"); if (ledak >= 1f) return
    val goyang = remember { Animatable(0f) }; LaunchedEffect(b.goyang) { if (b.goyang > 0) for (g in listOf(-14f, 12f, -7f, 0f)) goyang.animateTo(g, tween(90)) }
    Box(Modifier.offset { val t = b.berhenti ?: waktu(); val u = (b.mulai + b.laju * t).mod(1f); val x = (lebar - d) * (b.lajur / (lajur - 1f)); IntOffset((x.toPx() + sin(t * 1.3f + b.mulai * 9) * d.toPx() * .07f).roundToInt(), ((tinggi + d * 1.7f).toPx() * (1 - u) - (d * 1.5f).toPx()).roundToInt()) }
        .size(d, d * 1.45f).graphicsLayer { rotationZ = goyang.value }
        .semantics { contentDescription = "Balon ${Isi.teman[b.orang]} ${kataRasa(b.rasa)}"; onClick { sentuh(); true } }
        // Dihitung begitu jari menyentuh, karena balonnya terus bergerak.
        .pointerInput(Unit) { detectTapGestures(onPress = { sentuh() }) }) {
        if (ledak > 0f) Canvas(Modifier.size(d)) { for (i in 0 until 12) { val a = i * PI.toFloat() / 6; val q = size.minDimension * (.25f + ledak * .5f); drawCircle(b.warna, 9.dp.toPx() * (1 - ledak), Offset(center.x + cos(a) * q, center.y + sin(a) * q)) } }
        else { Canvas(Modifier.fillMaxSize()) { val w = size.width; val p = Path().apply { moveTo(w / 2, w * 1.12f); cubicTo(w * .36f, w * 1.2f, w * .66f, w * 1.3f, w / 2, size.height) }; drawPath(p, Warna.Gelap, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)); drawOval(b.warna, Offset(w * .02f, 0f), Size(w * .96f, w * 1.08f)); drawPath(Path().apply { moveTo(w * .44f, w * 1.06f); lineTo(w * .56f, w * 1.06f); lineTo(w * .62f, w * 1.16f); lineTo(w * .38f, w * 1.16f); close() }, b.warna) }
            Box(Modifier.padding(top = d * .13f).align(Alignment.TopCenter).size(d * .76f).clip(CircleShape).background(Color.White)) { Lukisan(Gambar.anak(b.orang, b.rasa), Modifier.fillMaxSize().scale(1.12f), ContentScale.Crop, Alignment.TopCenter) } }
    }
}

/* ---------- kartu kembar ---------- */
@Composable
fun MainKartu(pasang: List<Pair<String, String>>, bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; val kartu = remember { (pasang + pasang).shuffled() }; val buka = remember { mutableStateListOf<Int>() }; val ketemu = remember { mutableStateListOf<Int>() }; val lingkup = rememberCoroutineScope(); val habis = ketemu.size == kartu.size
    UcapSaatMuncul(Unit, "Cari dua kartu yang sama."); LaunchedEffect(habis) { if (habis) { delay(2600); s.ucap("Semua pasangannya ketemu!") } }
    fun ketuk(i: Int) { if (i in buka || i in ketemu || buka.size >= 2) return; buka += i; s.nada(Suara.KETUK); if (buka.size == 2) { val (a, b) = buka; val sama = kartu[a] == kartu[b]
        lingkup.launch { if (sama) { delay(420); ketemu += listOf(a, b); buka.clear(); bintang(); s.nada(if (ketemu.size == kartu.size) Suara.MENANG else Suara.BENAR); s.ucap("Betul! ${Isi.teman[kartu[a].first]} lagi ${kataRasa(kartu[a].second)}.") } else { delay(1100); buka.clear() } } } }
    Box(Modifier.fillMaxSize().background(w.langit)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars).padding(20.dp, 14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Row(Modifier.heightIn(min = 70.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { if (habis) { Teks("Semua ketemu!", 34, tebal = true); Tombol("Lanjut", lanjut, utama = true) } else { TombolSuara("Dengar") { s.ucap("Cari dua kartu yang sama.") }; Teks("Cari dua yang sama", 32, tebal = true) } }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { val kolom = if (maxWidth > maxHeight) kartu.size / 2 else 2; val baris = kartu.size / kolom; val sela = 14.dp; val l = min((maxWidth - sela * (kolom - 1)) / kolom, (maxHeight - sela * (baris - 1)) / baris * .82f)
                Column(verticalArrangement = Arrangement.spacedBy(sela)) { kartu.indices.chunked(kolom).forEach { b -> Row(horizontalArrangement = Arrangement.spacedBy(sela)) { b.forEach { i -> SatuKartu(kartu[i], i in buka || i in ketemu, i in ketemu, Modifier.size(l, l / .82f), i) { ketuk(i) } } } } } }
        }
        if (habis) Kertas()
    }
}
@Composable
private fun SatuKartu(isi: Pair<String, String>, buka: Boolean, ketemu: Boolean, modifier: Modifier, ke: Int, tekan: () -> Unit) {
    val putar by animateFloatAsState(if (buka) 180f else 0f, tween(360, easing = FastOutSlowInEasing), label = "kartu"); val besar by animateFloatAsState(if (ketemu) 1f else .96f, spring(dampingRatio = .4f, stiffness = 260f), label = "ketemu"); val depan = putar > 90
    Box(modifier.graphicsLayer { rotationY = putar; cameraDistance = 14 * density; scaleX = besar; scaleY = besar }.semantics { contentDescription = "Kartu ${ke + 1}" + if (buka) ", ${Isi.teman[isi.first]} ${kataRasa(isi.second)}" else ""; onClick { tekan(); true } }.pointerInput(isi) { detectTapGestures(onPress = { tekan() }) }.background(if (ketemu) Warna.Kuning else Color.White, RoundedCornerShape(22.dp)).padding(9.dp), Alignment.Center) {
        if (depan) Column(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }, horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Color(0xFFCFE8EE))) { Lukisan(Gambar.anak(isi.first, isi.second), Modifier.fillMaxSize(), ContentScale.Crop, Alignment.TopCenter) }; Teks(Isi.perasaan.first { it.first == isi.second }.second, 22, tebal = true, warna = Warna.Gelap) }
        else Box(Modifier.fillMaxSize().background(Color(0xFF1F7F95), RoundedCornerShape(15.dp)), Alignment.Center) { Ikon("star", 64.dp, null) }
    }
}

/* ---------- siapa ini ---------- */
@Composable
fun MainBayangan(orang: List<String>, bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; var r by remember { mutableIntStateOf(0) }
    key(r) { val siapa = orang[r]; val nama = Isi.teman.getValue(siapa); val pilihan = remember { (listOf(siapa) + (Isi.teman.keys - siapa).shuffled().take(2)).shuffled() }; val salah = remember { mutableStateListOf<String>() }; var benar by remember { mutableStateOf(false) }
        val muncul = remember { Animatable(.9f) }; LaunchedEffect(benar) { if (benar) { muncul.snapTo(.86f); muncul.animateTo(1f, spring(dampingRatio = .35f, stiffness = 220f)) } }
        UcapSaatMuncul(Unit, "Siapa ini, ya?")
        Buku("taman", Gambar.anak(siapa), siluet = !benar, tokohGerak = Modifier.graphicsLayer { scaleX = muncul.value; scaleY = muncul.value }) {
            Teks("${r + 1} dari ${orang.size}", 20); Teks(if (benar) "Itu $nama!" else "Siapa ini, ya?", 40, tebal = true)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) { pilihan.forEach { id -> val ok = benar && id == siapa
                Timbul({ if (!benar) { if (id == siapa) { benar = true; bintang(); s.nada(Suara.BENAR); s.ucap("Itu $nama!") } else { if (id !in salah) salah += id; s.nada(Suara.LEMBUT); s.ucap("Coba lihat rambutnya.") } } }, Modifier.weight(1f).alpha(if (id in salah) .4f else 1f), if (ok) w.daunTipis else w.tipis, sudut = 18.dp, rata = ok || id in salah) {
                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { Lukisan("wajah_${id}_happy", Modifier.fillMaxWidth().aspectRatio(1f)); Teks(Isi.teman.getValue(id), 24, tebal = true, warna = if (ok) w.daun else w.tinta) } } } }
            if (benar) Tombol(if (r < orang.lastIndex) "Berikutnya" else "Lanjut", { if (r < orang.lastIndex) { s.nada(Suara.KETUK); r++ } else lanjut() }, utama = true)
        }
    }
}

/* ---------- menara gantian ---------- */
private const val BALOK = 8
/** Menara dibangun bergantian. Yang dilatih justru bagian menunggunya. */
@Composable
fun MainGiliran(teman: String, bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; val nama = Isi.teman.getValue(teman); var n by remember { mutableIntStateOf(0) }; val habis = n >= BALOK; val giliranku = n % 2 == 0 && !habis; val geser = remember { List(BALOK) { Random.nextFloat() - .5f } }; val goyang = remember { Animatable(0f) }; val lingkup = rememberCoroutineScope()
    LaunchedEffect(n) { if (n == 0) s.ucap("Kita bangun menara bareng, yuk. Gantian, ya.", "Giliranmu!") else if (habis) { bintang(); s.nada(Suara.MENANG); s.ucap("Menaranya jadi! Kamu sabar menunggu giliran.") } else if (n % 2 == 1) { delay(350); s.ucap("Giliran $nama."); delay(1500L + Random.nextInt(1500)); s.nada(Suara.KETUK); n++ } else s.ucap("Giliranmu!") }
    Box(Modifier.fillMaxSize()) {
        Buku("taman", Gambar.anak(teman, if (habis || !giliranku) "happy" else ""), tokohGerak = Modifier.graphicsLayer { translationX = -size.width * .3f }, depan = {
            BoxWithConstraints(Modifier.fillMaxSize().padding(bottom = 16.dp)) { val t = min(maxHeight / 11.5f, 46.dp)
                Box(Modifier.align(Alignment.BottomEnd).padding(end = maxWidth * .07f).width(maxWidth * .46f).fillMaxHeight()) { for (i in 0 until n) key(i) { Balok(i, t, geser[i]) }
                    if (habis) Canvas(Modifier.align(Alignment.BottomCenter).offset(y = -t * BALOK).size(70.dp, 64.dp)) { drawLine(Warna.Kayu, Offset(size.width / 2, size.height), Offset(size.width / 2, 0f), 6.dp.toPx(), StrokeCap.Round); drawPath(Path().apply { moveTo(size.width / 2, 0f); lineTo(size.width, size.height * .24f); lineTo(size.width / 2, size.height * .48f); close() }, Warna.Merah) } } }
        }) {
            Teks(if (habis) "Menaranya jadi!" else if (giliranku) "Giliranmu!" else "Giliran $nama", 44, tebal = true, warna = if (giliranku) Warna.Merah else w.tinta); Teks(if (habis) "Kamu sabar menunggu giliran." else "${n / 2 + if (giliranku) 0 else 1} balok darimu, ${n / 2} balok dari $nama", 22)
            if (habis) Tombol("Lanjut", lanjut, utama = true) else Tombol(if (giliranku) "Taruh balok" else "Tunggu, ya", { if (giliranku) { bintang(); s.nada(Suara.KETUK); n++ } else { s.nada(Suara.LEMBUT); s.ucap("Tunggu sebentar, ya. Sekarang giliran temanmu."); lingkup.launch { for (g in listOf(-7f, 6f, -4f, 0f)) goyang.animateTo(g, tween(80)) } } }, Modifier.fillMaxWidth().offset(x = goyang.value.dp), utama = giliranku, ukuran = 28, tinggi = 84.dp)
        }
        if (habis) Kertas()
    }
}
@Composable
private fun BoxScope.Balok(i: Int, t: Dp, geser: Float) { val jatuh = remember { Animatable(-1f) }; LaunchedEffect(Unit) { jatuh.animateTo(0f, spring(dampingRatio = .52f, stiffness = 170f)) }; val warna = WARNA_BALON[i % 5]
    Box(Modifier.align(Alignment.BottomCenter).offset(x = 22.dp * geser, y = -t * i).offset { IntOffset(0, (jatuh.value * 520.dp.toPx()).roundToInt()) }.fillMaxWidth(1f - i * .065f).height(t).background(warna, RoundedCornerShape(7.dp)).drawBehind { drawRoundRect(Color.Black, Offset(0f, size.height * .76f), Size(size.width, size.height * .24f), CornerRadius(7.dp.toPx()), alpha = .13f) }) }

/* ---------- bantu teman ---------- */
@Composable
fun MainBantu(isi: List<Bantuan>, bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; var r by remember { mutableIntStateOf(0) }
    key(r) { val x = isi[r]; val nama = Isi.teman.getValue(x.teman); val pilihan = remember { (x.lain + x.benda).shuffled() }; val salah = remember { mutableStateListOf<String>() }; var benar by remember { mutableStateOf(false) }; val tanya = "Bantu temanmu, yuk. Kasih apa, ya?"; val beri = remember { Animatable(0f) }
        LaunchedEffect(benar) { if (benar) beri.animateTo(1f, spring(dampingRatio = .5f, stiffness = 180f)) }; UcapSaatMuncul(Unit, x.keadaan, tanya)
        Buku(if (r % 2 == 0) "taman" else "kelas", Gambar.anak(x.teman, if (benar) "happy" else "sad"), ucapan = if (benar) nama to "Terima kasih!" else null, naik = benar, depan = { if (benar) Lukisan("benda_${x.benda}", Modifier.align(Alignment.BottomEnd).padding(24.dp).fillMaxHeight(.34f).aspectRatio(1f).graphicsLayer { scaleX = beri.value; scaleY = beri.value; rotationZ = (1 - beri.value) * 40 }) }) {
            Teks("${r + 1} dari ${isi.size}", 20); Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { TombolSuara("Dengar") { s.ucap(x.keadaan, tanya) }; Teks(x.keadaan, 32, Modifier.weight(1f), tebal = true) }
            if (!benar) Teks("Kasih apa, ya?", 24)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) { pilihan.forEach { b -> val ok = benar && b == x.benda
                Timbul({ if (!benar) { if (b == x.benda) { benar = true; bintang(); s.nada(Suara.BENAR); s.ucap("Terima kasih! Kamu baik sekali.") } else { if (b !in salah) salah += b; s.nada(Suara.LEMBUT); s.ucap("Hmm, itu belum pas. Coba yang lain.") } } }, Modifier.weight(1f).aspectRatio(1f).alpha(if (b in salah || benar && !ok) .35f else 1f), if (ok) w.daunTipis else w.tipis, sudut = 18.dp, rata = benar || b in salah, ket = "Kasih $b") { Lukisan("benda_$b", Modifier.fillMaxSize().padding(14.dp)) } } }
            if (benar) { Teks("Kamu baik sekali.", 26, tebal = true, warna = w.daun); Tombol(if (r < isi.lastIndex) "Berikutnya" else "Lanjut", { if (r < isi.lastIndex) { s.nada(Suara.KETUK); r++ } else lanjut() }, utama = true) }
        }
    }
}
