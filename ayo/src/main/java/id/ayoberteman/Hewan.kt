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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.compositeOver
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Semua hewan digambar menghadap kanan. */
@Composable
fun GambarHewan(id: String, modifier: Modifier = Modifier, saring: ColorFilter? = null) = Lukisan("hewan_$id", modifier, saring = saring, ket = Isi.hewan(id).nama)
private fun latar(tempat: String) = when (tempat) { "laut", "sungai" -> Color(0xFF7DBFCB); "hutan", "taman" -> Color(0xFFA7D08C); "es" -> Color(0xFFDDEFF6); "gua" -> Color(0xFF8E7F99); "sawah" -> Color(0xFFC3DB8A); else -> Color(0xFFF2DCA0) }

/** Dua bagian: gambar di satu sisi, pilihan di sisi lain. Di layar tegak jadi atas dan bawah. */
@Composable
private fun Dua(latar: Color, gambar: @Composable BoxScope.() -> Unit, isi: @Composable () -> Unit) {
    val u = LokalUkuran.current; val w = LokalWarna.current
    if (u == Ukuran.LEBAR) Box(Modifier.fillMaxSize().background(latar)) { Box(Modifier.fillMaxHeight().fillMaxWidth(.44f).clipToBounds(), content = gambar)
        Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(.57f).windowInsetsPadding(WindowInsets.navigationBars).padding(end = 28.dp, top = 18.dp, bottom = 18.dp), Alignment.Center) { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(w.halaman).verticalScroll(gulirOtomatis()).padding(34.dp, 26.dp), Arrangement.spacedBy(14.dp)) { isi() } } }
    else Tumpuk(if (u == Ukuran.HP) .42f else .48f, latar, { Box(Modifier.fillMaxSize().padding(bottom = 26.dp), content = gambar) }) { isi() }
}

/* ---------- tebak hewan ---------- */
@Composable
fun MainTebakan(daftar: List<Hewan>, bintang: () -> Unit, lanjut: () -> Unit) { var r by remember { mutableIntStateOf(0) }; key(r) { SatuTebakan(daftar[r], r, daftar.size, bintang) { if (r < daftar.lastIndex) r++ else lanjut() } } }
@Composable
private fun SatuTebakan(h: Hewan, ke: Int, dari: Int, bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; val kelas = LokalKemajuan.current.kelasPakai; val mula = if (kelas == 1) 2 else 1; var buka by remember { mutableIntStateOf(mula) }; val salah = remember { mutableStateListOf<String>() }; var benar by remember { mutableStateOf(false) }; val lingkup = rememberCoroutineScope()
    val pilihan = remember { val mirip = Isi.hewan.filter { it.id != h.id }.shuffled().sortedByDescending { it.tempat == h.tempat }; (mirip.take(if (kelas == 1) 1 else 2) + mirip.takeLast(8).shuffled().take(if (kelas == 1) 2 else 1) + h).distinct().shuffled() }; val muncul = remember { Animatable(.7f) }
    // Tiap petunjuk yang baru terbuka langsung dibacakan.
    LaunchedEffect(buka) { if (!benar) { if (buka <= mula) s.ucap("Siapa aku?", *h.petunjuk.take(buka).toTypedArray()) else if (salah.isEmpty()) s.ucap(h.petunjuk[buka - 1]) else s.ucap("Bukan. Buka satu petunjuk lagi, yuk.", h.petunjuk[buka - 1]) } }
    Dua(if (benar) latar(h.tempat) else Color(0xFF1F7F95), { Box(Modifier.fillMaxSize(), Alignment.Center) {
        if (benar) GambarHewan(h.id, Modifier.fillMaxSize(.8f).graphicsLayer { scaleX = muncul.value; scaleY = muncul.value }) else if (kelas == 1) GambarHewan(h.id, Modifier.fillMaxSize(.7f), ColorFilter.tint(Warna.Gelap)) else Teks("?", 150, tebal = true, warna = Warna.Kuning) }
        if (benar) Kertas(banyak = 40) }) {
        Teks("${ke + 1} dari $dari", 18); Teks(if (benar) h.nama + "!" else "Siapa aku?", 38, tebal = true)
        if (benar) { Teks(h.fakta, 24); Tombol(if (ke + 1 < dari) "Berikutnya" else "Lanjut", lanjut, utama = true) }
        else {
            h.petunjuk.take(buka).forEachIndexed { i, t -> Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(38.dp).background(Warna.Kuning, CircleShape), Alignment.Center) { Teks("${i + 1}", 20, tebal = true, warna = Warna.Gelap) }; Teks(t, 24, Modifier.weight(1f)) } }
            if (buka < 3) Tombol("Petunjuk lagi", { s.nada(Suara.KETUK); buka++ }, ukuran = 20, tinggi = 52.dp)
            pilihan.chunked(2).forEach { b -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) { b.forEach { x -> Timbul({ if (x.id !in salah) { if (x.id == h.id) { benar = true; repeat(4 - buka) { bintang() }; s.nada(Suara.BENAR); s.ucap("Betul! Kamu kenal banyak hewan.", h.fakta); lingkup.launch { muncul.animateTo(1f, spring(dampingRatio = .4f, stiffness = 220f)) } } else { salah += x.id; s.nada(Suara.LEMBUT); if (buka < 3) buka++ else s.ucap("Bukan. Coba yang lain, yuk.") } } }, Modifier.weight(1f).height(92.dp).alpha(if (x.id in salah) .35f else 1f), sudut = 18.dp, rata = x.id in salah) {
                Row(Modifier.fillMaxSize().padding(10.dp, 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { GambarHewan(x.id, Modifier.size(68.dp)); Teks(x.nama, 20, Modifier.weight(1f), tebal = true) } } } } }
        }
    }
}

