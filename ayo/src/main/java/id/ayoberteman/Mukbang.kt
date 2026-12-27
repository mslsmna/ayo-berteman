package id.ayoberteman

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Letak mulut di gambar hewan: x, y, dan lebarnya, dalam pecahan ukuran gambar. */
private val MULUT = mapOf(
    "gurita" to floatArrayOf(.5f, .57f, .08f), "hiupaus" to floatArrayOf(.82f, .56f, .06f), "pari" to floatArrayOf(.5f, .38f, .06f), "kudalaut" to floatArrayOf(.84f, .3f, .04f), "uburubur" to floatArrayOf(.5f, .47f, .06f), "cumi" to floatArrayOf(.36f, .57f, .05f),
    "lumba" to floatArrayOf(.87f, .475f, .05f), "penyu" to floatArrayOf(.85f, .53f, .05f), "kepiting" to floatArrayOf(.5f, .65f, .08f), "ikanbadut" to floatArrayOf(.85f, .57f, .05f), "gajah" to floatArrayOf(.765f, .57f, .055f), "harimau" to floatArrayOf(.71f, .505f, .06f),
    "orangutan" to floatArrayOf(.5f, .475f, .07f), "badak" to floatArrayOf(.845f, .6f, .055f), "rangkong" to floatArrayOf(.76f, .42f, .06f), "beruang" to floatArrayOf(.5f, .43f, .06f), "komodo" to floatArrayOf(.87f, .53f, .05f), "jerapah" to floatArrayOf(.875f, .265f, .045f),
    "pinguin" to floatArrayOf(.5f, .455f, .05f), "burunghantu" to floatArrayOf(.5f, .545f, .05f), "katak" to floatArrayOf(.5f, .615f, .13f), "semut" to floatArrayOf(.79f, .48f, .035f), "lebah" to floatArrayOf(.79f, .585f, .045f), "labalaba" to floatArrayOf(.5f, .65f, .045f),
    "buaya" to floatArrayOf(.83f, .63f, .07f), "ular" to floatArrayOf(.655f, .3f, .05f), "kelelawar" to floatArrayOf(.5f, .455f, .05f), "kucing" to floatArrayOf(.5f, .53f, .065f), "kambing" to floatArrayOf(.845f, .45f, .045f), "bebek" to floatArrayOf(.87f, .36f, .05f),
)
/** Yang besar bersuara berat, yang kecil melengking. */
fun tinggiSuara(hewan: String) = when (hewan) { "gajah", "hiupaus" -> .8f; "badak", "buaya", "beruang" -> .84f; "harimau", "komodo", "orangutan" -> .88f; "jerapah", "pari" -> .93f; "semut" -> 1.32f; "lebah" -> 1.26f; "ikanbadut", "kudalaut", "labalaba" -> 1.18f; "bebek", "kucing", "katak", "pinguin" -> 1.1f; else -> 1f }
/** Tiap hewan punya dua makanan kesukaan yang tetap, jadi bisa dihafal. */
private fun kesukaan(hewan: String): List<String> { val i = Isi.hewan.indexOfFirst { it.id == hewan }; val m = Isi.makanan.filter { it.id != "cabai" }; return listOf(m[(i * 5 + 3) % m.size].id, m[(i * 7 + 11) % m.size].id) }

/** Makanan di meja: dari daftar, atau gambar buatan anaknya sendiri. */
class Hidang(val id: String, val nama: String, val rasa: String, val gambar: ImageBitmap, val sendiri: Boolean = false) { var hilang by mutableStateOf(false) }

/** Gambar makanan buatan sendiri, disimpan di perangkat. Yang terbaru di depan. */
object Gambarku {
    private fun map(ctx: Context) = File(ctx.filesDir, "gambarku").apply { mkdirs() }
    fun semua(ctx: Context) = map(ctx).listFiles()?.sortedByDescending { it.name }.orEmpty()
    fun simpan(ctx: Context, b: Bitmap) { File(map(ctx), "%013d.png".format(System.currentTimeMillis())).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }; semua(ctx).drop(12).forEach { it.delete() } }
    fun buka(f: File): ImageBitmap? = try { BitmapFactory.decodeFile(f.path)?.asImageBitmap() } catch (e: Exception) { null }
}

private enum class Babakan { PILIH, GAMBAR, MAKAN, KENYANG }
private class Remah(var x: Float, var y: Float, var vx: Float, var vy: Float, var umur: Float, val warna: Color, val r: Float)
/** Satu obrolan pendek di tengah makan. */
private enum class Obrol { SUKA, RASA, HEWAN, KABAR, RUMAH }

@Composable
fun MainMukbang(gambarDulu: Boolean, terjeda: Boolean, lanjut: () -> Unit) { val k = LokalKemajuan.current; val b = LokalBunyi.current; var babak by remember { mutableStateOf(if (gambarDulu) Babakan.GAMBAR else Babakan.PILIH) }; var ronde by remember { mutableIntStateOf(0) }; var dapat by remember { mutableIntStateOf(0) }
    LaunchedEffect(terjeda) { b.musik(if (terjeda) null else "musik_pulau", .34f) }
    when (babak) {
        Babakan.PILIH -> PilihHewan("Siapa yang mau dikasih makan?", null, "Kasih makan") { k.pilihHewan(it); babak = Babakan.MAKAN }
        Babakan.GAMBAR -> GambarMakanan(if (ronde == 0) null else ({ babak = Babakan.MAKAN })) { babak = if (ronde == 0) Babakan.PILIH else Babakan.MAKAN; ronde++ }
        Babakan.MAKAN -> key(ronde) { MejaMakan(k.hewanPilih, terjeda, { ronde = maxOf(1, ronde); babak = Babakan.GAMBAR }) { n -> dapat = n; k.habisMukbang(n); babak = Babakan.KENYANG } }
        Babakan.KENYANG -> Kenyang(k.hewanPilih, dapat, { ronde++; babak = Babakan.PILIH }, lanjut)
    }
}

