package id.ayoberteman

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/* Ukuran pulau dihitung dalam satuan gambar: tingginya 1000, lebarnya 4200. */
private const val LEBAR_PULAU = 4200f
private const val PETAK = 4

/** Tempat di pulau. Yang isinya satu langsung dibuka, yang isinya banyak menampilkan pilihan dulu, paling banyak enam supaya tidak perlu digeser. */
private class Lokasi(val id: String, val nama: String, val x: Float, val y: Float, val skala: Float, val l: Float, val t: Float, val isi: List<String> = emptyList())
private val LOKASI = listOf(
    Lokasi("dermaga", "Peta", 290f, 560f, .8f, 560f, 330f), Lokasi("pantai", "Pantaiku", 930f, 560f, .72f, 420f, 340f), Lokasi("sekolah", "Sekolah", 1330f, 398f, .88f, 620f, 470f),
    Lokasi("warung", "Warung makan", 2050f, 446f, .82f, 470f, 430f, listOf("mukbang", "jualan", "gambar", "hitung", "balapan")), Lokasi("layar", "Layar tancap", 2500f, 452f, .84f, 520f, 430f, listOf("video", "konser", "gerak")),
    Lokasi("pohon", "Rumah pohon", 2985f, 300f, .9f, 460f, 560f, listOf("tebak", "fakta", "bayangan")), Lokasi("taman", "Taman bermain", 3400f, 432f, .86f, 560f, 430f, listOf("lari", "berdua", "balon", "kartu", "giliran", "bantu")),
    Lokasi("tenda", "Tenda cerita", 3870f, 464f, .78f, 500f, 410f, listOf("lib", "feel", "kind", "build", "draw", "breath")),
)
val NAMA_MAIN = (Rencana.permainan + listOf("lib" to "Cerita", "feel" to "Tebak perasaan", "kind" to "Ramah atau nggak", "build" to "Susun kalimat", "draw" to "Gambar buat teman", "breath" to "Napas tenang")).toMap()

/** Tempat tinggal tiap hewan: tengah bawah gambarnya, ukurannya, dan cara geraknya. j jalan, r renang, t terbang, d diam. */
private class Rumah(val x: Float, val y: Float, val ukuran: Float, val gerak: Char)
private val RUMAH = mapOf(
    "lumba" to Rumah(130f, 540f, 170f, 'r'), "hiupaus" to Rumah(560f, 560f, 190f, 'r'), "pari" to Rumah(90f, 700f, 140f, 'r'), "uburubur" to Rumah(250f, 640f, 90f, 't'), "cumi" to Rumah(345f, 560f, 90f, 'r'),
    "gurita" to Rumah(90f, 850f, 120f, 'd'), "kudalaut" to Rumah(215f, 820f, 85f, 't'), "ikanbadut" to Rumah(320f, 860f, 95f, 'r'), "penyu" to Rumah(450f, 985f, 135f, 'j'), "kepiting" to Rumah(640f, 985f, 130f, 'j'),
    "pinguin" to Rumah(820f, 960f, 130f, 'j'), "buaya" to Rumah(1010f, 990f, 180f, 'j'), "komodo" to Rumah(1240f, 985f, 180f, 'j'), "kucing" to Rumah(1480f, 960f, 110f, 'd'), "bebek" to Rumah(1650f, 990f, 105f, 'j'),
    "gajah" to Rumah(2190f, 990f, 200f, 'j'), "kambing" to Rumah(2060f, 985f, 115f, 'd'), "harimau" to Rumah(2400f, 985f, 170f, 'j'), "katak" to Rumah(2535f, 900f, 90f, 'd'), "badak" to Rumah(2670f, 990f, 190f, 'j'),
    "ular" to Rumah(2830f, 905f, 110f, 'd'), "jerapah" to Rumah(2925f, 870f, 250f, 'd'), "kelelawar" to Rumah(2920f, 330f, 100f, 't'), "rangkong" to Rumah(3390f, 470f, 110f, 'd'), "orangutan" to Rumah(3090f, 985f, 170f, 'd'),
    "semut" to Rumah(3230f, 900f, 80f, 'j'), "beruang" to Rumah(3390f, 990f, 170f, 'd'), "labalaba" to Rumah(3560f, 570f, 75f, 't'), "lebah" to Rumah(3720f, 850f, 80f, 't'), "burunghantu" to Rumah(4115f, 430f, 95f, 'd'),
)