/* ---------- fakta atau bohong ---------- */
@Composable
fun MainFakta(daftar: List<Fakta>, bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; var r by remember { mutableIntStateOf(0) }; var skor by remember { mutableIntStateOf(0) }
    key(r) { val f = daftar[r]; var jawab by remember { mutableStateOf<Boolean?>(null) }; val tepat = jawab == f.betul; val h = Isi.hewan.filter { it.nama.substringBefore(' ').lowercase() in f.teks.lowercase() }.maxByOrNull { it.nama.length }
        LaunchedEffect(Unit) { if (r == 0) s.ucap("Fakta atau bohong?", f.teks) else s.ucap(f.teks) }
        Penuh(w.langit) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { daftar.indices.forEach { Box(Modifier.size(width = 44.dp, height = 10.dp).background(if (it < r) Warna.Kuning else if (it == r) Warna.Merah else Color.White, CircleShape)) } }
            if (h != null) GambarHewan(h.id, Modifier.height(if (LokalUkuran.current == Ukuran.HP) 150.dp else 190.dp).aspectRatio(1f))
            Row(Modifier.background(Color.White, RoundedCornerShape(26.dp)).padding(26.dp, 20.dp), Arrangement.spacedBy(18.dp), Alignment.CenterVertically) { TombolSuara("Dengar") { s.ucap(f.teks) }; Teks(f.teks, 34, Modifier.weight(1f, false), tebal = true, warna = Warna.Gelap) }
            if (jawab == null) Row(Modifier.widthIn(max = 640.dp), Arrangement.spacedBy(20.dp)) { listOf(true to "Fakta", false to "Bohong").forEach { (v, t) ->
                Tombol(t, { jawab = v; val ok = v == f.betul; if (ok) { skor++; bintang() }; s.nada(if (ok) Suara.BENAR else Suara.LEMBUT); s.ucap(if (ok) (if (f.betul) "Betul, itu fakta!" else "Betul, itu bohong!") else if (f.betul) "Ternyata itu fakta!" else "Ternyata itu bohong!") }, Modifier.weight(1f), ukuran = 30, tinggi = 88.dp, warna = if (v) Color(0xFF3E9B63) else Warna.Merah, tepi = if (v) Color(0xFF2C7549) else Warna.MerahTepi, tinta = Color.White) } }
            else { Teks((if (tepat) "Betul, " else "Ternyata ") + if (f.betul) "itu fakta!" else "itu bohong!", 32, tebal = true, warna = if (tepat) w.daun else w.tinta, rata = TextAlign.Center); Teks(f.jelas, 24, rata = TextAlign.Center)
                if (r == daftar.lastIndex) Teks("Tebakanmu tepat $skor dari ${daftar.size}.", 20); Tombol(if (r < daftar.lastIndex) "Berikutnya" else "Lanjut", { if (r < daftar.lastIndex) { s.nada(Suara.KETUK); r++ } else lanjut() }, utama = true) }
        }
    }
}

/* ---------- berhitung ---------- */
@Composable
private fun GambarSoal(x: Soal, modifier: Modifier) { val semua = x.kelompok.flatMapIndexed { g, n -> List(n) { x.gambar[minOf(g, x.gambar.lastIndex)] } }; val kolom = when { semua.size <= 3 -> semua.size; semua.size <= 8 -> 4; else -> 5 }
    BoxWithConstraints(modifier, Alignment.Center) { val baris = (semua.size + kolom - 1) / kolom; val l = min(maxWidth / kolom, maxHeight / baris); Column { semua.indices.chunked(kolom).forEach { b -> Row { b.forEach { i -> GambarHewan(semua[i], Modifier.size(l).padding(l * .05f).alpha(if (i >= semua.size - x.pergi) .22f else 1f)) } } } } } }
