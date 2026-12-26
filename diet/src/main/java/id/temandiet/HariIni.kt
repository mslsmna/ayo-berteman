package id.temandiet

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/** Satu puncak pasang: jam makan dan kalorinya. */
class Puncak(val jam: Float, val kkal: Int, val sudah: Boolean, val nama: String)
fun jamAngka(t: String) = t.split('.', ':').let { it[0].toFloat() + it[1].toFloat() / 60 }

/**
 * Sehari digambar seperti grafik pasang surut. Tiap puncak satu kali makan, tingginya kalori. Garis putus adalah rencana,
 * dan airnya naik di puncak yang sudah dimakan. Ketuk atau geser untuk memilih makan.
 */
@Composable
fun PasangSurut(isi: List<Puncak>, pilih: Int, kini: Float?, modifier: Modifier = Modifier, ubah: (Int) -> Unit) {
    val w = LokalWarna.current; val v = LocalView.current; val tulis = rememberTextMeasurer(); val naik = remember { Animatable(0f) }; LaunchedEffect(Unit) { naik.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    val air = key(isi.size) { isi.map { animateFloatAsState(if (it.sudah) 1f else 0f, spring(dampingRatio = .62f, stiffness = 60f), label = "air") } }
    val tinggi = key(isi.size) { isi.map { animateFloatAsState(it.kkal.toFloat(), spring(stiffness = 90f), label = "tinggi") } }; val sorot by animateFloatAsState(pilih.toFloat(), spring(dampingRatio = .8f, stiffness = 260f), label = "sorot")
    val kecil = gaya(12, FontWeight.Normal, w.redup); val duga = gaya(14, FontWeight.Normal, w.redup, true); val dugaBesar = gaya(17, FontWeight.SemiBold, w.tinta, true)
    val a = (isi.firstOrNull()?.jam ?: 6f) - 1.1f; val b = (isi.lastOrNull()?.jam ?: 20f) + 3f; val terdekat = rememberUpdatedState { x: Float, l: Float -> val j = a + x / l * (b - a); isi.indices.minByOrNull { abs(isi[it].jam - j) } ?: 0 }; val kiniPilih = rememberUpdatedState(pilih)
    Canvas(modifier.semantics { contentDescription = isi.joinToString(". ") { "Jam ${it.jam.toInt()}, ${it.nama}, ${it.kkal} kkal" + if (it.sudah) ", sudah dimakan" else "" } }
        .pointerInput(isi.size) { detectTapGestures { p -> val i = terdekat.value(p.x, size.width.toFloat()); v.getar(); ubah(i) } }
        .pointerInput(isi.size) { detectHorizontalDragGestures { c, _ -> c.consume(); val i = terdekat.value(c.position.x, size.width.toFloat()); if (i != kiniPilih.value) { v.getar(); ubah(i) } } }) {
        val dasar = size.height - 30.dp.toPx(); val atas = 58.dp.toPx(); val muka = dasar - 22.dp.toPx(); val skala = (muka - atas) / maxOf(560f, isi.maxOfOrNull { it.kkal.toFloat() } ?: 0f)
        fun x(j: Float) = (j - a) / (b - a) * size.width
        fun y(px: Float, bobot: (Int) -> Float): Float { val j = a + px / size.width * (b - a); var s = 0f; isi.indices.forEach { i -> val l = if (tinggi[i].value > 300) .92f else .62f; val d = (j - isi[i].jam) / l; if (abs(d) < 4) s += tinggi[i].value * bobot(i) * exp(-d * d / 2) }; return muka - s * skala * naik.value }
        fun jalur(tutup: Boolean, bagi: Float, turun: Float, bobot: (Int) -> Float) = Path().apply { var px = 0f; while (px <= size.width + 4) { val h = muka - (muka - y(px, bobot)) * bagi + turun; if (px == 0f) moveTo(px, minOf(h, size.height)) else lineTo(px, minOf(h, size.height)); px += 4 }; if (tutup) { lineTo(size.width, size.height); lineTo(0f, size.height); close() } }
        val penuh: (Int) -> Float = { 1f }; val terisi: (Int) -> Float = { air[it].value }
        drawPath(jalur(true, 1f, 0f, penuh), w.b1)
        drawPath(jalur(false, 1f, 0f, penuh), w.b4, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 5.dp.toPx()))))
        drawPath(jalur(true, 1f, 0f, terisi), w.b2); drawPath(jalur(true, .76f, 5.dp.toPx(), terisi), w.b3); drawPath(jalur(true, .48f, 11.dp.toPx(), terisi), w.b4)
        drawPath(jalur(false, 1f, 0f, terisi), w.isi, style = Stroke(2.dp.toPx()))
        for (j in listOf(6, 9, 12, 15, 18, 21)) if (j > a + .4f && j < b - .4f) { val t = tulis.measure("$j", kecil); drawText(t, topLeft = Offset(x(j.toFloat()) - t.size.width / 2, size.height - 21.dp.toPx())) }
        if (kini != null && kini > a && kini < b) { val k = x(kini)
            // Garisnya berhenti di sekitar angka, supaya kkal-nya tetap terbaca.
            val sela = isi.indices.map { i -> val px = x(isi[i].jam); val besar = i == pilih; val lebar = (if (besar) 24 else 20).dp.toPx(); val bawah = y(px, penuh) - (if (besar) 18 else 11).dp.toPx(); if (abs(px - k) < lebar) bawah - (if (besar) 28 else 24).dp.toPx() to bawah else 0f to 0f }.filter { it.second > 0 }.sortedBy { it.first }
            var dari = 9.dp.toPx(); (sela + (dasar to dasar)).forEach { (p, q) -> if (p > dari) drawLine(w.lampu, Offset(k, dari), Offset(k, minOf(p, dasar)), 1.5.dp.toPx()); dari = maxOf(dari, q) }
            val s = 5.dp.toPx(); drawPath(Path().apply { moveTo(k - s, 2.dp.toPx()); lineTo(k + s, 2.dp.toPx()); lineTo(k, 2.dp.toPx() + s * 1.5f); close() }, w.lampu) }
        isi.forEachIndexed { i, m -> val px = x(m.jam); val py = y(px, penuh); val dekat = (1 - abs(sorot - i)).coerceIn(0f, 1f); val t = tulis.measure("${tinggi[i].value.toInt()}", if (i == pilih) dugaBesar else duga)
            drawText(t, topLeft = Offset((px - t.size.width / 2).coerceIn(4f, size.width - t.size.width - 4), py - (13 + 7 * dekat).dp.toPx() - t.size.height))
            val r = (5 + 6 * dekat).dp.toPx(); drawCircle(w.latar, r, Offset(px, py)); drawCircle(if (dekat > .5f) w.tinta else if (m.sudah) w.isi else w.b5, r - .9.dp.toPx(), Offset(px, py), style = Stroke(1.8.dp.toPx())); val dalam = if (m.sudah) maxOf(.55f, dekat * .55f) else dekat * .46f; if (dalam > 0) drawCircle(if (m.sudah) w.isi else w.tinta, r * dalam + if (m.sudah && dekat < .5f) 2.dp.toPx() else 0f, Offset(px, py)) }
    }
}