/** Rak hewan. Yang sudah dipunyai bisa dipilih, yang belum hanya bayangannya. */
@Composable
fun PilihHewan(judul: String, sakti: Boolean?, tombol: String, awal: String = LokalKemajuan.current.hewanPilih, warna: Color = Warna.Merah, ucapan: String = "Pilih hewanmu!", bawah: @Composable () -> Unit = {}, pilih: (String) -> Unit) {
    val k = LokalKemajuan.current; val s = LokalSuara.current; val b = LokalBunyi.current; val hp = LokalUkuran.current == Ukuran.HP; val punya = k.pemain; var kini by remember { mutableStateOf(awal.takeIf { it in punya } ?: punya[0]) }; val gulir = rememberScrollState()
    UcapSaatMuncul(judul, ucapan); val sisi = if (hp) 150.dp else 196.dp
    if (!hp) { PanggungHewan(judul, sakti, tombol, punya, kini, warna, bawah, { id -> kini = id; b.main("plop"); if (sakti == true) s.ucap(saktinya(id).ucapan) }) { b.main("plop"); pilih(kini) }; return }
    Column(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFCFEAF1), Color(0xFFFFF3DC)))).windowInsetsPadding(WindowInsets.navigationBars).padding(vertical = if (hp) 12.dp else 18.dp), Arrangement.SpaceEvenly, Alignment.CenterHorizontally) {
        Teks(judul, 36, Modifier.padding(horizontal = 20.dp), tebal = true, warna = Warna.Gelap, rata = TextAlign.Center)
        Row(Modifier.fillMaxWidth().horizontalScroll(gulir).padding(horizontal = if (hp) 16.dp else 40.dp), Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            punya.forEach { id -> val ya = id == kini; val h = Isi.hewan(id); val lompat = remember { Animatable(0f) }; LaunchedEffect(ya) { if (ya) { lompat.animateTo(1f, tween(140)); lompat.animateTo(0f, spring(dampingRatio = .35f, stiffness = 300f)) } }
                Column(Modifier.width(sisi).shadow(if (ya) 10.dp else 0.dp, RoundedCornerShape(28.dp)).background(if (ya) Warna.Terpilih else Warna.Sumur, RoundedCornerShape(28.dp)).then(if (ya) Modifier.border(5.dp, warna, RoundedCornerShape(28.dp)) else Modifier).clickable(onClickLabel = "Pilih") { kini = id; b.main("plop"); if (sakti == true) s.ucap(saktinya(id).ucapan) }.semantics { contentDescription = "Pilih ${h.nama}" }.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Lukisan("hewan_$id", Modifier.size(sisi * .78f).graphicsLayer { translationY = -lompat.value * 26.dp.toPx(); transformOrigin = TransformOrigin(.5f, 1f); scaleY = 1 + lompat.value * .07f }); Teks(h.nama, 20, tebal = true, warna = Warna.Gelap, rata = TextAlign.Center); if (sakti == true) Teks(saktinya(id).nama, 16, warna = Color(0xFF46616A), rata = TextAlign.Center) } }
            (Isi.hewan.map { it.id } - punya.toSet()).take(3).forEach { id -> Column(Modifier.width(sisi * .8f).alpha(.7f).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Lukisan("hewan_$id", Modifier.size(sisi * .6f), saring = ColorFilter.tint(Color(0xFF8FB3BD))); Teks("?", 24, tebal = true, warna = Color(0xFF46616A)) } }
        }
        TabunganHewan(Modifier.widthIn(max = 460.dp).padding(horizontal = 20.dp)); bawah()
        Tombol(tombol, { b.main("plop"); pilih(kini) }, Modifier.width(if (hp) 260.dp else 340.dp), utama = true, warna = warna, tepi = if (warna == Warna.Merah) null else Color(0xFF2C5F92), ikon = "play", ukuran = 28, tinggi = 74.dp)
    }
}
/** Tablet: hewan terpilih berdiri besar di panggung kiri, pilihan hewan di kanan, tombolnya di bawah pilihan. */
@Composable
private fun PanggungHewan(judul: String, sakti: Boolean?, tombol: String, punya: List<String>, kini: String, warna: Color, bawah: @Composable () -> Unit, ganti: (String) -> Unit, mulai: () -> Unit) { val w = LokalWarna.current; val h = Isi.hewan(kini)
    val lompat = remember { Animatable(0f) }; LaunchedEffect(kini) { lompat.snapTo(0f); lompat.animateTo(1f, tween(140)); lompat.animateTo(0f, spring(dampingRatio = .35f, stiffness = 300f)) }
    Row(Modifier.fillMaxSize().background(w.halaman).windowInsetsPadding(WindowInsets.navigationBars)) {
        Box(Modifier.weight(1f).fillMaxHeight().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFCFEAF1), Color(0xFFFFF3DC)))), Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(340.dp, 320.dp), Alignment.BottomCenter) {
                    Canvas(Modifier.size(300.dp, 56.dp)) { drawOval(Color(0x22000000)) }
                    Lukisan("hewan_$kini", Modifier.padding(bottom = 22.dp).size(280.dp).graphicsLayer { translationY = -lompat.value * 34.dp.toPx(); transformOrigin = TransformOrigin(.5f, 1f); scaleY = 1 + lompat.value * .07f }, ket = h.nama)
                }
                Teks(h.nama, 40, tebal = true, warna = Warna.Gelap, rata = TextAlign.Center)
                if (sakti == true) Teks(saktinya(kini).nama, 20, warna = Color(0xFF46616A), rata = TextAlign.Center)
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(40.dp, 28.dp), Arrangement.spacedBy(22.dp, Alignment.CenterVertically)) {
            Teks(judul, 32, tebal = true, warna = w.tinta)
            val semua = punya + (Isi.hewan.map { it.id } - punya.toSet()).take(3)
            semua.chunked(4).forEach { baris -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                baris.forEach { id -> val ada = id in punya; val ya = id == kini; val nama = Isi.hewan(id).nama
                    Box(Modifier.weight(1f).aspectRatio(1f).background(if (ya) Warna.Terpilih else if (ada) Warna.Sumur else w.tipis, RoundedCornerShape(24.dp)).border(if (ya) 4.dp else 1.dp, if (ya) warna else w.garis, RoundedCornerShape(24.dp)).then(if (ada) Modifier.clickable(onClickLabel = "Pilih") { ganti(id) }.semantics { contentDescription = "Pilih $nama" } else Modifier).padding(10.dp), Alignment.Center) {
                        if (ada) Lukisan("hewan_$id", Modifier.fillMaxSize()) else { Lukisan("hewan_$id", Modifier.fillMaxSize(.8f).alpha(.6f), saring = ColorFilter.tint(Color(0xFFC9BBA4))); Teks("?", 28, tebal = true, warna = w.tinta2) }
                    } }
                repeat(4 - baris.size) { Spacer(Modifier.weight(1f)) } } }
            TabunganHewan(); bawah()
            Tombol(tombol, mulai, Modifier.fillMaxWidth(), utama = true, warna = warna, tepi = if (warna == Warna.Merah) null else Color(0xFF2C5F92), ikon = "play", ukuran = 28, tinggi = 74.dp)
        }
    } }