@Composable
fun MainHitung(banyak: Int, bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; val k = LokalKemajuan.current; val pelari = remember { listOf("bebek", "kambing", "harimau", "gajah", "komodo", "badak").random() }; var r by remember { mutableIntStateOf(0) }; var beruntun by remember { mutableIntStateOf(0) }; var naik by remember { mutableStateOf(false) }; val habis = r >= banyak
    val maju by animateFloatAsState(r / banyak.toFloat(), spring(dampingRatio = .6f, stiffness = 90f), label = "maju")
    UcapSaatMuncul(Unit, "Ayo berhitung. Jawab lima soal sampai garis akhir!"); LaunchedEffect(habis) { if (habis) { s.nada(Suara.MENANG); s.ucap("Sampai garis akhir! Kamu hebat berhitung.") } }
    Box(Modifier.fillMaxSize()) { Column(Modifier.fillMaxSize()) {
        Lintasan(pelari, maju, Color(0xFFA7D08C), Modifier.fillMaxWidth().height(if (LokalUkuran.current == Ukuran.HP) 76.dp else 104.dp))
        if (habis) Penuh(w.langit) { GambarHewan(pelari, Modifier.size(220.dp)); Teks("Sampai garis akhir!", 42, tebal = true, rata = TextAlign.Center); Tombol("Lanjut", lanjut, utama = true) }
        else key(r) { val x = remember { Soal.buat(k.tingkatHitung, { Isi.hewan(it).nama }) }; val salah = remember { mutableStateListOf<Int>() }; var benar by remember { mutableStateOf(false) }
            LaunchedEffect(benar) { if (benar) { delay(if (naik) 2600 else 1150); naik = false; r++ } }
            Dua(w.langit, { Box(Modifier.fillMaxSize(), Alignment.Center) { GambarSoal(x, Modifier.fillMaxSize().padding(18.dp)) } }) {
                Teks(x.teks, 30, tebal = true); if (salah.isNotEmpty() && !benar) Teks(x.bantuan, 22, warna = w.daun)
                x.pilihan.chunked(2).forEach { b -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) { b.forEach { n -> val ok = benar && n == x.jawab
                    Timbul({ if (!benar && n !in salah) { if (n == x.jawab) { benar = true; bintang(); s.nada(Suara.BENAR); beruntun = if (salah.isEmpty()) beruntun + 1 else 0; val dulu = k.tingkatHitung; if (beruntun >= 3) { beruntun = 0; k.aturTingkat(dulu + 1) } else if (salah.size >= 2) k.aturTingkat(dulu - 1); naik = k.tingkatHitung > dulu; s.ucap(if (naik) "Naik tingkat! Soalnya makin menantang." else "Tepat!") } else { salah += n; s.nada(Suara.LEMBUT); if (salah.size == 1) s.ucap("Belum pas. Coba hitung lagi pelan-pelan.") } } },
                        Modifier.weight(1f).height(84.dp).alpha(if (n in salah) .35f else 1f), if (ok) w.daunTipis else w.tipis, sudut = 18.dp, rata = ok || n in salah, ket = "Jawab ${x.tulis(n)}") { Teks(x.tulis(n), if (x.rupiah) 28 else 36, tebal = true, warna = if (ok) w.daun else w.tinta) } } } }
            } } }
        if (habis) Kertas() }
}
/** Jalur lari dengan garis akhir kotak-kotak. */
@Composable
private fun Lintasan(hewan: String, maju: Float, warna: Color, modifier: Modifier) = BoxWithConstraints(modifier.background(warna)) { val t = maxHeight; val l = maxWidth
    Canvas(Modifier.fillMaxSize()) { val q = size.height / 8; val x0 = size.width - size.height * .75f; for (i in 0 until 8) for (j in 0..1) drawRect(if ((i + j) % 2 == 0) Color.White else Warna.Gelap, Offset(x0 + j * q, i * q), Size(q, q)); drawLine(Color.White.copy(alpha = .55f), Offset(0f, size.height * .9f), Offset(x0, size.height * .9f), 3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18.dp.toPx(), 14.dp.toPx()))) }
    GambarHewan(hewan, Modifier.size(t * .92f).offset(x = (l - t * .95f) * maju, y = -t * .05f * abs(sin(maju * 40)))) }

