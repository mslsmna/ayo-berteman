package id.ayoberteman

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Satu pembeli di warung. bayar = 0 kalau dia membawa uang pas. */
class Pesanan(val hewan: String, val isi: List<Makanan>, val bayar: Int) {
    val total = isi.sumOf { HARGA.getValue(it.id) }
    /** Yang ditanyakan: jumlah belanjanya, atau kembaliannya kalau uangnya lebih. */
    val jawab get() = if (bayar > 0) bayar - total else total
    val ucapan get() = isi.mapIndexed { i, m -> if (i == 0) "Aku mau ${m.kecil}." else "Sama ${m.kecil}, ya." }
}
val Makanan.kecil get() = nama.replaceFirstChar { it.lowercase() }
/** Harga dalam ribuan rupiah, mendekati harga jajanan sebenarnya. */
val HARGA = mapOf("seblak" to 10, "corndog" to 8, "dimsum" to 10, "esteh" to 5, "bakso" to 12, "sate" to 15, "martabak" to 20, "donat" to 3, "takoyaki" to 10, "mipedas" to 10, "ayamgoreng" to 10, "kerupuk" to 1, "semangka" to 5, "eskrim" to 6, "cilok" to 5, "piscok" to 4, "cokelat" to 18, "boba" to 9, "burger" to 12, "kentang" to 8, "durian" to 20, "cabai" to 1, "nasigoreng" to 12, "telurgulung" to 4)

/** Menyusun satu kali jualan: enam dagangan, lalu empat pembeli yang pesanannya makin panjang. */
object Dagang {
    private val PANJANG = listOf(listOf(1, 1, 2, 2), listOf(1, 2, 2, 3), listOf(2, 2, 3, 3)); private val PALING = listOf(20, 50, 100)
    fun dagangan(punya: List<String>, kelas: Int, r: Random = Random): List<Makanan> { val layak = Isi.makanan.filter { it.id != "cabai" && (kelas > 1 || HARGA.getValue(it.id) <= 10) }; val (ada, belum) = layak.partition { it.id in punya }; return (ada.shuffled(r) + belum.sortedBy { HARGA.getValue(it.id) }).take(6) }
    fun pembeli(dagangan: List<Makanan>, hewan: List<String>, kelas: Int, r: Random = Random): List<Pesanan> = PANJANG[kelas - 1].mapIndexed { i, n -> var isi: List<Makanan>
        do isi = dagangan.shuffled(r).take(n) while (isi.sumOf { HARGA.getValue(it.id) } > PALING[kelas - 1])
        val total = isi.sumOf { HARGA.getValue(it.id) }; Pesanan(hewan[i % hewan.size], isi, if (kelas == 3 && i > 0) listOf(10, 20, 50, 100).first { it > total } else 0) }
    fun pilihan(jawab: Int, r: Random = Random) = ((listOf(1, -1, 2, -2, 10, -10).shuffled(r).map { jawab + it } + listOf(jawab + 3, jawab + 4)).filter { it > 0 && it != jawab }.distinct().take(2) + jawab).shuffled(r)
}

private enum class Tahap { PESAN, HITUNG, PULANG, GANTI, BILANG, DAPAT }

/** Anaknya jadi penjual: dengar pesanan, ambilkan, lalu hitung. Di akhir gantian, dia yang memesan. */
@Composable
fun MainJualan(terjeda: Boolean, lanjut: () -> Unit) { val b = LokalBunyi.current; var ronde by remember { mutableIntStateOf(0) }; var hasil by remember { mutableStateOf<Pair<Int, Int>?>(null) }; val k = LokalKemajuan.current
    LaunchedEffect(terjeda) { b.musik(if (terjeda) null else "musik_pulau", .3f) }
    hasil?.let { (uang, bintang) -> Laris(uang, bintang, { hasil = null; ronde++ }, lanjut) } ?: key(ronde) { Jaga { uang, bintang -> k.habisJualan(bintang); hasil = uang to bintang } }
}