/** Berapa bintang lagi sampai hewan berikutnya terbuka. */
@Composable
fun TabunganHewan(modifier: Modifier = Modifier) { val k = LokalKemajuan.current; if (k.kartuHewan.size >= Isi.hewan.size) return; val isi = (k.tabungan / k.hargaHewan.toFloat()).coerceIn(0f, 1f)
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Ikon("star", 30.dp, null); Canvas(Modifier.weight(1f).height(20.dp)) { val r = CornerRadius(size.height / 2); drawRoundRect(Color(0xFFE3D6C1), cornerRadius = r); if (isi > 0) drawRoundRect(Warna.Kuning, size = Size(maxOf(size.height, size.width * isi), size.height), cornerRadius = r) }; Teks("${minOf(k.tabungan, k.hargaHewan)}/${k.hargaHewan}", 20, tebal = true, warna = Warna.Gelap) } }

/** Hewan yang mulutnya ikut bergerak waktu mengucapkan salah satu [kalimat]. */
@Composable
fun HewanNgomong(hewan: String, kalimat: List<String>, modifier: Modifier) { val s = LokalSuara.current; val m = MULUT[hewan] ?: floatArrayOf(.5f, .5f, .06f)
    Box(modifier) { Lukisan("hewan_$hewan", Modifier.fillMaxSize(), ket = Isi.hewan(hewan).nama); Canvas(Modifier.fillMaxSize()) { val a = if (s.kalimat != null && s.kalimat in kalimat) s.mulut * .8f else 0f; if (a > .06f) mulut(m, a) } } }
private fun DrawScope.mulut(m: FloatArray, a: Float) { val r = size.width * m[2]; val o = Offset(size.width * m[0], size.height * m[1]); val t = r * (.25f + 1.15f * a); drawOval(Color(0xFF5B1A1C), Offset(o.x - r * 1.15f, o.y - t), Size(r * 2.3f, t * 2)); drawOval(Color(0xFFE8646A), Offset(o.x - r * .7f, o.y + t * .15f), Size(r * 1.4f, t * .72f)) }