/* ---------- balapan berdua ---------- */
private const val SAMPAI = 8
/** Dua orang di satu layar. Lawannya bisa ayah, mama, atau nenek, dengan soal yang sama sulit atau lebih sulit. */
@Composable
fun MainBalapan(bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; val k = LokalKemajuan.current; val hp = LokalUkuran.current == Ukuran.HP; var selisih by remember { mutableStateOf<Int?>(null) }; var babak by remember { mutableIntStateOf(0) }
    val pasangan = remember(babak) { listOf("bebek" to "kambing", "harimau" to "badak", "gajah" to "komodo", "kucing" to "bebek", "penyu" to "kepiting").random() }
    if (selisih == null) { UcapSaatMuncul(Unit, "Balapan berdua! Jawab soalmu, hewanmu maju.")
        Penuh(w.langit) { Lukisan("main_balapan", Modifier.height(if (hp) 150.dp else 210.dp).aspectRatio(1.5f)); Teks("Balapan berdua", 42, tebal = true, rata = TextAlign.Center); Teks("Ajak ayah, mama, atau nenek. Kamu biru, lawanmu merah. Yang sampai duluan menang.", 24, rata = TextAlign.Center); Teks("Soal buat lawanmu:", 20)
            if (hp) { Tombol("Sama sulitnya", { selisih = 0 }, Modifier.fillMaxWidth(), utama = true); Tombol("Lebih sulit", { selisih = 4 }, Modifier.fillMaxWidth(), utama = true) } else Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) { Tombol("Sama sulitnya", { selisih = 0 }, utama = true); Tombol("Lebih sulit", { selisih = 4 }, utama = true) } }
        return }
    key(babak) { var biru by remember { mutableIntStateOf(0) }; var merah by remember { mutableIntStateOf(0) }; val menang = if (biru >= SAMPAI) "biru" else if (merah >= SAMPAI) "merah" else null
        val mb by animateFloatAsState(biru / SAMPAI.toFloat(), spring(dampingRatio = .6f, stiffness = 110f), label = "biru"); val mm by animateFloatAsState(merah / SAMPAI.toFloat(), spring(dampingRatio = .6f, stiffness = 110f), label = "merah")
        LaunchedEffect(menang) { if (menang != null) { bintang(); s.nada(Suara.MENANG); s.ucap("Pemain $menang menang! Salaman dulu, yuk.") } }
        Box(Modifier.fillMaxSize()) { Column(Modifier.fillMaxSize()) { val t = if (hp) 60.dp else 92.dp; val warnaBiru = Color(0xFF3E7CB8); val warnaMerah = Color(0xFFCF4B3A)
            val panelB: @Composable (Modifier) -> Unit = { PanelBalap(k.tingkatHitung, warnaBiru, "biru", menang == null, it) { biru++; s.nada(Suara.KETUK) } }; val panelM: @Composable (Modifier) -> Unit = { PanelBalap((k.tingkatHitung + (selisih ?: 0)).coerceAtMost(12), warnaMerah, "merah", menang == null, it) { merah++; s.nada(Suara.KETUK) } }
            // Di layar tegak pemain merah duduk di seberang, jadi bagiannya dibalik.
            if (LokalUkuran.current == Ukuran.LEBAR) { Lintasan(pasangan.first, mb, Color(0xFFCFE0F2), Modifier.fillMaxWidth().height(t)); Lintasan(pasangan.second, mm, Color(0xFFF8D5CF), Modifier.fillMaxWidth().height(t)); Row(Modifier.weight(1f)) { panelB(Modifier.weight(1f).fillMaxHeight()); panelM(Modifier.weight(1f).fillMaxHeight()) } }
            else { panelM(Modifier.weight(1f).fillMaxWidth().graphicsLayer { rotationZ = 180f }); Lintasan(pasangan.second, mm, Color(0xFFF8D5CF), Modifier.fillMaxWidth().height(t)); Lintasan(pasangan.first, mb, Color(0xFFCFE0F2), Modifier.fillMaxWidth().height(t)); panelB(Modifier.weight(1f).fillMaxWidth()) } }
            if (menang != null) { Kertas(); Column(Modifier.align(Alignment.Center).background(Color.White, RoundedCornerShape(28.dp)).padding(34.dp, 24.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) { Box(Modifier.background(if (menang == "biru") Color(0xFFCFE0F2) else Color(0xFFF8D5CF), RoundedCornerShape(24.dp)).padding(18.dp, 10.dp)) { GambarHewan(if (menang == "biru") pasangan.first else pasangan.second, Modifier.size(if (hp) 110.dp else 150.dp)) }; Teks("Pemain $menang menang!", 34, tebal = true, warna = Warna.Gelap); Teks("Salaman dulu, yuk.", 22, warna = Warna.Gelap); Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Tombol("Main lagi", { babak++ }, warna = Color(0xFFE6F1F3), tepi = Color(0xFFB9D0D5), tinta = Warna.Gelap); Tombol("Lanjut", lanjut, utama = true) } } }
        } }
}
@Composable
private fun PanelBalap(tingkat: Int, warna: Color, nama: String, jalan: Boolean, modifier: Modifier, benar: () -> Unit) {
    var ke by remember { mutableIntStateOf(0) }; var tahan by remember { mutableStateOf(false) }; val x = remember(ke) { Soal.buat(tingkat, { Isi.hewan(it).nama }) }; val hp = LokalUkuran.current == Ukuran.HP; val goyang = remember { Animatable(0f) }; val lingkup = rememberCoroutineScope()
    LaunchedEffect(tahan) { if (tahan) { delay(1400); tahan = false } }
    Column(modifier.background(warna).padding(if (hp) 14.dp else 24.dp, 12.dp).offset(x = goyang.value.dp), Arrangement.spacedBy(12.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Teks(x.teks, if (hp) 21 else 27, tebal = true, warna = Color.White, rata = TextAlign.Center)
        x.pilihan.chunked(2).forEach { b -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { b.forEach { n -> Timbul({ if (jalan && !tahan) { if (n == x.jawab) { benar(); ke++ } else { tahan = true; lingkup.launch { for (g in listOf(-10f, 9f, -6f, 0f)) goyang.animateTo(g, tween(80)) } } } }, Modifier.weight(1f).height(if (hp) 60.dp else 82.dp).alpha(if (tahan) .45f else 1f), Color.White, Color.Black.copy(alpha = .3f), 16.dp, ket = "$nama ${x.tulis(n)}") { Teks(x.tulis(n), if (x.rupiah || hp) 26 else 34, tebal = true, warna = Warna.Gelap) } } } }
        Teks(if (tahan) "Belum pas, tunggu sebentar." else " ", 18, warna = Color.White)
    }
}

/* ---------- video hewan ---------- */
/** Satu video pendek dan tebakannya. [n] artinya banyaknya gerakan, urutan pemenang, atau sebab sedihnya. */
class Klip(val jenis: String, val hewan: List<String>, val n: Int, val tempat: String, val ramai: Boolean) {
    val detik get() = when (jenis) { "lompat" -> 1.1f + n * .58f; "putar" -> 1.1f + n * .72f; "lewat" -> 5.2f; "balap" -> 5.6f; else -> 5f }
    val tanya get() = when (jenis) { "lompat" -> "Tadi dia melompat berapa kali?"; "putar" -> "Tadi dia berputar berapa kali?"; "lewat" -> "Hewan apa yang lewat nomor dua?"; "balap" -> "Siapa yang menang balapannya?"; else -> "Kenapa dia sedih?" }
    val judul get() = Isi.hewan(hewan[0]).nama.let { when (jenis) { "lompat" -> "$it lompat-lompat"; "putar" -> "$it berputar-putar"; "lewat" -> "Siapa yang lewat?"; "balap" -> "Balapan hewan!"; else -> "$it lagi main, lalu..." } }
    val jawab get() = when (jenis) { "lewat" -> hewan[1]; "balap" -> hewan[n]; "sedih" -> SEBAB[n].second; else -> "$n" }
    companion object {
        val SEBAB = listOf("eskrim" to "Es krimnya jatuh.", "balon" to "Balonnya pecah.", "bola" to "Bolanya hanyut.")
        private val PEMAIN = listOf("kucing", "bebek", "kambing", "katak", "pinguin", "gajah", "harimau", "burunghantu", "badak", "beruang", "orangutan", "kepiting", "komodo", "semut")
        fun acak(kelas: Int): List<Klip> = listOf("lompat", "putar", "lewat", "balap", "sedih").shuffled().take(3).map { j -> val tambah = (kelas - 1) * 2
            Klip(j, PEMAIN.shuffled().take(4), when (j) { "lompat" -> Random.nextInt(3, 6) + tambah; "putar" -> Random.nextInt(2, 5) + tambah / 2; else -> Random.nextInt(3) }, if (j == "sedih") "pantai" else listOf("taman", "lapangan", "pantai").random(), kelas > 1) }
    }
}
@Composable
fun MainVideo(daftar: List<Klip>, terjeda: Boolean, bintang: () -> Unit, lanjut: () -> Unit) { var r by remember { mutableIntStateOf(0) }; key(r) { SatuVideo(daftar[r], r, daftar.size, terjeda, bintang) { if (r < daftar.lastIndex) r++ else lanjut() } } }
@Composable
private fun SatuVideo(x: Klip, ke: Int, dari: Int, terjeda: Boolean, bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; var putaran by remember { mutableIntStateOf(0) }; val waktu = remember { mutableFloatStateOf(0f) }; var tanya by remember { mutableStateOf(false) }; val salah = remember { mutableStateListOf<String>() }; var benar by remember { mutableStateOf(false) }; val jeda = rememberUpdatedState(terjeda)
    LaunchedEffect(putaran) { tanya = false; waktu.floatValue = 0f; if (putaran == 0 && ke == 0) { s.ucap("Tonton baik-baik. Nanti ada tebakannya."); delay(2700) } else { s.diam(); delay(350) }
        var lalu = 0L; var bunyi = 0; while (waktu.floatValue < x.detik) withFrameNanos { t -> if (lalu != 0L && !jeda.value) waktu.floatValue += minOf((t - lalu) / 1e9f, .1f); lalu = t; val mulai = when (x.jenis) { "lompat" -> .5f + bunyi * .58f; "putar" -> .5f + bunyi * .72f; else -> 99f }; if (bunyi < x.n && waktu.floatValue >= mulai) { bunyi++; s.nada(Suara.KETUK) } }
        tanya = true; s.ucap(x.tanya) }
    Dua(Color(0xFF12242B), { Box(if (LokalUkuran.current == Ukuran.LEBAR) Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars).padding(start = 28.dp, end = 10.dp, top = 18.dp, bottom = 18.dp).clip(RoundedCornerShape(26.dp)) else Modifier.fillMaxSize()) { Adegan(x) { waktu.floatValue }
        Row(Modifier.align(Alignment.TopStart).padding(14.dp).background(Color.Black.copy(alpha = .5f), RoundedCornerShape(12.dp)).padding(14.dp, 5.dp)) { Teks("Video ${ke + 1} dari $dari", 18, tebal = true, warna = Color.White) }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = .5f)).padding(18.dp, 8.dp), Arrangement.spacedBy(8.dp)) { Teks(x.judul, 24, tebal = true, warna = Color.White); Canvas(Modifier.fillMaxWidth().height(6.dp)) { val r = CornerRadius(3.dp.toPx()); drawRoundRect(Color.White.copy(alpha = .4f), cornerRadius = r); drawRoundRect(Warna.Kuning, size = Size(size.width * (waktu.floatValue / x.detik).coerceIn(0f, 1f), size.height), cornerRadius = r) } }
        if (benar) Kertas(banyak = 40) } }) {
        if (!tanya) { Teks("Tonton baik-baik.", 38, tebal = true); Teks("Nanti ada tebakannya.", 24) }
        else { Teks(x.tanya, 34, tebal = true)
            fun pilih(v: String) { if (benar || v in salah) return; if (v == x.jawab) { benar = true; bintang(); s.nada(Suara.BENAR); s.ucap("Tepat! Matamu tajam.") } else { salah += v; s.nada(Suara.LEMBUT); s.ucap("Belum tepat. Putar videonya sekali lagi, yuk.") } }
            when (x.jenis) {
                "lompat", "putar" -> { val angka = remember { val a = (x.n - Random.nextInt(0, 4)).coerceAtLeast(1); List(4) { "${a + it}" } }; Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { angka.forEach { v -> PilihVideo(v, v in salah, benar && v == x.jawab, Modifier.weight(1f).height(92.dp), ::pilih) { Teks(v, 38, tebal = true) } } } }
                "lewat", "balap" -> { val h = remember { x.hewan.take(3).shuffled() }; Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { h.forEach { v -> PilihVideo(v, v in salah, benar && v == x.jawab, Modifier.weight(1f), ::pilih) { Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { GambarHewan(v, Modifier.fillMaxWidth().aspectRatio(1f)); Teks(Isi.hewan(v).nama.substringBefore(" sumatra"), 19, tebal = true, rata = TextAlign.Center) } } } } }
                else -> Klip.SEBAB.forEach { (_, v) -> PilihVideo(v, v in salah, benar && v == x.jawab, Modifier.fillMaxWidth().heightIn(min = 72.dp), ::pilih) { Teks(v, 24, Modifier.padding(18.dp, 8.dp), tebal = true) } }
            }
            if (benar) Tombol(if (ke + 1 < dari) "Berikutnya" else "Lanjut", lanjut, utama = true) else Tombol("Putar lagi", { s.nada(Suara.KETUK); putaran++ }, ikon = "play", ukuran = 20, tinggi = 56.dp) }
    }
}
@Composable
private fun PilihVideo(nilai: String, salah: Boolean, benar: Boolean, modifier: Modifier, pilih: (String) -> Unit, isi: @Composable () -> Unit) = Timbul({ pilih(nilai) }, modifier.alpha(if (salah) .35f else 1f), if (benar) LokalWarna.current.daunTipis else LokalWarna.current.tipis, sudut = 18.dp, rata = salah || benar, ket = "Pilih $nilai") { isi() }