@Composable
private fun Jaga(tutup: (Int, Int) -> Unit) {
    val k = LokalKemajuan.current; val s = LokalSuara.current; val b = LokalBunyi.current; val hp = LokalUkuran.current == Ukuran.HP; val lingkup = rememberCoroutineScope(); val u = Isi.ucapan
    val dagangan = remember { Dagang.dagangan(k.makanan, k.kelasPakai) }; val pembeli = remember { val punya = k.pemain.shuffled(); Dagang.pembeli(dagangan, (punya + (Isi.hewan.map { it.id } - punya.toSet()).shuffled()).take(4), k.kelasPakai) }
    var ke by remember { mutableIntStateOf(0) }; var tahap by remember { mutableStateOf(Tahap.PESAN) }; val nampan = remember { mutableStateListOf<Makanan>() }; var balon by remember { mutableStateOf(listOf<String>()) }; var bantu by remember { mutableStateOf(false) }; val salah = remember { mutableStateListOf<Int>() }
    var uang by remember { mutableIntStateOf(0) }; var bintang by remember { mutableIntStateOf(0) }; var pesananku by remember { mutableStateOf<Makanan?>(null) }; val jalan = remember { Animatable(1f) }; val lompat = remember { Animatable(0f) }; val geleng = remember { Animatable(0f) }
    val gantian = tahap >= Tahap.GANTI; val kini = pembeli[minOf(ke, pembeli.lastIndex)]; val hewan = if (gantian) k.hewanPilih else kini.hewan; val pilihan = remember(ke) { Dagang.pilihan(kini.jawab) }
    val diam by remember { derivedStateOf { jalan.value == 0f } }
    // Hewannya dibaca saat itu juga, karena di tengah gerakan pembelinya bisa sudah berganti.
    fun bilang(vararg t: String) { balon = t.toList(); s.ucapTinggi(tinggiSuara(if (tahap >= Tahap.GANTI) k.hewanPilih else pembeli[minOf(ke, pembeli.lastIndex)].hewan), *t) }
    suspend fun riang() { lompat.animateTo(1f, tween(150)); lompat.animateTo(0f, spring(dampingRatio = .35f, stiffness = 260f)) }
    suspend fun datang() { jalan.snapTo(1f); b.main("lompat", .6f); jalan.animateTo(0f, tween(900, easing = FastOutSlowInEasing)) }

    LaunchedEffect(ke) { if (ke >= pembeli.size) return@LaunchedEffect; nampan.clear(); salah.clear(); bantu = false; balon = emptyList(); if (ke == 0) { s.ucap("Kamu yang jaga warung. Dengar pesanannya, lalu ambilkan."); delay(3600) }; datang(); bilang(u.getValue("wdatang"), *kini.ucapan.toTypedArray()) }
    fun pulang() { tahap = Tahap.PULANG; uang += kini.total; b.main("bintang"); nampan.clear(); lingkup.launch { bilang(u.getValue(if (ke % 2 == 0) "wbayar" else "wenak")); riang(); delay(1700); jalan.animateTo(-1f, tween(700)); if (ke == pembeli.lastIndex) { ke++; tahap = Tahap.GANTI; balon = emptyList(); datang(); bilang(u.getValue("wganti")) } else { ke++; tahap = Tahap.PESAN } } }
    fun antar() { if (nampan.map { it.id }.sorted() == kini.isi.map { it.id }.sorted()) { bintang += if (bantu) 1 else 3; b.main("hati"); lingkup.launch { riang() }; if (k.kelasPakai < 3 && kini.isi.size == 1) pulang() else { tahap = Tahap.HITUNG; balon = emptyList(); s.ucap(if (kini.bayar > 0) "Berapa kembaliannya?" else "Berapa semuanya?") } }
        else { bantu = true; b.main("tabrak", .4f); nampan.retainAll { m -> kini.isi.any { it.id == m.id } }; bilang(u.getValue("wsalah"), *kini.ucapan.toTypedArray()); lingkup.launch { for (x in 0 until 5) geleng.animateTo(if (x % 2 == 0) 1f else -1f, tween(90)); geleng.animateTo(0f, tween(90)) } } }

    Column(Modifier.fillMaxSize().background(Color(0xFFC98A4B)).windowInsetsPadding(WindowInsets.navigationBars)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().background(Color(0xFFFFD98E))) { Warung(0.dp); val d = if (hp) minOf(maxHeight * .62f, maxWidth * .7f) else minOf(maxHeight * .92f, maxWidth * .42f); val lebar = maxWidth
            HewanNgomong(hewan, balon, Modifier.align(if (hp) Alignment.BottomCenter else Alignment.BottomStart).padding(start = if (hp) 0.dp else lebar * .08f).size(d).graphicsLayer { val j = jalan.value; translationX = j * lebar.toPx(); translationY = size.height * .07f - lompat.value * 34.dp.toPx() - abs(sin(j * 14f)) * 26.dp.toPx() * minOf(1f, abs(j) * 6); rotationZ = geleng.value * 4 + sin(j * 14f) * 5; transformOrigin = TransformOrigin(.5f, 1f) })
            if (balon.isNotEmpty() && diam) Column(Modifier.align(if (hp) Alignment.TopCenter else Alignment.CenterEnd).padding(if (hp) 14.dp else 24.dp).padding(top = if (hp && !gantian) 46.dp else 0.dp).widthIn(max = if (hp) 420.dp else lebar * .46f), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                Column(Modifier.background(Color.White, RoundedCornerShape(26.dp)).padding(20.dp, 14.dp), Arrangement.spacedBy(8.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) { Teks((if (tahap == Tahap.PESAN) kini.ucapan else balon).joinToString(" "), if (hp) 28 else 32, Modifier.weight(1f, false), tebal = true, warna = Warna.Gelap); if (tahap == Tahap.PESAN) TombolSuara("Dengar pesanannya lagi") { bilang(*kini.ucapan.toTypedArray()) } }
                    // Salamnya cukup terdengar, yang ditulis pesanannya saja. Gambarnya baru muncul kalau sempat keliru.
                    if (bantu && tahap == Tahap.PESAN) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { kini.isi.forEach { Lukisan("makan_${it.id}", Modifier.size(if (hp) 52.dp else 72.dp)) } } } }
            if (!gantian) Row(Modifier.align(Alignment.TopStart).padding(16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Uang(uang, if (hp) 18 else 22) }
        }
        Box(Modifier.fillMaxWidth().heightIn(min = if (hp) 330.dp else 300.dp).padding(horizontal = if (hp) 12.dp else 28.dp, vertical = 14.dp), Alignment.Center) { when (tahap) {
            Tahap.PESAN, Tahap.PULANG -> Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) { Nampan(nampan, if (hp) 58.dp else 84.dp) { b.main("plop", .7f, .8f); nampan.remove(it) }; Tombol("Antar", { antar() }, utama = nampan.isNotEmpty(), aktif = nampan.isNotEmpty() && tahap == Tahap.PESAN && diam, ukuran = 26, tinggi = if (hp) 60.dp else 72.dp) }
                Rak(dagangan, { it !in nampan }) { if (tahap == Tahap.PESAN && nampan.size < 3) { b.main("plop"); nampan += it } } }
            Tahap.HITUNG -> Column(verticalArrangement = Arrangement.spacedBy(if (hp) 12.dp else 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.background(Color.White, RoundedCornerShape(22.dp)).padding(16.dp, 10.dp), Arrangement.spacedBy(if (hp) 8.dp else 16.dp), Alignment.CenterVertically) { kini.isi.forEachIndexed { i, m -> if (i > 0) Teks("+", 30, tebal = true, warna = Warna.Gelap); Column(horizontalAlignment = Alignment.CenterHorizontally) { Lukisan("makan_${m.id}", Modifier.size(if (hp) 58.dp else 84.dp)); Teks("${HARGA[m.id]} ribu", 20, tebal = true, warna = Warna.Gelap) } }
                    if (kini.bayar > 0) { Spacer(Modifier.width(if (hp) 2.dp else 12.dp)); Column(horizontalAlignment = Alignment.CenterHorizontally) { Teks("Bayar", 18, warna = Color(0xFF46616A)); Lembar(kini.bayar, hp) } } }
                Teks(if (kini.bayar > 0) "Berapa kembaliannya?" else "Berapa semuanya?", 32, tebal = true, warna = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(if (hp) 8.dp else 18.dp)) { pilihan.forEach { n -> Tombol("$n ribu", { if (n == kini.jawab) { bintang += if (salah.isEmpty()) 3 else 1; pulang() } else { salah += n; b.main("plop", .7f, .6f); s.ucap("Hitung lagi, pelan-pelan.") } }, warna = Color.White, tepi = Color(0xFF8A5A2B), tinta = Warna.Gelap, aktif = n !in salah, ukuran = if (hp) 22 else 30, tinggi = 72.dp) } } }
            Tahap.GANTI -> Rak(dagangan, { true }) { m -> if (diam) { pesananku = m; tahap = Tahap.BILANG; b.main("plop"); balon = emptyList(); s.ucap(m.pesan) } }
            Tahap.BILANG -> Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) { val t = pesananku!!.pesan
                Row(Modifier.widthIn(max = 820.dp).background(Color.White, RoundedCornerShape(22.dp)).padding(16.dp, 12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { TombolSuara("Dengar") { s.ucap(t) }; Column(Modifier.weight(1f, false)) { Teks("Coba bilang:", 18, warna = Color(0xFF46616A)); Teks(t, 30, tebal = true, warna = Warna.Gelap) } }
                Tombol("Sudah kubilang", { tahap = Tahap.DAPAT; b.main("bintang"); bintang += 4; bilang(u.getValue("wsiap")); lingkup.launch { riang(); delay(2600); tutup(uang, bintang) } }, utama = true, ikon = "mic", ukuran = 26, tinggi = 72.dp) }
            Tahap.DAPAT -> { val m = pesananku!!; val besar = remember { Animatable(.3f) }; LaunchedEffect(Unit) { delay(500); b.main("hati"); besar.animateTo(1f, spring(dampingRatio = .4f, stiffness = 220f)) }; Lukisan("makan_${m.id}", Modifier.size(if (hp) 200.dp else 250.dp).graphicsLayer { scaleX = besar.value; scaleY = besar.value }, ket = m.nama) }
        } }
    }
}
/** Kalimat memesan yang bisa dipakai di kantin atau warung sungguhan. */
val Makanan.pesan get() = "Permisi, beli $kecil satu, ya."