/* ---------- meja makan ---------- */
@Composable
private fun MejaMakan(hewan: String, terjeda: Boolean, menggambar: () -> Unit, kenyang: (Int) -> Unit) {
    val ctx = LocalContext.current; val k = LokalKemajuan.current; val s = LokalSuara.current; val b = LokalBunyi.current; val lingkup = rememberCoroutineScope(); val hp = LokalUkuran.current == Ukuran.HP; val tinggi = tinggiSuara(hewan); val suka = remember { kesukaan(hewan) }; val m = MULUT[hewan] ?: floatArrayOf(.5f, .5f, .06f)
    fun hidang(id: String) = Isi.makanan(id).let { Hidang(it.id, it.nama, it.rasa, Gambar.muat(ctx, "makan_$id")) }
    val muat = if (hp) 3 else 5; val sisa = remember { ArrayDeque(k.makanan.shuffled()) }
    fun berikut(): Hidang { if (sisa.isEmpty()) sisa += k.makanan.shuffled(); return hidang(sisa.removeFirst()) }
    val meja = remember { mutableStateListOf<Hidang>().apply { Gambarku.semua(ctx).take(if (hp) 1 else 2).forEach { f -> Gambarku.buka(f)?.let { add(Hidang("gambar", "Gambarku", "", it, true)) } }; while (size < muat) add(berikut()) } }
    var dimakan by remember { mutableIntStateOf(0) }; var bintang by remember { mutableIntStateOf(0) }; var sibuk by remember { mutableStateOf(false) }; var rasa by remember { mutableStateOf(' ') }; var balon by remember { mutableStateOf("") }; var obrol by remember { mutableStateOf<Obrol?>(null) }; var haus by remember { mutableStateOf(false) }
    val buka = remember { Animatable(0f) }; val badan = remember { Animatable(0f) }; val getar = remember { Animatable(0f) }; var suap by remember { mutableStateOf<Hidang?>(null) }; val terbang = remember { Animatable(0f) }; var dari by remember { mutableStateOf(Offset.Zero) }; var gigit by remember { mutableIntStateOf(0) }
    val remah = remember { ArrayList<Remah>() }; val tik = remember { mutableLongStateOf(0L) }; val target = 6
    LaunchedEffect(Unit) { var lalu = withFrameNanos { it }; while (true) withFrameNanos { t -> val d = ((t - lalu) / 1e9f).coerceAtMost(.05f); lalu = t; val it2 = remah.iterator(); while (it2.hasNext()) { val r = it2.next(); r.umur -= d; r.vy += 1500 * d; r.x += r.vx * d; r.y += r.vy * d; if (r.umur <= 0) it2.remove() }; tik.longValue = t } }
    fun bilang(kunci: String, vararg lagi: String) { balon = Isi.ucapan.getValue(kunci); s.ucapTinggi(tinggi, balon, *lagi) }
    LaunchedEffect(Unit) { delay(300); bilang(if (k.kaliMukbang == 0) "lapar" else "lapar2") }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFFFFD98E)).windowInsetsPadding(WindowInsets.navigationBars)) {
        val kepadatan = LocalDensity.current; val meja1 = maxHeight * (if (hp) .3f else .33f); val badanD = minOf((maxHeight - meja1) * (if (hp) .74f else .92f), maxWidth * (if (hp) .86f else .5f)); val kiri = (maxWidth - badanD) / 2; val atas = maxHeight - meja1 - badanD * .93f
        val mulut = with(kepadatan) { Offset((kiri + badanD * m[0]).toPx(), (atas + badanD * m[1]).toPx()) }; val sisiPiring = minOf(meja1 * .74f, (maxWidth - 32.dp) / muat - 10.dp)
        fun semburan(n: Int, warna: List<Color>, kuat: Float = 1f) { val p = with(kepadatan) { 1.dp.toPx() }; repeat(n) { val a = Random.nextFloat() * 6.28f; val v = (120 + Random.nextFloat() * 260) * p * kuat; remah += Remah(mulut.x, mulut.y, cos(a) * v, sin(a) * v - 160 * p, .5f + Random.nextFloat() * .5f, warna.random(), (2 + Random.nextFloat() * 5) * p) } }
        /** Terbang ke mulut, digigit tiga kali, lalu hewannya bereaksi menurut rasanya. */
        fun makan(h: Hidang, letak: Offset) { if (sibuk || obrol != null || h.hilang || haus && 'd' !in h.rasa) { if (haus) bilang("minum"); return }; sibuk = true; h.hilang = true; suap = h; dari = letak; gigit = 0; balon = ""
            lingkup.launch { b.main("plop"); terbang.snapTo(0f); launch { buka.animateTo(1f, tween(220)) }; terbang.animateTo(1f, tween(300, easing = FastOutSlowInEasing)); val cair = h.rasa.contains('s') || h.id == "esteh" || h.id == "boba"
                repeat(3) { gigit = it + 1; b.main(if (cair) "sruput" else if ('k' in h.rasa) "kriuk" else "kunyah", .9f, .95f + it * .06f); semburan(if ('k' in h.rasa) 14 else 6, if (h.sendiri) listOf(Warna.Merah, Warna.Kuning, Color(0xFF3E7CB8)) else listOf(Color(0xFFE0A04A), Color(0xFFF6E7C8), Color(0xFFC98A3A)))
                    repeat(if (cair) 1 else 2) { buka.animateTo(.12f, tween(95)); launch { badan.animateTo(1f, tween(80)); badan.animateTo(0f, tween(90)) }; buka.animateTo(.75f, tween(95)) }; if (cair) delay(240) }
                suap = null; buka.animateTo(0f, tween(140)); dimakan++; bintang += 2; val pedas = 'p' in h.rasa; val kesukaannya = h.id in suka
                rasa = if (h.sendiri) 'g' else if (haus && 'd' in h.rasa) 'e' else if (kesukaannya) 'f' else h.rasa.firstOrNull() ?: 'm'
                when (rasa) {
                    'g' -> { bintang += 4; b.main("hati"); bilang("gambar"); semburan(26, listOf(Warna.Merah, Warna.Kuning, Color(0xFFF27FA5)), 1.2f) }
                    'e' -> { haus = false; b.main("dingin"); bilang("segar") }
                    'f' -> { bintang += 3; b.main("hati"); bilang("suka"); semburan(26, listOf(Color(0xFFF27FA5), Warna.Merah), 1.2f) }
                    'p' -> { b.main("api"); bilang("pedas"); semburan(34, listOf(Color(0xFFE5533D), Color(0xFFF28B50), Warna.Kuning), 1.5f); for (x in 0 until 10) getar.animateTo(if (x % 2 == 0) 1f else -1f, tween(55)); getar.animateTo(0f, tween(60)) }
                    'd' -> { b.main("dingin"); bilang("dingin"); for (x in 0 until 12) getar.animateTo(if (x % 2 == 0) .5f else -.5f, tween(38)); getar.animateTo(0f, tween(50)) }
                    'k' -> bilang("kriuk"); 's' -> bilang("kuah"); 'b' -> { bilang("bau"); getar.animateTo(1f, tween(260)); getar.animateTo(-1f, tween(420)); getar.animateTo(0f, tween(260)) }; else -> bilang("manis")
                }
                launch { badan.animateTo(-1f, tween(130)); badan.animateTo(0f, spring(dampingRatio = .35f, stiffness = 240f)) }; delay(if (pedas) 700 else 1150); rasa = ' '; val i = meja.indexOf(h); if (i >= 0) meja[i] = berikut()
                if (dimakan >= target && !haus) { b.main("sendawa", 1f, (2 - tinggi).coerceIn(.6f, 1.3f)); badan.animateTo(1f, tween(160)); badan.animateTo(0f, spring(dampingRatio = .3f, stiffness = 200f)); delay(500); kenyang(bintang); return@launch }
                if (pedas && !kesukaannya) { haus = true; if (meja.none { 'd' in it.rasa }) meja[meja.lastIndex] = hidang(listOf("esteh", "semangka").random()); delay(500); bilang("minum") } else if (dimakan == 2) obrol = if (k.kaliMukbang % 3 == 2) Obrol.KABAR else Obrol.SUKA else if (dimakan == 4) obrol = if (k.kaliMukbang % 2 == 1) Obrol.RUMAH else if (k.kaliMukbang % 4 == 0) Obrol.HEWAN else Obrol.RASA
                sibuk = false } }

        Warung(meja1)
        val goyangHewan = Modifier.offset(kiri, atas).size(badanD).graphicsLayer { transformOrigin = TransformOrigin(.5f, 1f); scaleY = 1 - badan.value * .05f; scaleX = 1 + badan.value * .035f; translationX = getar.value * 9.dp.toPx(); rotationZ = getar.value * if (rasa == 'b') 5f else 1.4f }
        Box(goyangHewan) { val saring = when (rasa) { 'p' -> Color(0xFFE5533D).copy(alpha = .5f); 'd' -> Color(0xFF7FC4E8).copy(alpha = .5f); 'b' -> Color(0xFF9BCB4A).copy(alpha = .4f); else -> null }
            Lukisan("hewan_$hewan", Modifier.fillMaxSize(), saring = saring?.let { ColorFilter.tint(it, BlendMode.SrcAtop) }, ket = Isi.hewan(hewan).nama)
            // Waktu bicara dan mengunyah, mulutnya digambar sendiri di atas gambarnya.
            Canvas(Modifier.fillMaxSize()) { tik.longValue; val a = maxOf(buka.value, if (s.kalimat != null && s.kalimat == balon) s.mulut * .8f else 0f); if (a > .06f) mulut(m, a) } }
        suap?.let { h -> val d = sisiPiring * 1.05f; val px = with(kepadatan) { d.toPx() }; val g = gigit
            Canvas(Modifier.size(d).zIndex(5f).graphicsLayer { val t = terbang.value; val tuju = Offset(mulut.x - px * .32f, mulut.y - px * .3f); translationX = dari.x + (tuju.x - dari.x) * t; translationY = dari.y + (tuju.y - dari.y) * t - sin(t * 3.14f) * 60.dp.toPx(); compositingStrategy = CompositingStrategy.Offscreen; rotationZ = -10 * t }) {
                drawImage(h.gambar, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())); for (i in 0 until g) { val o = GIGITAN[i]; for (q in -1..1) drawCircle(Color.Black, size.width * .2f, Offset(size.width * (o.first + q * .13f), size.height * (o.second + abs(q) * .05f)), blendMode = BlendMode.Clear) } } }
        Canvas(Modifier.fillMaxSize().zIndex(6f)) { tik.longValue; for (r in remah) drawCircle(r.warna, r.r, Offset(r.x, r.y), alpha = (r.umur * 2.4f).coerceIn(0f, 1f)) }

        // Perut kenyang sedikit demi sedikit, digambar sebagai deretan piring.
        Row(Modifier.align(Alignment.TopStart).padding(14.dp).background(Color.White, CircleShape).padding(10.dp, 8.dp), Arrangement.spacedBy(6.dp)) { repeat(target) { i -> Box(Modifier.size(if (hp) 20.dp else 26.dp).background(if (i < dimakan) Warna.Merah else Color(0xFFF3DDB8), CircleShape)) } }
        if (obrol == null) Tombol("Gambar makanan", { s.diam(); menggambar() }, Modifier.align(Alignment.TopEnd).padding(14.dp), warna = Color.White, tepi = Color(0xFFD9A34A), tinta = Warna.Gelap, ukuran = 20, tinggi = 56.dp)
        AnimatedVisibility(balon.isNotEmpty(), Modifier.align(Alignment.TopCenter).padding(top = if (hp) 78.dp else 18.dp, start = if (hp) 16.dp else 240.dp, end = if (hp) 16.dp else 240.dp).zIndex(7f), enter = scaleIn(spring(dampingRatio = .6f, stiffness = 380f), .7f) + fadeIn(), exit = scaleOut(targetScale = .8f) + fadeOut()) { var isi by remember { mutableStateOf(balon) }; if (balon.isNotEmpty()) isi = balon
            Box(Modifier.drawBehind { val x = size.width / 2; drawPath(Path().apply { moveTo(x - 16.dp.toPx(), size.height - 2); lineTo(x + 16.dp.toPx(), size.height - 2); lineTo(x + 6.dp.toPx(), size.height + 20.dp.toPx()); close() }, Color.White) }.background(Color.White, RoundedCornerShape(24.dp)).padding(26.dp, 14.dp)) { Teks(isi, 30, tebal = true, warna = Warna.Gelap, rata = TextAlign.Center) } }

        val yang = obrol
        if (yang == null) Row(Modifier.align(Alignment.BottomCenter).height(meja1).padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { meja.toList().forEach { h -> key(h) { Piring(h, sisiPiring, haus && 'd' in h.rasa) { p -> makan(h, p) } } } }
        else Ngobrol(yang, hewan, Modifier.align(Alignment.BottomCenter).heightIn(min = meja1).fillMaxWidth(), { t -> balon = t; s.ucapTinggi(tinggi, t) }, suka[0]) { bintang += 5; obrol = null; balon = ""; b.main("hati"); semburan(22, listOf(Warna.Kuning, Warna.Merah, Color(0xFFF27FA5))) }
    }
}
/** Letak pojok kiri atas di layar permainan, supaya makanan yang terbang mulai dari tempatnya. */
private fun letakDi(x: LayoutCoordinates): Offset { val dasar = x.parentLayoutCoordinates?.parentLayoutCoordinates ?: x; return dasar.localPositionOf(x, Offset.Zero) }
private val GIGITAN = listOf(.86f to .24f, .7f to .52f, .4f to .5f)