@Composable
fun LayarBeranda(jejak: JejakPulau, mulaiHari: (Int) -> Unit, mulaiBebas: (String, List<Babak>, Layar) -> Unit, pustaka: () -> Unit, album: () -> Unit, pantai: () -> Unit, peta: () -> Unit, kelas: () -> Unit, orangTua: () -> Unit, rumah: () -> Unit) {
    val k = LokalKemajuan.current; val s = LokalSuara.current; val u = LokalUkuran.current; val gulir = jejak.gulir
    var pilih by remember { mutableStateOf<Lokasi?>(null) }; var semua by remember { mutableStateOf(false) }; var sapa by remember { mutableStateOf<Hewan?>(null) }; val tamu = k.tamu; var temui by remember { mutableStateOf(false) }; val lingkup = rememberCoroutineScope()
    val waktu = remember { mutableFloatStateOf(0f) }; LaunchedEffect(Unit) { val awal = withFrameNanos { it }; while (true) withFrameNanos { waktu.floatValue = (it - awal) / 1e9f } }
    val n = k.hariBerikut; val h = minOf(n, Isi.jumlahHari - 1)
    fun main(id: String) { val nama = NAMA_MAIN.getValue(id)
        when (id) {
            "lib" -> pustaka()
            "feel" -> mulaiBebas(nama, listOf(Babak.Tebak(6)), Layar.Beranda)
            "kind" -> mulaiBebas(nama, listOf(Babak.Ramah(Rencana.ucapanSampai(h).shuffled().take(8))), Layar.Beranda)
            "build" -> mulaiBebas(nama, listOf(Babak.Susun(Rencana.susunSampai(h).shuffled().take(3))), Layar.Beranda)
            "draw" -> mulaiBebas(nama, listOf(Babak.Menggambar), Layar.Beranda)
            "breath" -> mulaiBebas(nama, listOf(Babak.Napas(5)), Layar.Beranda)
            else -> mulaiBebas(nama, listOf(Rencana.main(id, h, k.kelasPakai)), Layar.Beranda)
        } }
    fun mainLagi() = main(if (k.kaliMukbang <= k.lintasan) "mukbang" else "lari")
    fun hariIni() { if (n < Isi.jumlahHari && k.terbuka(n)) mulaiHari(n) else if (n >= Isi.jumlahHari) peta() else mainLagi() }
    LaunchedEffect(sapa) { if (sapa != null) { delay(15000); sapa = null } }

    BoxWithConstraints(Modifier.fillMaxSize().background(RUMPUT).windowInsetsPadding(WindowInsets.navigationBars).background(LANGIT).clipToBounds()) {
        // Tablet tegak: mainan di rak bawah. Tablet mendatar: di panel kiri, supaya pulaunya tetap setinggi layar.
        // Pulau selalu berhenti di tepi rak atau panel, jadi tidak ada tempat yang tertutup.
        val rak = if (u == Ukuran.TEGAK) 172.dp else 0.dp; val panel = if (u == Ukuran.LEBAR) PANEL else 0.dp
        val tinggi = when (u) { Ukuran.LEBAR -> maxHeight; Ukuran.TEGAK -> min(maxHeight - rak, maxWidth * 1.15f); Ukuran.HP -> min(maxHeight * .68f, maxWidth * 1.5f) }
        val sat = tinggi / 1000f; val kepadatan = LocalDensity.current; val layar = maxWidth - panel
        val tuju = with(kepadatan) { ((1790f * sat.value).dp - layar * .5f).roundToPx() }
        // Pertama dibuka, pulaunya diperlihatkan dulu, lalu berhenti di sekolah.
        LaunchedEffect(gulir.maxValue) { if (gulir.maxValue in 1 until Int.MAX_VALUE && !jejak.diatur) { jejak.diatur = true; if (Kunjungan.sudah) { gulir.scrollTo(tuju.coerceIn(0, gulir.maxValue)); return@LaunchedEffect }; Kunjungan.sudah = true; gulir.scrollTo((tuju + with(kepadatan) { (900f * sat.value).dp.roundToPx() }).coerceAtMost(gulir.maxValue)); if (n == 0) s.ucap("Ini pulaumu. Ketuk hewannya, yuk!"); gulir.animateScrollTo(tuju, tween(2200, easing = FastOutSlowInEasing)) } }
        // Hewan yang baru didapat langsung didatangi, supaya kelihatan dia sekarang tinggal di pulau.
        LaunchedEffect(gulir.maxValue) { if (gulir.maxValue !in 1 until Int.MAX_VALUE) return@LaunchedEffect; val punya = k.kartuHewan.toSet(); val baru = jejak.dilihat?.let { (punya - it).firstOrNull() }; val r = baru?.let { RUMAH[it.drop(2)] } ?: run { jejak.dilihat = punya; return@LaunchedEffect }
            // Hewan baru baru dianggap sudah dilihat sesudah disapa, supaya kalau gerakannya terputus, sapaannya diulang.
            sapa = Isi.hewan(baru.drop(2)); s.nada(Suara.BENAR); jejak.dilihat = punya
            delay(300); gulir.animateScrollTo(with(kepadatan) { ((r.x * sat.value).dp - layar * .5f).roundToPx() }.coerceIn(0, gulir.maxValue), tween(1500, easing = FastOutSlowInEasing)) }
        Box(Modifier.align(Alignment.BottomStart).padding(start = panel, bottom = rak).fillMaxWidth().height(tinggi)) {
            Jauh(tinggi, layar, gulir, waktu)
            Box(Modifier.fillMaxSize().horizontalScroll(gulir)) { Box(Modifier.size((LEBAR_PULAU * sat.value).dp, tinggi)) {
                Tanah(); val m = Isi.minggu[minOf(n / 5, Isi.minggu.lastIndex)]; val salam = "Halo! Aku ${Isi.teman[m.teman]}. Yuk, main!"
                LOKASI.forEach { x -> TempatPulau(x, sat) { sapa = null; s.nada(Suara.KETUK)
                    when (x.id) { "dermaga" -> peta(); "pantai" -> pantai(); "sekolah" -> hariIni(); else -> if (x.isi.size == 1) main(x.isi[0]) else pilih = x } } }
                Box(Modifier.offset((1916 * sat.value).dp - (330 * .4f * sat.value).dp, (520 * sat.value).dp).height((330 * sat.value).dp).clickable(remember { MutableInteractionSource() }, null) { if (s.ada(salam)) s.ucap(salam) else hariIni() }) { Tokoh(m.teman, "happy", bicara = s.kalimat == salam) }
                Papan(m.skill, sat) { s.nada(Suara.KETUK); hariIni() }
                if (tamu != null) TamuPulau(tamu, TEMPAT_TAMU[k.tamuNomor % TEMPAT_TAMU.size], sat, waktu) { sapa = null; temui = true; s.nada(Suara.KETUK); s.ucap(tamu.ajakan) }
                val punya = k.kartuHewan.map { it.drop(2) }.toSet()
                Isi.hewan.forEach { hw -> RUMAH[hw.id]?.let { r -> HewanPulau(hw, r, hw.id in punya, sat, waktu) { s.nada(Suara.KETUK); temui = false; sapa = hw; if (hw.id in punya) s.ucap(hw.fakta) else s.ucap("Siapa aku?", hw.petunjuk.first()) } } }
            } }
            Cahaya(waktu)
        }
        fun cariTamu() { s.nada(Suara.KETUK); s.ucap(ADA_TAMU); lingkup.launch { gulir.animateScrollTo(with(kepadatan) { ((TEMPAT_TAMU[k.tamuNomor % TEMPAT_TAMU.size] * sat.value).dp - layar * .5f).roundToPx() }.coerceIn(0, gulir.maxValue), tween(1500, easing = FastOutSlowInEasing)) } }
        Kepala(album, kelas, orangTua)
        if (tamu != null && u != Ukuran.HP && sapa == null) PilTamu(tamu, Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.statusBars).padding(top = 88.dp, end = 24.dp), ::cariTamu)
        if (u == Ukuran.HP) { KartuHariIni(Modifier.align(Alignment.TopCenter), tamu, ::cariTamu, ::main, ::hariIni, { s.nada(Suara.KETUK); rumah() }) { s.nada(Suara.KETUK); semua = true }
 }
        else if (u == Ukuran.TEGAK) Rak(rak, ::hariIni, { s.nada(Suara.KETUK); main(it) }, { s.nada(Suara.KETUK); semua = true }) { s.nada(Suara.KETUK); rumah() }
        else PanelMain(::hariIni, { s.nada(Suara.KETUK); main(it) }, { s.nada(Suara.KETUK); semua = true }) { s.nada(Suara.KETUK); rumah() }
        if (u != Ukuran.HP) { Geser(gulir, false, layar, panel); Geser(gulir, true, layar) }
        AnimatedVisibility(sapa != null, Modifier.align(if (u == Ukuran.LEBAR) Alignment.TopEnd else Alignment.BottomCenter), enter = scaleIn(spring(dampingRatio = .6f, stiffness = 300f), .7f) + fadeIn(), exit = scaleOut(targetScale = .8f) + fadeOut()) { var akhir by remember { mutableStateOf(sapa) }; if (sapa != null) akhir = sapa; akhir?.let { x -> SapaHewan(x, x.id in k.kartuHewan.map { it.drop(2) }) { sapa = null; s.diam() } } }
    }
    if (temui && tamu != null) SapaTamu(tamu, { temui = false; s.diam() }) { temui = false; s.nada(Suara.KETUK); mulaiBebas("Tamu hari ini", Rencana.bertamu(tamu, h, k.kelasPakai), Layar.Beranda) }
    pilih?.let { x -> PilihMain(x, { pilih = null }) { id -> pilih = null; s.nada(Suara.KETUK); main(id) } }
    if (semua) SemuaMain({ semua = false }) { id -> semua = false; s.nada(Suara.KETUK); main(id) }
}
/** Pulau hanya diperlihatkan sekali tiap aplikasi dibuka. */
private object Kunjungan { var sudah = false }
/** Letak terakhir di pulau, supaya sesudah bermain kembali ke tempat yang sama. */
class JejakPulau { val gulir = ScrollState(0); var diatur = false
    /** Hewan yang sudah pernah dilihat di sini. Yang belum ada di daftar ini baru saja didapat. */
    var dilihat: Set<String>? = null }