/** Adegan video. Semua letak dihitung dari detiknya saja, jadi bisa diputar ulang persis sama. */
@Composable
private fun Adegan(x: Klip, t: () -> Float) = BoxWithConstraints(Modifier.fillMaxSize()) { val l = maxWidth; val h = maxHeight; val d = min(l, h) * .5f; Tempat(x.tempat, Modifier.fillMaxSize(), Alignment.BottomCenter)
    @Composable fun Pemain(id: String, ukuran: Dp, gambar: String = "hewan_$id", gerak: androidx.compose.ui.graphics.GraphicsLayerScope.(Float, Float, Float) -> Unit) = Lukisan(gambar, Modifier.size(ukuran).graphicsLayer { gerak(t(), l.toPx(), h.toPx()) })
    when (x.jenis) {
        "lompat", "putar" -> {
            if (x.ramai) Pemain(x.hewan[1], d * .42f) { s, w, y -> translationX = -size.width + (w + 2 * size.width) * ((s - 1f) / 2.6f).coerceIn(0f, 1f); translationY = y * .4f - abs(sin(s * 9)) * size.height * .1f }
            Pemain(x.hewan[0], d) { s, w, y -> val sela = if (x.jenis == "lompat") .58f else .72f; val u = ((s - .5f) / sela); val jalan = u >= 0 && u < x.n; val f = if (jalan) u - u.toInt() else 0f
                translationX = (w - size.width) / 2; translationY = y * .84f - size.height
                if (x.jenis == "lompat") { translationY -= sin(f * PI.toFloat()) * y * .3f; val tekan = if (jalan) (1 - sin(f * PI.toFloat())) * .07f else 0f; scaleX = 1 + tekan; scaleY = 1 - tekan; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 1f) } else rotationZ = f * f * (3 - 2 * f) * 360 } }
        "lewat" -> x.hewan.take(3).forEachIndexed { i, id -> Pemain(id, d * .8f) { s, w, y -> val u = (s - .3f - i * 1.35f) / 1.9f; translationX = -size.width + (w + size.width) * u.coerceIn(0f, 1f); translationY = y * .84f - size.height - abs(sin(s * 10 + i)) * size.height * .09f; rotationZ = sin(s * 10 + i) * 4; alpha = if (u in 0f..1f) 1f else 0f } }
        "balap" -> { Canvas(Modifier.fillMaxSize()) { val q = size.height * .56f / 14; for (i in 0 until 14) for (j in 0..1) drawRect(if ((i + j) % 2 == 0) Color.White else Warna.Gelap, Offset(size.width * .86f + j * q, size.height * .3f + i * q), Size(q, q)) }
            x.hewan.take(3).forEachIndexed { i, id -> Pemain(id, d * .5f) { s, w, y -> val juara = i == x.n; val lama = if (juara) 4.4f else 5f + ((i + x.n) % 3) * .25f; val u = ((s - .4f) / (lama - .4f)).coerceIn(0f, 1f); val p = if (juara) u * u * (.35f + .65f * u) else (sin(u * 1.45f) * .93f); translationX = (w * .86f - size.width * .55f) * p; translationY = y * (.26f + i * .19f) - abs(sin(s * 11 + i * 2)) * size.height * .08f } } }
        else -> { val (benda, _) = Klip.SEBAB[x.n]; val saat = 2.3f
            Pemain(x.hewan[0], d) { s, w, y -> val senang = s < saat; translationX = (w - size.width) * .42f; translationY = y * .84f - size.height - if (senang) abs(sin(s * 7)) * size.height * .12f else 0f; if (!senang) { val u = ((s - saat - .5f) / .6f).coerceIn(0f, 1f); rotationZ = 8 * u; scaleY = 1 - .07f * u; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 1f) } }
            Pemain("", d * .5f, "benda_$benda") { s, w, y -> val u = ((s - saat) / .7f).coerceAtLeast(0f); val x0 = (w - d.toPx()) * .42f + d.toPx() * .74f; val y0 = y * .84f - d.toPx() * .95f
                when (benda) { "eskrim" -> { translationX = x0 + u.coerceAtMost(1f) * size.width * .3f; translationY = minOf(y0 + u * u * y * .5f, y * .86f - size.height * .62f); rotationZ = 165 * u.coerceAtMost(1f) }
                    "balon" -> { translationX = x0; translationY = y0 - size.height * .5f - sin(s * 3) * 8; val b = 1 + u * 1.6f; scaleX = b; scaleY = b; alpha = if (u > .35f) 0f else 1f }
                    else -> { val v = ((s - saat) / 2.4f).coerceIn(0f, 1f); translationX = x0 + v * w * .28f; translationY = y0 + size.height * .9f - v * y * .34f; rotationZ = s * 160; val b = 1 - v * .55f; scaleX = b; scaleY = b } } }
            Canvas(Modifier.fillMaxSize()) { val s = t(); val mata = Offset((size.width - d.toPx()) * .42f + d.toPx() * .62f, size.height * .84f - d.toPx() * .62f); if (benda == "balon" && s in saat + .2f..saat + .75f) { val u = (s - saat - .2f) / .55f; val c = Offset(mata.x + d.toPx() * .4f, mata.y - d.toPx() * .42f); for (i in 0 until 10) { val a = i * PI.toFloat() / 5; drawCircle(Warna.Merah, 8.dp.toPx() * (1 - u), Offset(c.x + cos(a) * d.toPx() * .3f * u, c.y + sin(a) * d.toPx() * .3f * u)) } }
                if (s > saat + .8f) for (i in 0..2) { val u = ((s * .9f + i / 3f) % 1f); drawCircle(Color(0xFF4FA6D8), 6.dp.toPx() * (1 - u * .4f), Offset(mata.x + (if (i == 1) -d.toPx() * .16f else 0f), mata.y + u * d.toPx() * .45f), alpha = 1 - u) } } }
    }
}