/** Enam dagangan dengan harganya. */
@Composable
private fun Rak(isi: List<Makanan>, ada: (Makanan) -> Boolean, ambil: (Makanan) -> Unit) { val hp = LokalUkuran.current == Ukuran.HP
    Column(Modifier.widthIn(max = if (LokalUkuran.current == Ukuran.LEBAR) 960.dp else 540.dp), Arrangement.spacedBy(8.dp)) { isi.chunked(if (LokalUkuran.current == Ukuran.LEBAR) 6 else 3).forEach { baris -> Row(horizontalArrangement = Arrangement.spacedBy(if (hp) 8.dp else 14.dp)) { baris.forEach { m -> val masih = ada(m)
        Timbul({ ambil(m) }, Modifier.weight(1f).height(if (hp) 118.dp else 168.dp), if (masih) Color.White else Color(0xFFE8D3B4), Color(0xFF8A5A2B), 20.dp, aktif = masih, ket = "Ambil ${m.nama}") { Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.weight(1f)) { if (masih) Lukisan("makan_${m.id}", Modifier.fillMaxHeight()) }; Teks(m.nama, if (hp) 16 else 17, tebal = true, warna = Warna.Gelap, rata = TextAlign.Center); Teks("${HARGA[m.id]} ribu", 16, warna = Color(0xFF46616A)) } } } } } } }