private val LANGIT = Color(0xFFCFE9EE); private val RUMPUT = Color(0xFF86BB6C)

/* ---------- pemandangan ---------- */
/** Laut, bukit, dan awan. Bergeser lebih pelan daripada tanahnya, jadi terasa jauh. */
@Composable
private fun Jauh(tinggi: Dp, layar: Dp, gulir: ScrollState, waktu: FloatState) { val ctx = LocalContext.current; val g = remember { Gambar.muat(ctx, "pulau_jauh") }; val pelangi = Cuaca.jenis(LokalKemajuan.current.tanggal) == Cuaca.PELANGI
    Canvas(Modifier.fillMaxSize()) { val l = maxOf(tinggi.toPx() * 2.6f, layar.toPx() * 1.02f); val geser = if (gulir.maxValue in 1 until Int.MAX_VALUE) (l - size.width) * gulir.value / gulir.maxValue else 0f
        drawImage(g, dstOffset = IntOffset(-geser.roundToInt(), 0), dstSize = IntSize(l.roundToInt(), size.height.roundToInt()))
        if (pelangi) pelangi()
        for ((i, a) in AWAN.withIndex()) { val lebar = size.height * a[2]; val x = ((a[0] * size.width + waktu.floatValue * size.height * .008f * (1 + i * .3f) - geser * .25f).mod(size.width + lebar * 2)) - lebar; val y = size.height * a[1]
            for ((dx, dy, r) in GUMPAL) drawOval(Color.White, Offset(x + dx * lebar - r * lebar, y + dy * lebar - r * lebar * .62f), Size(r * lebar * 2, r * lebar * 1.24f), alpha = .92f) } } }
private val AWAN = listOf(floatArrayOf(.1f, .1f, .16f), floatArrayOf(.55f, .06f, .11f), floatArrayOf(.86f, .17f, .14f)); private val GUMPAL = listOf(Triple(0f, 0f, .5f), Triple(-.22f, -.12f, .24f), Triple(.18f, -.16f, .3f))
/** Tanahnya empat petak gambar yang disambung tepat di piksel yang sama. */
@Composable
private fun Tanah() { val ctx = LocalContext.current; val petak = remember { List(PETAK) { Gambar.muat(ctx, "pulau_tanah_$it") } }
    Canvas(Modifier.fillMaxSize()) { petak.forEachIndexed { i, g -> val a = (size.width * i / PETAK).roundToInt(); val z = (size.width * (i + 1) / PETAK).roundToInt(); drawImage(g, dstOffset = IntOffset(a, 0), dstSize = IntSize(z - a, size.height.roundToInt())) } } }