/** Warung malam dengan lampu dan meja kayu. */
@Composable
fun Warung(meja: Dp) = Canvas(Modifier.fillMaxSize()) { val y = size.height - meja.toPx(); val n = 11; val l = size.width / n
    for (i in 0 until n) if (i % 2 == 0) drawRect(Color(0xFFFFE3AC), Offset(i * l, 0f), Size(l, y))
    val p = Path().apply { moveTo(0f, size.height * .02f); for (i in 0 until 5) { val a = size.width * i / 5; quadraticTo(a + size.width * .1f, size.height * .13f, a + size.width * .2f, size.height * .02f) } }; drawPath(p, Color(0xFF7A4B28), style = Stroke(3.dp.toPx()))
    for (i in 0 until 20) { val t = (i % 4 + .5f) / 4; val a = size.width * (i / 4) / 5 + size.width * .2f * t; val yy = size.height * (.02f + .22f * t * (1 - t)); drawCircle(Color(0xFFFFF6D8), 15.dp.toPx(), Offset(a, yy + 11.dp.toPx()), alpha = .55f); drawCircle(listOf(Color(0xFFE5533D), Color(0xFFFFC93C), Color(0xFF3E9B63), Color(0xFF3E7CB8))[i % 4], 7.dp.toPx(), Offset(a, yy + 11.dp.toPx())) }
    drawRect(Color(0xFFC98A4B), Offset(0f, y), Size(size.width, size.height - y)); drawRect(Color(0xFFE0A766), Offset(0f, y), Size(size.width, 16.dp.toPx())); for (i in 1..2) drawRect(Color(0xFFB87839), Offset(0f, y + (size.height - y) * i / 3), Size(size.width, 2.5f.dp.toPx())) }