/** Nampan dengan tiga tempat. Yang keliru diketuk lagi supaya kembali ke rak. */
@Composable
private fun Nampan(isi: List<Makanan>, sisi: androidx.compose.ui.unit.Dp, kembali: (Makanan) -> Unit) = Row(Modifier.background(Color(0xFF8A5A2B), RoundedCornerShape(24.dp)).padding(8.dp), Arrangement.spacedBy(6.dp)) { repeat(3) { i -> val m = isi.getOrNull(i)
    Box(Modifier.size(sisi).background(if (m == null) Color(0xFF9F6D39) else Color(0xFFFFF4DD), RoundedCornerShape(18.dp)).then(if (m != null) Modifier.clickable(onClickLabel = "Kembalikan") { kembali(m) }.semantics { contentDescription = "Kembalikan ${m.nama}" } else Modifier), Alignment.Center) { if (m != null) Lukisan("makan_${m.id}", Modifier.fillMaxSize(.86f)) } } }

@Composable
private fun Uang(ribu: Int, ukuran: Int) = Row(Modifier.background(Color.White, RoundedCornerShape(18.dp)).padding(14.dp, 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Canvas(Modifier.size(28.dp, 20.dp)) { drawRoundRect(Color(0xFF3E9B63), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())); drawCircle(Color(0xFFDCF1E0), size.height * .28f) }; Teks("$ribu ribu", ukuran, tebal = true, warna = Warna.Gelap) }
/** Selembar uang mainan. */
@Composable
private fun Lembar(ribu: Int, hp: Boolean) = Box(Modifier.size(if (hp) 82.dp else 120.dp, if (hp) 46.dp else 64.dp).background(Color(0xFF3E9B63), RoundedCornerShape(8.dp)).padding(4.dp).border(2.dp, Color(0xFFBFE5C9), RoundedCornerShape(5.dp)), Alignment.Center) { Teks("$ribu ribu", if (hp) 16 else 22, tebal = true, warna = Color.White) }