@Composable
private fun TempatPulau(x: Lokasi, sat: Dp, buka: () -> Unit) { val lompat = remember { Animatable(0f) }; val lingkup = rememberCoroutineScope(); val l = (x.l * x.skala * sat.value).dp; val t = (x.t * x.skala * sat.value).dp
    Box(Modifier.offset((x.x * sat.value).dp, (x.y * sat.value).dp).size(l, t).semantics { contentDescription = x.nama }.clickable(remember { MutableInteractionSource() }, null, role = Role.Button) { lingkup.launch { lompat.snapTo(1f); buka(); lompat.animateTo(0f, spring(dampingRatio = .35f, stiffness = 260f)) } }) {
        Lukisan("lokasi_${x.id}", Modifier.fillMaxSize().graphicsLayer { transformOrigin = TransformOrigin(.5f, 1f); scaleX = 1 + lompat.value * .04f; scaleY = 1 - lompat.value * .05f })
    }
    val nama = if (x.id == "sekolah") null else x.nama
    if (nama != null) Box(Modifier.zIndex(2f).offset((x.x * sat.value).dp - 60.dp, ((x.y + x.t * x.skala - 2) * sat.value).dp).width(l + 120.dp), Alignment.TopCenter) { Teks(nama, 19, Modifier.background(Color.White, RoundedCornerShape(12.dp)).padding(14.dp, 3.dp), tebal = true, warna = Warna.Gelap, rata = TextAlign.Center) } }
/** Papan kayu bertuliskan pelajaran minggu ini, di depan teman yang menunggu. */
@Composable
private fun Papan(teks: String, sat: Dp, tekan: () -> Unit) = Box(Modifier.offset((1765 * sat.value).dp, (745 * sat.value).dp).size((302 * sat.value).dp, (166 * sat.value).dp).clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = tekan)) { Lukisan("lokasi_papan", Modifier.fillMaxSize())
    Box(Modifier.fillMaxWidth().height((128 * sat.value).dp).padding(horizontal = (18 * sat.value).dp), Alignment.Center) { val besar = (sat.value * if (teks.length > 22) 27 else 32).toInt().coerceIn(14, 30); androidx.compose.material3.Text(teks, color = Color(0xFF4A2F17), fontSize = with(LocalDensity.current) { besar.dp.toSp() }, lineHeight = with(LocalDensity.current) { (besar * 1.15f).dp.toSp() }, fontFamily = Andika, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, textAlign = TextAlign.Center) } }

/** Hewan yang sudah didapat hidup di sini. Yang belum hanya kelihatan bayangannya, dan memberi petunjuk kalau diketuk. */
@Composable
private fun HewanPulau(h: Hewan, r: Rumah, ada: Boolean, sat: Dp, waktu: FloatState, tekan: () -> Unit) { val lompat = remember { Animatable(0f) }; val lingkup = rememberCoroutineScope(); val d = (r.ukuran * sat.value).dp; val beda = (h.id.hashCode() and 1023) / 1023f
    Box(Modifier.offset(((r.x - r.ukuran / 2) * sat.value).dp, ((r.y - r.ukuran) * sat.value).dp).zIndex(r.y / 1000f).size(d).graphicsLayer {
        val w = waktu.floatValue + beda * 40; val p = size.width; transformOrigin = TransformOrigin(.5f, 1f); translationY = -lompat.value * p * .32f; scaleY = 1 + lompat.value * .06f
        if (ada) when (r.gerak) {
            // Berjalan bolak-balik, berhenti sebentar di tiap ujung, dan menghadap ke arah jalannya.
            'j' -> { val u = (w / (13 + beda * 6)).mod(1f); val a = when { u < .1f -> 0f; u < .45f -> (u - .1f) / .35f; u < .6f -> 1f; u < .95f -> 1 - (u - .6f) / .35f; else -> 0f }; val jalan = u in .1f..<.45f || u in .6f..<.95f; translationX = (a - .5f) * p * .7f; scaleX = if (u < .55f) 1f else -1f; if (jalan) translationY -= abs(sin(w * 7)) * p * .035f }
            'r' -> { val f = .35f + beda * .2f; translationX = sin(w * f) * p * .3f; translationY += sin(w * 1.3f) * p * .04f; scaleX = if (kotlin.math.cos(w * f) >= 0) 1f else -1f; rotationZ = sin(w * 1.3f + 1) * 3 }
            't' -> { translationX = sin(w * .6f) * p * .16f; translationY += sin(w * 1.7f) * p * .1f }
            else -> { scaleY *= 1 + sin(w * 1.6f) * .012f; rotationZ = if ((w / 7).mod(1f) > .86f) sin(w * 14) * 3 else 0f }
        }
    }.semantics { contentDescription = if (ada) h.nama else "Hewan rahasia" }.clickable(remember { MutableInteractionSource() }, null, role = Role.Button) { lingkup.launch { lompat.animateTo(1f, tween(130)); lompat.animateTo(0f, spring(dampingRatio = .4f, stiffness = 260f)) }; tekan() }) {
        if (ada) Lukisan("hewan_${h.id}", Modifier.fillMaxSize()) else Lukisan("hewan_${h.id}", Modifier.fillMaxSize().alpha(.2f), saring = ColorFilter.tint(Warna.Gelap))
    } }