@Composable
fun LayarHariIni(m: Milik) {
    val h = m.hitung; val c = m.catatan; val arah = LokalArah.current; val w = LokalWarna.current; val v = LocalView.current; val f = h.fase; val hari = hariIni(); val n = h.hariKe(hari); val sebelum = n < 0; val lingkup = rememberCoroutineScope()
    val menu = h.menuHariIni; val log = c.log(hari); val dimakan = menu.makan.filterIndexed { i, _ -> i in log.makan }; val sisa = f.kkal - dimakan.sumOf { it.kkal }
    val pas = !sebelum && sisa <= 0 && -sisa <= f.kkal * .08   // angka menu perkiraan, selisih kecil dianggap pas
    val halaman = rememberPagerState(menu.makan.indices.firstOrNull { it !in log.makan } ?: 0) { menu.makan.size }; val jam = m.program.jamMakan.getValue(h.kunciJadwal(maxOf(hari, h.mulai)))
    var kini by remember { mutableFloatStateOf(jamSekarang()) }; LaunchedEffect(Unit) { while (true) { delay(20_000); kini = jamSekarang() } }
    Column {
        Isi { Row(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Judul("${hari.hari} ${hari.dayOfMonth} ${hari.bulan}", Modifier.weight(1f), 20); TombolAtur() }; if (!sebelum) Pekan(m)
            Row(Modifier.fillMaxWidth().padding(top = 18.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }) { Angka(if (pas) "Pas" else ribuan(angkaJalan(abs(sisa)))); Redup(if (sebelum) "kkal sehari" else if (pas) "target hari ini" else if (sisa < 0) "kkal lewat target" else "kkal tersisa", Modifier.padding(top = 5.dp), 16, miring = true) }
                Column(Modifier.width(128.dp).padding(bottom = 3.dp), Arrangement.spacedBy(9.dp)) { listOf(Triple("protein", dimakan.sumOf { it.protein }, f.protein), Triple("karbo", dimakan.sumOf { it.karbo }, f.karbo), Triple("lemak", dimakan.sumOf { it.lemak }, f.lemak)).forEach { (nama, nilai, target) -> Column(Modifier.semantics(mergeDescendants = true) { }) { Row { Redup(nama, Modifier.weight(1f), 13, miring = true); Teks("${angkaJalan(nilai)}", ukuran = 13, tebal = true); Redup("/$target", ukuran = 13) }; Batang(nilai / target.toFloat(), Modifier.padding(top = 3.dp)) } } }
            } }
        PasangSurut(menu.makan.mapIndexed { i, x -> Puncak(jamAngka(jam.getOrElse(i) { "12.00" }), x.kkal, !sebelum && i in log.makan, x.nama) }, halaman.currentPage, if (sebelum) null else kini, Modifier.fillMaxWidth().padding(top = 8.dp).height(222.dp)) { i -> lingkup.launch { halaman.animateScrollToPage(i, animationSpec = spring(dampingRatio = .9f, stiffness = 220f)) } }
        HorizontalPager(halaman, Modifier.fillMaxWidth().padding(top = 18.dp), pageSpacing = 0.dp, verticalAlignment = Alignment.Top) { i -> val x = menu.makan[i]; Isi { KepalaMakan(x, jam.getOrElse(i) { "" }) } }
        val i = halaman.currentPage; val x = menu.makan[i]; val sudah = i in log.makan
        Isi {
            Row(Modifier.padding(top = 16.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                if (sebelum) Spacer(Modifier.weight(1f)) else Tombol(if (sudah) "Dimakan" else "Sudah dimakan", Modifier.weight(1f), utama = !sudah, ikon = if (sudah) Ikon.Cek else null) { v.getar(true); c.centangMakan(i, !sudah, x); if (!sudah) lingkup.launch { delay(750); menu.makan.indices.firstOrNull { it != i && it !in log.makan }?.let { halaman.animateScrollToPage(it, animationSpec = spring(stiffness = 140f)) } } }
                TombolBulat(Ikon.Tukar, "Tukar menu", aktif = !sudah) { arah.lembar = "tukar:$i" }; TombolBulat(Ikon.Buku, "Rincian dan resep") { arah.bukaMakan(m, i) }
            }
            if (sebelum) { KepalaBagian(if (n == -1) "Mulai besok" else "Mulai ${-n} hari lagi", modifier = Modifier.padding(top = 30.dp, bottom = 4.dp)); m.program.persiapan.mulai.forEachIndexed { k, p -> if (k > 0) Garis(); BarisCek(p, c.cek("awal$k")) { c.aturCek("awal$k", it) } } }
            else {
                Row(Modifier.fillMaxWidth().padding(top = 26.dp, bottom = 14.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                    Duga(log.air, Catatan.AIR_TARGET) { c.aturAir(it) }; Column(Modifier.weight(1f)) { Angka("${angkaJalan(log.air)}", ukuran = 32); Redup("gelas air", ukuran = 14, miring = true) }
                    Column(Modifier.weight(1.3f).ketuk { arah.ke("gerak") }) { Teks(h.namaLatihan(hari.dayOfWeek.value - 1), tebal = true); Redup(if (log.gerak) "selesai" else "${m.penghitung.menit} menit", ukuran = 14, miring = true) }; TombolBulat(if (log.gerak) Ikon.Cek else Ikon.Main, "Buka latihan", isi = w.b2) { arah.ke("gerak") }
                }
                val malam = listOfNotNull(h.adaptif.cairkan(hari)?.let { "cairkan $it" }, if (h.adaptif.menu(hari.plusDays(1)).makan[0].judul.startsWith("Overnight")) "rendam oat" else null)
                if (malam.isNotEmpty()) { Garis(); Baris(Ikon.Salju, malam.joinToString(", ").replaceFirstChar { it.uppercase() }, kanan = "21.00") { arah.buka("malam") } }
                h.harusPesan.forEach { o -> Garis(); Baris(Ikon.Keranjang, "Pesan ${kalimat(o.barang.nama).lowercase()}", kanan = if (o.sisa == 0.0) "habis" else if (o.lagi < 0) "sudah lewat" else if (o.lagi == 0) "hari ini" else "${o.lagi} hari lagi", warna = w.lampu) { arah.lembar = "online:${o.barang.id}" } }
            }
            Celah(28.dp)
        }
    }
}
private fun jamSekarang() = jam().toLocalTime().let { it.hour + it.minute / 60f }

@Composable
private fun Pekan(m: Milik) { val h = m.hitung; val c = m.catatan; val w = LokalWarna.current
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.spacedBy(7.dp)) { for (i in 0L..6L) { val t = h.awalMinggu.plusDays(i); val kini = t == hariIni(); val penuh = c.log(t).makan.size / h.adaptif.menu(t).makan.size.toFloat()
        Column(Modifier.weight(1f).clearAndSetSemantics { contentDescription = "${t.hari}${if (kini) ", hari ini" else ""}: ${(penuh * 100).toInt()} persen menu" }, Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) { Batang(penuh, Modifier.height(4.dp)); Teks(t.hari.take(1), ukuran = 12, tebal = kini, warna = if (kini) w.tinta else w.redup) } } } }