@Composable
private fun Laris(uang: Int, dapat: Int, lagi: () -> Unit, lanjut: () -> Unit) { val k = LokalKemajuan.current; val s = LokalSuara.current; val b = LokalBunyi.current; val hp = LokalUkuran.current == Ukuran.HP; var bukaHewan by remember { mutableStateOf(false) }
    if (bukaHewan) { HewanBaru { bukaHewan = false }; return }
    LaunchedEffect(Unit) { b.main("menang"); delay(500); s.ucap("Warungmu laris!") }
    Box(Modifier.fillMaxSize().background(Color(0xFFFFD98E))) { Kertas()
        Column(Modifier.align(Alignment.Center).widthIn(max = 620.dp).padding(20.dp), Arrangement.spacedBy(if (hp) 12.dp else 16.dp), Alignment.CenterHorizontally) { Lukisan("hewan_${k.hewanPilih}", Modifier.size(if (hp) 150.dp else 200.dp)); Teks("Warungmu laris!", 40, tebal = true, warna = Warna.Gelap, rata = TextAlign.Center)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) { Uang(uang, 26); Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Ikon("star", 38.dp, null); Teks("+$dapat", 32, tebal = true, warna = Warna.Gelap) } }
            TabunganHewan(); if (k.bisaBuka) Tombol("Buka hewan baru!", { s.diam(); bukaHewan = true }, Modifier.fillMaxWidth(), utama = true, ukuran = 26, tinggi = 72.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { Tombol("Buka lagi", { s.diam(); lagi() }, warna = Color.White); Tombol("Lanjut", { s.diam(); lanjut() }, utama = !k.bisaBuka) } } } }