/* ---------- yang menempel di layar ---------- */
@Composable
private fun BoxScope.Kepala(album: () -> Unit, kelas: () -> Unit, orangTua: () -> Unit) { val k = LokalKemajuan.current; val s = LokalSuara.current; val hp = LokalUkuran.current == Ukuran.HP
    Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).height(84.dp).padding(horizontal = if (hp) 14.dp else 24.dp), Arrangement.spacedBy(if (hp) 8.dp else 12.dp), Alignment.CenterVertically) {
        if (LokalUkuran.current == Ukuran.TEGAK) Row(Modifier.height(56.dp).background(Color.White.copy(alpha = .9f), RoundedCornerShape(28.dp)).padding(start = 10.dp, end = 22.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Lukisan("logo", Modifier.width(48.dp)); Teks("Ayo Berteman", 24, tebal = true, warna = Warna.Gelap) }
        Spacer(Modifier.weight(1f))
        // Bintang, kelas, dan album disatukan dalam satu kapsul supaya bagian atas tidak ramai.
        Row(Modifier.height(60.dp).shadow(6.dp, RoundedCornerShape(30.dp)).background(Color.White, RoundedCornerShape(30.dp)).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.padding(horizontal = if (hp) 8.dp else 14.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Ikon("star", 30.dp, null); Teks("${k.bintang}", 24, tebal = true, warna = Warna.Gelap) }
            Pemisah()
            Box(Modifier.fillMaxHeight().clickable(role = Role.Button) { s.nada(Suara.KETUK); kelas() }.semantics { contentDescription = "Ganti kelas" }.padding(horizontal = if (hp) 10.dp else 16.dp), Alignment.Center) { Teks("Kelas ${k.kelasPakai}", 20, tebal = true, warna = Warna.Gelap) }
            Pemisah()
            Row(Modifier.fillMaxHeight().clickable(role = Role.Button) { s.nada(Suara.KETUK); album() }.semantics { contentDescription = "Album kartu dan stiker" }.padding(horizontal = if (hp) 10.dp else 16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Lukisan("hewan_harimau", Modifier.size(36.dp)); if (!hp) Teks("${k.kartuHewan.size}/${Isi.hewan.size}", 20, tebal = true, warna = Warna.Gelap) }
        }
        TahanOrangTua(orangTua, !hp, putih = true)
    } }
@Composable
private fun Pemisah() = Box(Modifier.width(1.dp).height(30.dp).background(Color(0x1F000000)))

/** Rak mainan di bawah pulau (tablet): latihan hari ini, rumah hewan, mainan kesukaan, dan semua mainan. */
@Composable
private fun BoxScope.Rak(tinggi: Dp, mulai: () -> Unit, main: (String) -> Unit, semua: () -> Unit, rumah: () -> Unit) { val w = LokalWarna.current
    val sudut = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(tinggi).shadow(18.dp, sudut).background(w.halaman, sudut).padding(start = 24.dp, top = 16.dp, bottom = 12.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        KartuHari(Modifier.width(330.dp).fillMaxHeight(), mulai)
        Row(Modifier.weight(1f).fillMaxHeight().horizontalScroll(rememberScrollState()).padding(end = 24.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            UbinRumah(Modifier.width(128.dp).fillMaxHeight(), rumah)
            FAVORIT.forEach { (id, nama) -> UbinMain(id, nama, Modifier.width(128.dp).fillMaxHeight()) { main(id) } }
            UbinSemua(Modifier.width(128.dp).fillMaxHeight(), semua)
        }
    } }
private val PANEL = 264.dp
/** Panel mainan di kiri (tablet mendatar): latihan hari ini di atas, lalu rumah hewan dan mainan dua kolom. */
@Composable
private fun BoxScope.PanelMain(mulai: () -> Unit, main: (String) -> Unit, semua: () -> Unit, rumah: () -> Unit) { val w = LokalWarna.current
    Column(Modifier.align(Alignment.CenterStart).width(PANEL).fillMaxHeight().shadow(18.dp, RectangleShape).background(w.halaman).windowInsetsPadding(WindowInsets.statusBars).padding(start = 16.dp, end = 16.dp, bottom = 12.dp), Arrangement.spacedBy(12.dp)) {
        Row(Modifier.height(68.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Lukisan("logo", Modifier.width(48.dp)); Teks("Ayo Berteman", 24, tebal = true, warna = w.tinta) }
        KartuHari(Modifier.fillMaxWidth().height(124.dp), mulai, tegak = true)
        val ubin: List<@Composable (Modifier) -> Unit> = listOf<@Composable (Modifier) -> Unit>({ UbinRumah(it, rumah) }) + FAVORIT.map { (id, nama) -> @Composable { m: Modifier -> UbinMain(id, nama, m) { main(id) } } } + listOf<@Composable (Modifier) -> Unit>({ UbinSemua(it, semua) })
        // Tinggi ubin menyesuaikan layar, supaya keempat baris muat tanpa terpotong.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) { val baris = (ubin.size + 1) / 2; val t = ((maxHeight - 10.dp * (baris - 1)) / baris).coerceIn(76.dp, 128.dp)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
                ubin.chunked(2).forEach { b -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { b.forEach { it(Modifier.weight(1f).height(t)) } } }
            }
        }
    } }
/** Kartu besar latihan hari ini, dengan wajah teman minggu ini dan lima titik hari. */
@Composable
private fun KartuHari(modifier: Modifier, mulai: () -> Unit, tegak: Boolean = false) { val k = LokalKemajuan.current; val n = k.hariBerikut; val tamat = n >= Isi.jumlahHari; val buka = k.terbuka(n); val mi = minOf(n / 5, Isi.minggu.lastIndex); val m = Isi.minggu[mi]
    val warna = if (buka) Warna.Merah else Warna.Kuning; val tinta = if (buka) Color.White else Warna.Gelap
    Timbul(mulai, modifier, warna, if (buka) Warna.MerahTepi else Warna.KuningTepi, 28.dp) {
        Row(Modifier.fillMaxSize().padding(14.dp, 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Box(Modifier.size(if (tegak) 72.dp else 92.dp).clip(CircleShape).background(Color.White.copy(alpha = .25f))) { Lukisan(Gambar.anak(m.teman), Modifier.fillMaxSize().padding(top = 8.dp), skala = ContentScale.Crop, letak = Alignment.TopCenter) }
            Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                Teks(if (tamat) "8 minggu selesai" else if (buka) Rencana.label(n) else "Hari baru besok", if (tegak) 14 else 16, warna = tinta)
                Teks(if (tamat) "Lihat peta" else if (buka) "Main" else "Main lagi", if (tegak) 28 else 32, tebal = true, warna = tinta)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { for (h in 0..4) Box(Modifier.size(12.dp).background(if (k.selesai.containsKey(mi * 5 + h)) tinta else tinta.copy(alpha = .3f), CircleShape)) }
            }
        }
    } }
@Composable
private fun UbinRumah(modifier: Modifier, tekan: () -> Unit) { val k = LokalKemajuan.current; val ctx = LocalContext.current; val r = remember { Piara.dari(ctx) }; val h = Isi.hewan.firstOrNull { it.id == k.hewanPilih } ?: Isi.hewan.first(); val lapar = r.lapar(k.tanggal)
    Box(modifier) {
        UbinGambar("hewan_${h.id}", "Rumahku", Modifier.fillMaxSize(), "Rumah ${h.nama}", Color(0xFFFFF1CC), Color(0xFFE2C27A), tekan)
        if (lapar) Box(Modifier.align(Alignment.TopEnd).offset(6.dp, (-6).dp).size(40.dp).background(Warna.Merah, CircleShape).border(3.dp, Color.White, CircleShape), Alignment.Center) { Lukisan("makan_${k.makanan.firstOrNull() ?: "kerupuk"}", Modifier.size(26.dp)) }
    } }
@Composable
private fun UbinSemua(modifier: Modifier, tekan: () -> Unit) { val w = LokalWarna.current
    Timbul(tekan, modifier, w.tipis, w.tepi, 24.dp, ket = "Semua mainan") {
        Column(Modifier.fillMaxSize().padding(10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) { listOf(listOf("tebak", "balon"), listOf("kartu", "video")).forEach { b -> Row(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) { b.forEach { Lukisan("main_$it", Modifier.weight(1f).fillMaxHeight()) } } } }
            Teks("Semua mainan", 16, tebal = true, warna = w.tinta, rata = TextAlign.Center)
        }
    } }
@Composable
private fun KartuHariIni(modifier: Modifier, tamu: Tamu?, cariTamu: () -> Unit, main: (String) -> Unit, mulai: () -> Unit, rumah: () -> Unit, semua: () -> Unit) { val k = LokalKemajuan.current; val s = LokalSuara.current; val u = LokalUkuran.current; val hp = u == Ukuran.HP; val n = k.hariBerikut; val tamat = n >= Isi.jumlahHari; val buka = k.terbuka(n); val mi = minOf(n / 5, Isi.minggu.lastIndex); val salam = if (k.nama.isBlank()) "Halo!" else "Halo, ${k.nama.trim()}!"
    Column(modifier.windowInsetsPadding(WindowInsets.statusBars).padding(start = if (hp) 16.dp else 24.dp, end = 16.dp, top = 84.dp).then(if (hp) Modifier.fillMaxWidth() else Modifier.width(390.dp)).background(Color.White, RoundedCornerShape(26.dp)).padding(24.dp, 18.dp), Arrangement.spacedBy(10.dp)) {
        when {
            tamat -> { Teks("$salam Kamu sudah menyelesaikan 8 minggu!", 28, tebal = true, warna = Warna.Gelap); Tombol("Lihat peta", { s.nada(Suara.KETUK); mulai() }, utama = true) }
            buka -> { Teks(salam, 20, warna = Warna.Gelap); Teks(if (n % 5 == 1 || n % 5 >= 3) "Awas, ada buaya!" else "Ada yang lapar, nih!", 34, tebal = true, warna = Warna.Gelap); Tombol("Main", { s.nada(Suara.KETUK); mulai() }, Modifier.fillMaxWidth(), utama = true, ikon = "play", ukuran = 28, tinggi = 74.dp) }
            else -> { Teks("Main lagi?", 34, tebal = true, warna = Warna.Gelap); Teks("${k.tempatMisi}: ${k.misiKini}", 20, warna = Warna.Gelap) }
        }
        // Mainan kesukaannya langsung kelihatan sebagai gambar besar, sisanya di "Semua mainan".
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { UbinRumah(Modifier.weight(1f).height(104.dp), rumah); FAVORIT.take(2).forEach { (id, nama) -> UbinMain(id, nama, Modifier.weight(1f).height(104.dp)) { s.nada(Suara.KETUK); main(id) } } }
        Tombol("Semua mainan", semua, Modifier.fillMaxWidth(), ukuran = 20, tinggi = 56.dp)
        if (tamu != null && hp) PilTamu(tamu, Modifier.fillMaxWidth(), cariTamu)
    } }
/** Teman yang datang hari ini. Tempat berdirinya berpindah, jadi pulaunya perlu dijelajahi. */
@Composable
private fun TamuPulau(t: Tamu, x: Float, sat: Dp, waktu: FloatState, tekan: () -> Unit) { val s = LokalSuara.current; val l = (240 * sat.value).dp
    Box(Modifier.offset((x * sat.value).dp - l / 2, (520 * sat.value).dp).size(l, (440 * sat.value).dp).zIndex(.96f).semantics { contentDescription = "Tamu hari ini, ${Isi.teman[t.teman]}" }.clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = tekan)) {
        Tokoh(t.teman, "happy", Modifier.align(Alignment.BottomCenter).wrapContentWidth(unbounded = true).height((330 * sat.value).dp), bicara = s.kalimat == t.ajakan)
        Box(Modifier.align(Alignment.TopCenter).graphicsLayer { translationY = sin(waktu.floatValue * 3) * 5.dp.toPx() }.background(Warna.Merah, CircleShape).border(4.dp, Color.White, CircleShape).size((104 * sat.value).dp.coerceAtLeast(52.dp)), Alignment.Center) { Ikon("chat", (54 * sat.value).dp.coerceAtLeast(28.dp), Color.White) }
    } }