/** Makanan bisa diketuk atau diseret ke mulutnya. */
@Composable
private fun Piring(h: Hidang, sisi: Dp, ajak: Boolean, makan: (Offset) -> Unit) { val geser = remember { Animatable(Offset.Zero, Offset.VectorConverter) }; val lingkup = rememberCoroutineScope(); var letak by remember { mutableStateOf(Offset.Zero) }; val muncul = remember { Animatable(0f) }; val terkini = rememberUpdatedState(makan)
    LaunchedEffect(Unit) { muncul.animateTo(1f, spring(dampingRatio = .5f, stiffness = 260f)) }; val ajakan = remember { Animatable(0f) }; LaunchedEffect(ajak) { if (ajak) while (true) { ajakan.animateTo(1f, tween(260)); ajakan.animateTo(0f, tween(260)) } else ajakan.snapTo(0f) }
    Box(Modifier.size(sisi).onPlaced { letak = letakDi(it) }.semantics { contentDescription = "Makanan ${h.nama}" }.pointerInput(h) { detectTapGestures { terkini.value(letak + geser.value) } }.pointerInput(h) { detectDragGestures(onDragEnd = { if (geser.value.y < -size.height * .45f) { terkini.value(letak + geser.value); lingkup.launch { delay(400); geser.snapTo(Offset.Zero) } } else lingkup.launch { geser.animateTo(Offset.Zero, spring(dampingRatio = .6f, stiffness = 380f)) } }, onDragCancel = { lingkup.launch { geser.animateTo(Offset.Zero) } }) { c, d -> c.consume(); lingkup.launch { geser.snapTo(geser.value + d) } } }, Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { drawOval(Color(0x33000000), Offset(size.width * .08f, size.height * .74f), Size(size.width * .84f, size.height * .24f)); drawOval(Color.White, Offset(size.width * .06f, size.height * .68f), Size(size.width * .88f, size.height * .25f)); drawOval(Color(0xFFE4EBEE), Offset(size.width * .16f, size.height * .715f), Size(size.width * .68f, size.height * .16f)) }
        if (!h.hilang) androidx.compose.foundation.Image(h.gambar, null, Modifier.fillMaxSize(.86f).graphicsLayer { translationX = geser.value.x; translationY = geser.value.y - size.height * .06f - ajakan.value * 14.dp.toPx(); val x = muncul.value * (1 + ajakan.value * .06f); scaleX = x; scaleY = x }) } }