@Composable
private fun KepalaMakan(x: Makan, jam: String) = Column(Modifier.fillMaxWidth().heightIn(min = 92.dp)) {
    Row { Redup(x.label.substringBefore(" + "), Modifier.weight(1f)); Redup(jam) }; Judul(x.nama, Modifier.padding(top = 2.dp), 25, 2)
    if (x.pengganti.isNotEmpty()) Teks("${kalimat(x.pengganti.removePrefix("@")).lowercase()} nggak ada", Modifier.padding(top = 3.dp), 15, warna = LokalWarna.current.lampu, miring = true) else if (x.pendamping.isNotEmpty()) Redup(x.pendamping.joinToString(", "), Modifier.padding(top = 3.dp), miring = true, baris = 1) else Redup("${x.protein} g protein", Modifier.padding(top = 3.dp), miring = true)
}
/** Papan duga air: ketuk atau geser sampai garis yang sesuai. */
@Composable
private fun Duga(isi: Int, sampai: Int, ubah: (Int) -> Unit) { val w = LokalWarna.current; val v = LocalView.current; val muka by animateFloatAsState(isi.toFloat(), spring(dampingRatio = .55f, stiffness = 90f), label = "muka"); val kini = rememberUpdatedState(isi)
    Canvas(Modifier.size(62.dp, 104.dp).clip(RoundedCornerShape(10.dp)).background(w.b1).semantics { contentDescription = "Air: $isi dari $sampai gelas"; progressBarRangeInfo = ProgressBarRangeInfo(isi.toFloat(), 0f..sampai.toFloat(), sampai - 1); setProgress { ubah(it.toInt()); true } }
        .pointerInput(Unit) { detectTapGestures { p -> val n = letak(p.y, size.height, sampai); v.getar(true); ubah(if (n == kini.value) n - 1 else n) } }.pointerInput(Unit) { detectVerticalDragGestures { c, _ -> c.consume(); val n = letak(c.position.y, size.height, sampai); if (n != kini.value) { v.getar(); ubah(n) } } }) {
        val sela = 8.dp.toPx(); fun y(n: Float) = size.height - sela - (size.height - 2 * sela) * n / sampai
        val yy = y(muka); val g = 3.dp.toPx() * minOf(1f, muka)
        fun gelombang(geser: Float, dy: Float) = Path().apply { moveTo(0f, size.height); var x = 0f; while (x <= size.width) { lineTo(x, yy + dy + sin(x / size.width * 6.283f + muka * 2.2f + geser) * g); x += 3 }; lineTo(size.width, size.height); close() }
        if (muka > .02f) { drawPath(gelombang(0f, 0f), w.b3); drawPath(gelombang(2f, 7.dp.toPx()), w.b4) }
        for (n in 0..sampai) drawLine(w.tinta.copy(alpha = if (n <= muka + .1f) .9f else .35f), Offset(size.width, y(n.toFloat())), Offset(size.width - (if (n % 5 == 0) 19 else 10).dp.toPx(), y(n.toFloat())), 1.3.dp.toPx())
    } }