private val TEMPAT_TAMU = listOf(1255f, 2445f, 3425f, 790f, 3805f)
private const val ADA_TAMU = "Ada tamu di pulaumu. Cari, yuk!"
@Composable
private fun SapaTamu(t: Tamu, tutup: () -> Unit, ayo: () -> Unit) = Dialog(tutup) { val s = LokalSuara.current; val hp = LokalUkuran.current == Ukuran.HP
    val kotak = Modifier.widthIn(max = 620.dp).fillMaxWidth().background(LokalWarna.current.halaman, RoundedCornerShape(30.dp)).padding(24.dp, 20.dp)
    // Di HP orangnya di atas, supaya kalimatnya punya lebar penuh.
    if (hp) Column(kotak, Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) { Tokoh(t.teman, "happy", Modifier.height(190.dp), bicara = s.kalimat == t.ajakan); Teks(t.ajakan, 27, tebal = true, rata = TextAlign.Center); Tombol("Ayo!", ayo, Modifier.fillMaxWidth(), utama = true); Tombol("Nanti", tutup, Modifier.fillMaxWidth(), ukuran = 19, tinggi = 52.dp) }
    else Row(kotak, Arrangement.spacedBy(18.dp), Alignment.CenterVertically) {
        Tokoh(t.teman, "happy", Modifier.height(230.dp), bicara = s.kalimat == t.ajakan)
        Column(Modifier.weight(1f), Arrangement.spacedBy(14.dp)) { Teks(t.ajakan, 32, tebal = true); Tombol("Ayo!", ayo, Modifier.fillMaxWidth(), utama = true); Tombol("Nanti", tutup, Modifier.fillMaxWidth(), ukuran = 19, tinggi = 52.dp) }
    } }