/* ---------- kartu hewan ---------- */
/** Koleksi kartu. Yang belum didapat hanya terlihat bayangannya. */
@Composable
fun KoleksiHewan() { val k = LokalKemajuan.current; val s = LokalSuara.current; val w = LokalWarna.current; val u = LokalUkuran.current; val punya = k.kartuHewan.map { it.drop(2) }; var buka by remember { mutableStateOf<Hewan?>(null) }; val kolom = when (u) { Ukuran.LEBAR -> 8; Ukuran.TEGAK -> 5; Ukuran.HP -> 3 }
    // Kepala album: berapa hewan sudah ketemu, dengan batang kemajuan supaya terasa seperti koleksi.
    Column(Modifier.fillMaxWidth().background(Color(0xFFFFF1CC), RoundedCornerShape(24.dp)).padding(20.dp, 16.dp), Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Teks("Kartu hewan", 28, tebal = true, warna = Warna.Gelap); Teks("${punya.size} dari ${Isi.hewan.size}", 20, tebal = true, warna = Warna.Gelap) }
        Box(Modifier.fillMaxWidth().height(14.dp).background(Color(0xFFEBD49A), RoundedCornerShape(7.dp))) { if (punya.isNotEmpty()) Box(Modifier.fillMaxWidth(punya.size / Isi.hewan.size.toFloat()).fillMaxHeight().background(Warna.Kuning, RoundedCornerShape(7.dp))) }
    }
    // Kartu dikelompokkan menurut tempat tinggalnya, tiap kelompok punya warnanya sendiri, seperti halaman buku stiker.
    val kelompok = listOf("Laut dan pantai" to setOf("laut", "sungai", "es"), "Hutan dan gua" to setOf("hutan", "gua"), "Sawah, taman, dan rumah" to setOf("darat", "sawah", "taman", "rumah", "kandang"))
    kelompok.forEach { (judul, tempat) -> val daftar = Isi.hewan.filter { it.tempat in tempat || (judul.startsWith("Sawah") && kelompok.none { k -> it.tempat in k.second }) }; if (daftar.isEmpty()) return@forEach
        val warnaK = latar(daftar.first().tempat); val pucat = warnaK.copy(alpha = .28f).compositeOver(w.halaman)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Box(Modifier.size(16.dp).background(warnaK, CircleShape)); Teks(judul, 22, Modifier.weight(1f), tebal = true); Teks("${daftar.count { it.id in punya }} dari ${daftar.size}", 18, warna = w.tinta2) }
        daftar.sortedBy { it.id !in punya }.chunked(kolom).forEach { b -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { b.forEach { h -> val ada = h.id in punya
            Timbul({ s.nada(Suara.KETUK); buka = h; s.ucap(h.fakta) }, Modifier.weight(1f), if (ada) warnaK else pucat, if (ada) Color.Black.copy(alpha = .22f) else warnaK.copy(alpha = .5f).compositeOver(w.halaman), 18.dp, aktif = ada, ket = if (ada) h.nama else "Belum didapat") { Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { GambarHewan(h.id, Modifier.fillMaxWidth().aspectRatio(1f), if (ada) null else ColorFilter.tint(warnaK.copy(alpha = .6f).compositeOver(pucat))); Teks(if (ada) h.nama.substringBefore(" sumatra") else "?", 17, tebal = true, warna = if (ada) Warna.Gelap else w.tinta2, rata = TextAlign.Center) } } }
            repeat(kolom - b.size) { Spacer(Modifier.weight(1f)) } } }
    }
    buka?.let { h -> Dialog({ s.diam(); buka = null }) { KartuHewan(h) { s.diam(); buka = null } } } }