/* ---------- ngobrol ---------- */
/** Hewannya bertanya, anaknya memilih gambar, mengucapkan satu kalimat, lalu bertanya balik. */
@Composable
private fun Ngobrol(apa: Obrol, hewan: String, modifier: Modifier, hewanBilang: (String) -> Unit, sukanya: String, selesai: () -> Unit) { val k = LokalKemajuan.current; val s = LokalSuara.current; val b = LokalBunyi.current; val hp = LokalUkuran.current == Ukuran.HP; val u = Isi.ucapan
    var kalimat by remember { mutableStateOf<String?>(null) }; var langkah by remember { mutableIntStateOf(0) }; val pilihan = remember { k.makanan.filter { it != "cabai" }.shuffled().take(if (hp) 3 else 4) }; val hewanLain = remember { k.pemain.filter { it != hewan }.shuffled().take(2) + listOf("harimau", "komodo", "hiupaus", "gurita").filter { it != hewan }.shuffled().take(if (hp) 1 else 2) }.distinct()
    LaunchedEffect(Unit) { hewanBilang(u.getValue(when (apa) { Obrol.SUKA -> "tanya"; Obrol.RASA -> "pilih"; Obrol.HEWAN -> "hewan"; Obrol.KABAR -> "kabar"; Obrol.RUMAH -> "rumah" })) }
    val lingkup = rememberCoroutineScope()
    fun jawab(teks: String) { kalimat = teks; langkah = 1; b.main("plop"); if (s.ada(teks)) s.ucap(teks) }
    fun sudah() { when (apa) { Obrol.SUKA -> { langkah = 2; hewanBilang(u.getValue("mau")); lingkup.launch { delay(2600); if (langkah == 2) { langkah = 3; s.ucap("Tanya balik, yuk!", "Kalau kamu suka makan apa?") } } }
        Obrol.RASA -> { langkah = 5; hewanBilang(u.getValue("oke")) }; Obrol.HEWAN -> { langkah = 5; hewanBilang(u.getValue("hewan2")) }; Obrol.KABAR -> { langkah = 5; hewanBilang(u.getValue(if (kalimat?.contains("senang") == true) "senang" else "capek")) }; Obrol.RUMAH -> { langkah = 5; hewanBilang(u.getValue("rumah2")) } }
        if (langkah == 5) lingkup.launch { delay(2600); selesai() } }
    Column(modifier.background(Color(0xFFC98A4B)).padding(16.dp, 14.dp), Arrangement.spacedBy(12.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        @Composable fun kartu(gambar: String, nama: String, tekan: () -> Unit) = Timbul(tekan, Modifier.width(if (hp) 104.dp else 158.dp).height(if (hp) 132.dp else 176.dp), Color.White, Color(0xFF8A5A2B), 22.dp, ket = "Jawab $nama") { Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { SumurGambar(gambar, Modifier.weight(1f).fillMaxWidth()); Teks(nama, 18, tebal = true, warna = Warna.Gelap, rata = TextAlign.Center) } }
        when (langkah) {
            0 -> Row(horizontalArrangement = Arrangement.spacedBy(if (hp) 8.dp else 16.dp)) { when (apa) {
                Obrol.SUKA -> pilihan.forEach { id -> val x = Isi.makanan(id); kartu("makan_$id", x.nama) { jawab(aku(x)) } }
                Obrol.RUMAH -> { pilihan.take(if (hp) 2 else 3).forEach { id -> val x = Isi.makanan(id); kartu("makan_$id", x.nama) { k.catatRumah(id); jawab("${x.nama}.") } }; kartu("ic_chat", "Belum tanya") { langkah = 5; k.catatRumah(""); s.ucap("Tanya satu orang di rumah: suka makan apa?"); lingkup.launch { delay(3600); selesai() } } }
                Obrol.RASA -> { kartu("makan_cabai", "Pedas") { jawab("") ; sudah() }; kartu("makan_donat", "Manis") { jawab(""); sudah() } }
                Obrol.HEWAN -> hewanLain.forEach { id -> kartu("hewan_$id", Isi.hewan(id).nama) { jawab(""); sudah() } }
                Obrol.KABAR -> { kartu("wajah_raka_happy", "Senang") { jawab("Aku lagi senang.") }; kartu("wajah_raka_sad", "Capek") { jawab("Aku lagi capek.") } } } }
            1, 3 -> { val t = if (langkah == 3) "Kalau kamu suka makan apa?" else kalimat.orEmpty()
                Row(Modifier.widthIn(max = 760.dp).background(Color.White, RoundedCornerShape(22.dp)).padding(16.dp, 12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { TombolSuara("Dengar") { s.ucap(t) }; Column(Modifier.weight(1f, false)) { Teks("Coba bilang:", 18, warna = Color(0xFF46616A)); Teks(t, 30, tebal = true, warna = Warna.Gelap) } }
                TombolBilang(t, { b.main("bintang"); if (langkah == 3) { langkah = 4; hewanBilang(u.getValue("jawab")); lingkup.launch { delay(3200); selesai() } } else sudah() }) }
            4 -> { val x = Isi.makanan(sukanya); Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) { Lukisan("makan_$sukanya", Modifier.size(if (hp) 96.dp else 140.dp)); Teks(x.nama, 34, tebal = true, warna = Color.White) } }
            else -> Spacer(Modifier.height(if (hp) 110.dp else 150.dp))
        }
    }
}
private fun aku(x: Makanan) = "Aku suka ${x.nama.replaceFirstChar { it.lowercase() }}!"

/* ---------- selesai ---------- */
@Composable
private fun Kenyang(hewan: String, dapat: Int, lagi: () -> Unit, lanjut: () -> Unit) { val k = LokalKemajuan.current; val s = LokalSuara.current; val b = LokalBunyi.current; val hp = LokalUkuran.current == Ukuran.HP; var bukaHewan by remember { mutableStateOf(false) }
    if (bukaHewan) { HewanBaru { bukaHewan = false }; return }
    LaunchedEffect(Unit) { b.main("menang"); delay(500); s.ucapTinggi(tinggiSuara(hewan), Isi.ucapan.getValue("kenyang")) }
    Box(Modifier.fillMaxSize().background(Color(0xFFFFD98E))) { Kertas()
        Column(Modifier.align(Alignment.Center).widthIn(max = 620.dp).padding(20.dp), Arrangement.spacedBy(if (hp) 12.dp else 16.dp), Alignment.CenterHorizontally) { Lukisan("hewan_$hewan", Modifier.size(if (hp) 170.dp else 220.dp).graphicsLayer { scaleX = 1.12f; transformOrigin = TransformOrigin(.5f, 1f) })
            Teks("${Isi.hewan(hewan).nama} kenyang!", 40, tebal = true, warna = Warna.Gelap, rata = TextAlign.Center); Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Ikon("star", 38.dp, null); Teks("+$dapat", 32, tebal = true, warna = Warna.Gelap) }
            TabunganHewan(); if (k.bisaBuka) Tombol("Buka hewan baru!", { s.diam(); bukaHewan = true }, Modifier.fillMaxWidth(), utama = true, ukuran = 26, tinggi = 72.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { Tombol("Hewan lain", { s.diam(); lagi() }, warna = Color.White); Tombol("Lanjut", { s.diam(); lanjut() }, utama = !k.bisaBuka) } } } }
/** Bayangannya dulu, lalu hewannya muncul. */
@Composable
fun HewanBaru(tutup: () -> Unit) { val k = LokalKemajuan.current; val s = LokalSuara.current; val b = LokalBunyi.current; val h = remember { k.bukaHewan() }; var terang by remember { mutableStateOf(false) }; val besar = remember { Animatable(.6f) }; val hp = LokalUkuran.current == Ukuran.HP
    LaunchedEffect(Unit) { besar.animateTo(.85f, tween(700)); terang = true; b.main("hewanbaru"); besar.animateTo(1f, spring(dampingRatio = .35f, stiffness = 200f)); delay(500); s.ucap("Ada hewan baru!", h.fakta) }
    BoxWithConstraints(Modifier.fillMaxSize().background(Warna.Kuning).windowInsetsPadding(WindowInsets.navigationBars)) { val paling = maxHeight * .4f; if (terang) Kertas()
        Column(Modifier.align(Alignment.Center).padding(20.dp, 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) { Box(Modifier.size(minOf(if (hp) 230.dp else 330.dp, paling)).graphicsLayer { scaleX = besar.value; scaleY = besar.value }.background(Color(0xFF7EC3D3), CircleShape), Alignment.Center) { Lukisan("hewan_${h.id}", Modifier.fillMaxSize(.8f), saring = if (terang) null else ColorFilter.tint(Warna.Gelap)) }
            Teks(if (terang) h.nama else "Siapa ini?", 46, tebal = true, warna = Warna.Gelap); if (terang) { Teks(h.fakta, 24, Modifier.widthIn(max = 620.dp), warna = Warna.Gelap, rata = TextAlign.Center); Row(Modifier.background(Color.White, RoundedCornerShape(16.dp)).padding(18.dp, 8.dp)) { Teks("Waktu lari: ${saktinya(h.id).nama.replaceFirstChar { it.lowercase() }}", 20, tebal = true, warna = Warna.Gelap) }; Tombol("Asyik!", { s.diam(); tutup() }, utama = true, ukuran = 26, tinggi = 72.dp) } else Spacer(Modifier.height(150.dp)) } } }