/** Bisa diganti waktu menguji. */
object Cuaca { const val GERIMIS = 2; const val PELANGI = 3; var jam by mutableStateOf<() -> Int>({ java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }); var jenis by mutableStateOf<(String) -> Int>({ (it.takeLast(2).toIntOrNull() ?: 0) % 6 }) }
/** Cahaya mengikuti jam, dan cuacanya berganti, supaya pulaunya nggak sama tiap hari. */
@Composable
private fun Cahaya(waktu: FloatState) { val k = LokalKemajuan.current; val jam = Cuaca.jam(); val cuaca = Cuaca.jenis(k.tanggal)
    Canvas(Modifier.fillMaxSize()) {
        when (jam) { in 6..16 -> {}; 17 -> drawRect(Color(0xFFFFD8A8), blendMode = androidx.compose.ui.graphics.BlendMode.Multiply); 18 -> drawRect(Color(0xFFE7A4A0), blendMode = androidx.compose.ui.graphics.BlendMode.Multiply)
            else -> { drawRect(Color(0xFFA3B3DE), blendMode = androidx.compose.ui.graphics.BlendMode.Multiply); for (i in 0 until 34) { val x = (i * 97 % 100) / 100f * size.width; val y = (i * 53 % 37) / 100f * size.height; drawCircle(Color(0xFFFFF3C4), size.height * (.0022f + i % 3 * .001f), Offset(x, y), alpha = .55f + .45f * sin(waktu.floatValue * 1.4f + i)) } } }
        if (cuaca == Cuaca.GERIMIS) for (i in 0 until 70) { val laju = .55f + i % 5 * .06f; val y = ((i * 37 % 100) / 100f + waktu.floatValue * laju).mod(1.1f) * size.height; val x = ((i * 61 % 100) / 100f * size.width - y * .12f).mod(size.width); drawLine(Color.White, Offset(x, y), Offset(x - size.height * .005f, y + size.height * .036f), size.height * .0026f, alpha = .5f) }
    } }
/** Pelangi ada di belakang bukit, jadi digambar bersama langitnya. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.pelangi() { val r = size.height * .52f; val o = Offset(size.width * .7f, size.height * .62f); listOf(0xFFE5533D, 0xFFF0913A, 0xFFF6CB45, 0xFF6BB56A, 0xFF4B93C9, 0xFF8A5FA8).forEachIndexed { i, c -> val rr = r - i * size.height * .02f; drawArc(Color(c), 180f, 180f, false, Offset(o.x - rr, o.y - rr), Size(rr * 2, rr * 2), alpha = .42f, style = androidx.compose.ui.graphics.drawscope.Stroke(size.height * .021f)) } }

@Composable
private fun PilTamu(t: Tamu, modifier: Modifier, cari: () -> Unit) = Row(modifier.clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = cari).background(Color(0xFFFFF1CC), RoundedCornerShape(18.dp)).padding(12.dp, 6.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Box(Modifier.size(44.dp).background(Warna.Merah, CircleShape), Alignment.Center) { Ikon("chat", 24.dp, Color.White) }; Teks("${Isi.teman[t.teman]} datang bertamu.", 20, tebal = true, warna = Warna.Gelap); Teks("Cari, yuk!", 20, tebal = true, warna = Warna.Merah) }
/** Tombol panah untuk berjalan-jalan di pulau. */
@Composable
private fun BoxScope.Geser(gulir: ScrollState, kanan: Boolean, layar: Dp, kiri: Dp = 0.dp) { val lingkup = rememberCoroutineScope(); val s = LokalSuara.current; val jarak = with(LocalDensity.current) { (layar * .7f).toPx() }; if (if (kanan) !gulir.canScrollForward else !gulir.canScrollBackward) return
    Timbul({ s.nada(Suara.KETUK); lingkup.launch { gulir.animateScrollTo((gulir.value + if (kanan) jarak else -jarak).roundToInt().coerceIn(0, gulir.maxValue), tween(900, easing = FastOutSlowInEasing)) } }, Modifier.align(if (kanan) Alignment.CenterEnd else Alignment.CenterStart).offset(y = 120.dp).padding(start = kiri).padding(14.dp).size(60.dp, 65.dp), Color.White, Color(0xFF8FB3BD), 30.dp, ket = if (kanan) "Geser ke kanan" else "Geser ke kiri") { Ikon("back", 28.dp, Warna.Gelap, Modifier.rotate(if (kanan) 180f else 0f)) } }