@Composable
fun KartuHewan(h: Hewan, tombol: String = "Tutup", tekan: () -> Unit) { val s = LokalSuara.current
    Column(Modifier.widthIn(max = 460.dp).clip(RoundedCornerShape(28.dp)).background(Color.White).padding(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(20.dp)).background(latar(h.tempat)), Alignment.Center) { GambarHewan(h.id, Modifier.fillMaxHeight(.92f).aspectRatio(1f)) }
        Teks(h.nama, 32, tebal = true, warna = Warna.Gelap); Row(Modifier.padding(horizontal = 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { TombolSuara("Dengar faktanya") { s.ucap(h.fakta) }; Teks(h.fakta, 22, Modifier.weight(1f), warna = Warna.Gelap) }
        Tombol(tombol, tekan, Modifier.fillMaxWidth(), utama = true) } }

/* ---------- pilihan kelas ---------- */
@Composable
fun LayarKelas(selesai: () -> Unit) { val k = LokalKemajuan.current; val s = LokalSuara.current; val w = LokalWarna.current; val u = LokalUkuran.current; UcapSaatMuncul(Unit, "Kamu kelas berapa?")
    val isi = listOf(Triple(1, "penyu", "Cerita singkat, berhitung sampai 20"), Triple(2, "lumba", "Berhitung sampai 100, mulai perkalian"), Triple(3, "harimau", "Cerita baru, perkalian dan pembagian"))
    val kartu: @Composable (Triple<Int, String, String>, Modifier) -> Unit = { (n, h, ket), m -> val kini = k.kelas == n
        Timbul({ s.nada(Suara.BENAR); s.diam(); k.pilihKelas(n); selesai() }, m, Color.White, Color(0xFF7FA9B3), 26.dp, ket = "Kelas $n") { val sudah = k.selesaiDiKelas(n); val bawah = if (sudah > 0) "$sudah dari ${Isi.jumlahHari} hari selesai" else ket
            if (u == Ukuran.HP) Row(Modifier.fillMaxWidth().padding(16.dp, 8.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { GambarHewan(h, Modifier.size(104.dp)); Column { Teks("Kelas $n", 36, tebal = true, warna = if (kini) Warna.Merah else Warna.Gelap); Teks(bawah, 19, warna = Warna.Gelap) } }
            else Column(Modifier.fillMaxWidth().padding(18.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) { GambarHewan(h, Modifier.fillMaxWidth(.8f).aspectRatio(1f)); Teks("Kelas $n", 38, tebal = true, warna = if (kini) Warna.Merah else Warna.Gelap); Teks(bawah, 20, warna = Warna.Gelap, rata = TextAlign.Center) } } }
    Column(Modifier.fillMaxSize().background(w.langit).windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars).verticalScroll(rememberScrollState()).padding(24.dp), Arrangement.spacedBy(20.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Teks("Kamu kelas berapa?", 48, tebal = true, rata = TextAlign.Center)
        if (u == Ukuran.HP) isi.forEach { kartu(it, Modifier.fillMaxWidth()) } else Row(Modifier.widthIn(max = 1080.dp), Arrangement.spacedBy(24.dp)) { isi.forEach { kartu(it, Modifier.weight(1f)) } }
        Teks("Bisa diganti kapan saja. Kemajuan tiap kelas disimpan sendiri-sendiri.", 20, rata = TextAlign.Center) } }