private fun letak(y: Float, tinggi: Int, sampai: Int) = (((tinggi - y) / tinggi) * (sampai + .6f)).toInt().coerceIn(0, sampai)

@Composable
fun EmpatAngka(kkal: Int, p: Int, k: Int, l: Int) = Column { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { listOf("$kkal" to "kkal", "$p g" to "protein", "$k g" to "karbo", "$l g" to "lemak").forEach { (a, b) -> AngkaKecil(a, b, Modifier.weight(1f), 24) } }; BatangGizi(p, k, l, Modifier.padding(top = 12.dp)) }
@Composable
fun LembarMakan(m: Milik, x: Makan) { val arah = LokalArah.current
    Judul(x.nama); if (x.pendamping.isNotEmpty()) Redup(x.pendamping.joinToString(", "), Modifier.padding(top = 3.dp), miring = true); if (x.pengganti.isNotEmpty()) Teks("Menggantikan rencana, karena ${kalimat(x.pengganti.removePrefix("@")).lowercase()} nggak ada.", Modifier.padding(top = 6.dp), 15, warna = LokalWarna.current.lampu)
    Celah(20.dp); EmpatAngka(x.kkal, x.protein, x.karbo, x.lemak); if (x.catatan.isNotEmpty()) Redup(x.catatan, Modifier.padding(top = 18.dp))
    val r = m.program.cariResep(x); if (r != null) Tombol("Lihat resep", Modifier.fillMaxWidth().padding(top = 22.dp), utama = true) { arah.lembar = ""; arah.buka("resep:$r") }
}
/** Pengganti yang bahannya ada, untuk hari ini. */
@Composable
fun LembarTukar(m: Milik, i: Int, tutup: () -> Unit) { val a = m.hitung.adaptif; val c = m.catatan; val t = maxOf(hariIni(), m.hitung.mulai); val v = LocalView.current; val pilihan = remember { a.pilihan(t, i) }
    KepalaBagian("Tukar dengan"); if (pilihan.isEmpty()) Redup("Belum ada pilihan lain yang bahannya lengkap.", Modifier.padding(vertical = 16.dp))
    pilihan.forEachIndexed { k, (nomor, x) -> if (k > 0) Garis(); Row(Modifier.fillMaxWidth().ketuk { v.getar(true); c.aturTukar(t, i, nomor); tutup() }.heightIn(min = 64.dp).padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Cap(Ikon.makanan(x.nama), latar = LokalWarna.current.b2); Teks(x.nama, Modifier.weight(1f), tebal = true); Redup("${x.kkal}") } }
    if (c.tukar(t, i) != null) { Garis(); TombolTeks("Kembali ke rencana") { c.aturTukar(t, i, null); tutup() } }
}