@Composable
private fun SapaHewan(h: Hewan, ada: Boolean, tutup: () -> Unit) { val s = LokalSuara.current; val hp = LokalUkuran.current == Ukuran.HP
    Row(Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(start = 16.dp, end = if (hp) 16.dp else 24.dp, top = 84.dp, bottom = 16.dp).widthIn(max = 520.dp).fillMaxWidth().background(Color.White, RoundedCornerShape(26.dp)).clickable(remember { MutableInteractionSource() }, null, onClick = tutup).padding(16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Box(Modifier.size(if (hp) 88.dp else 110.dp).background(Color(0xFFB5DCE5), CircleShape), Alignment.Center) { Lukisan("hewan_${h.id}", Modifier.fillMaxSize(.84f), saring = if (ada) null else ColorFilter.tint(Color(0xFF6E949E))) }
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) { Teks(if (ada) h.nama else "Siapa aku?", 26, tebal = true, warna = Warna.Gelap); Teks(if (ada) h.fakta else h.petunjuk.first(), 20, warna = Warna.Gelap); if (!ada) Teks("Selesaikan latihan buat ketemu hewan baru.", 17, warna = Color(0xFF46616A)) }
        TombolSuara("Dengar", ukuran = 52.dp) { if (ada) s.ucap(h.fakta) else s.ucap("Siapa aku?", h.petunjuk.first()) }
    } }
@Composable
private fun PilihMain(x: Lokasi, tutup: () -> Unit, pilih: (String) -> Unit) = Dialog(tutup, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) { val hp = LokalUkuran.current == Ukuran.HP; val kolom = if (hp) 2 else minOf(3, x.isi.size)
    Column(Modifier.padding(16.dp).widthIn(max = if (kolom == 2) 560.dp else 780.dp).background(LokalWarna.current.halaman, RoundedCornerShape(30.dp)).verticalScroll(rememberScrollState()).padding(26.dp, 22.dp), Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Teks(x.nama, 32, Modifier.weight(1f), tebal = true); Tombol("Tutup", tutup, ukuran = 18, tinggi = 52.dp) }
        x.isi.chunked(kolom).forEach { b -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) { b.forEach { id -> KartuMain(id, NAMA_MAIN.getValue(id), Modifier.weight(1f).height(if (hp) 160.dp else 190.dp)) { pilih(id) } }; repeat(kolom - b.size) { Spacer(Modifier.weight(1f)) } } }
    } }

/** Enam mainan yang paling dekat dengan kesukaannya: hewan, makanan, menggambar, dan lagu. */
private val FAVORIT = listOf("mukbang" to "Mukbang", "lari" to "Lari", "jualan" to "Warung", "gambar" to "Gambar", "konser" to "Lagu", "berdua" to "Berdua")
@Composable
private fun UbinMain(id: String, nama: String, modifier: Modifier, tekan: () -> Unit) = UbinGambar("main_$id", nama, modifier, "Main ${NAMA_MAIN[id] ?: nama}", Color.White, LokalWarna.current.tepi, tekan)
@Composable
private fun UbinGambar(gambar: String, nama: String, modifier: Modifier, ket: String, warna: Color, tepi: Color, tekan: () -> Unit) = Timbul(tekan, modifier, warna, tepi, 24.dp, ket = ket) {
    Column(Modifier.fillMaxSize().padding(8.dp), Arrangement.Center, Alignment.CenterHorizontally) { SumurGambar(gambar, Modifier.weight(1f).fillMaxWidth()); Teks(nama, 16, tebal = true, warna = Warna.Gelap, rata = TextAlign.Center) } }
/** Semua permainan sebagai gambar besar, dikelompokkan menurut tempatnya di pulau. */
@Composable
private fun SemuaMain(tutup: () -> Unit, pilih: (String) -> Unit) = Dialog(tutup, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) { val hp = LokalUkuran.current == Ukuran.HP; val kolom = if (hp) 2 else 4; val w = LokalWarna.current
    Column(Modifier.padding(16.dp).widthIn(max = 1000.dp).background(w.halaman, RoundedCornerShape(30.dp)).verticalScroll(rememberScrollState()).padding(26.dp, 22.dp), Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Teks("Semua mainan", 32, Modifier.weight(1f), tebal = true); Tombol("Tutup", tutup, ukuran = 18, tinggi = 52.dp) }
        LOKASI.filter { it.isi.isNotEmpty() }.forEach { x -> Teks(x.nama, 22, Modifier.padding(top = 6.dp), tebal = true, warna = w.tinta2)
            x.isi.chunked(kolom).forEach { b -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) { b.forEach { id -> KartuMain(id, NAMA_MAIN.getValue(id), Modifier.weight(1f).height(if (hp) 150.dp else 176.dp)) { pilih(id) } }; repeat(kolom - b.size) { Spacer(Modifier.weight(1f)) } } } }
    } }
