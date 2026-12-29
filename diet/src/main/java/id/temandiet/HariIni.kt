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
import androidx.compose.foundation.relocation.bringIntoViewRequester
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

/**
 * Bagian atas selalu satu hal: yang dikerjakan sekarang, lengkap dengan tombolnya. Sisa kalori dan daftar seharian ada di bawahnya.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun LayarHariIni(m: Milik) {
    val h = m.hitung; val c = m.catatan; val arah = LokalArah.current; val w = LokalWarna.current; val v = LocalView.current; val f = h.fase; val hari = hariIni(); val n = h.hariKe(hari); val lingkup = rememberCoroutineScope()
    var kini by remember { mutableFloatStateOf(jamSekarang()) }; LaunchedEffect(Unit) { while (true) { delay(20_000); kini = jamSekarang() } }
    val harian = remember(m) { Harian(h) }; val daftar = harian.tugas(hari); val sekarang = Harian.sekarang(daftar, kini); var pilih by remember(sekarang?.kunci) { mutableStateOf("") }; val tampil = daftar.find { it.kunci == pilih } ?: sekarang
    val menu = h.menuHariIni; val log = c.log(hari); val atas = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    fun centang(x: Tugas) { val ya = !x.selesai; v.getar(ya); when (x.jenis) { Jenis.MAKAN -> c.centangMakan(x.ke, ya, menu.makan[x.ke]); Jenis.LATIHAN -> c.aturGerak(ya); Jenis.BEKAL -> c.aturCek(harian.kunciMasak(hari, x.resep!!), ya); Jenis.MALAM -> c.aturCek(harian.kunciMalam(hari), ya); Jenis.TIMBANG -> arah.lembar = "catat:bb"; Jenis.BELANJA -> { val k = harian.kunciBelanja(x.alamat); if (ya || c.cek(k)) { c.aturCek(k, ya); c.aturCek(harian.kunciBeres(k, hari), ya) } else arah.buka("belanja:${x.alamat}") }
        Jenis.SIAPKAN -> { c.centangSemua(h.adaptif.paket(hari).flatMap { it.ruang }.map { it.kunci }, ya); c.aturCek(harian.kunciBeres("plastik", hari), ya) } }; if (ya) pilih = "" }
    fun lihat(kunci: String) { v.getar(); pilih = kunci; lingkup.launch { atas.bringIntoView() } }
    Column {
        Isi { Row(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 6.dp).bringIntoViewRequester(atas), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { if (n >= 0 && !m.program.tanpaKode) Teks("Hari ke-${n + 1}", ukuran = 13, tebal = true, warna = w.redup); Judul("${hari.hari} ${hari.dayOfMonth} ${hari.bulan}", ukuran = 22) }; TombolAtur() }
            AnimatedContent(tampil?.kunci ?: "", Modifier.fillMaxWidth(), transitionSpec = { (slideInHorizontally(spring(dampingRatio = .9f, stiffness = 320f)) { it / 4 } + fadeIn(tween(220))) togetherWith (slideOutHorizontally(tween(180)) { -it / 6 } + fadeOut(tween(120))) }, label = "sekarang") { k ->
                val x = daftar.find { it.kunci == k }; if (x == null) Beres(harian, daftar, n) else Dikerjakan(m, harian, x, if (x.kunci != sekarang?.kunci) x.pukul else if (kini >= x.mulai) "" else "Berikutnya, ${x.pukul}") { centang(x) } }
        }
        if (n >= 0) {
            val dimakan = menu.makan.filterIndexed { i, _ -> i in log.makan }; val sisa = f.kkal - dimakan.sumOf { it.kkal }; val pas = sisa <= 0 && -sisa <= f.kkal * .08   // angka menu perkiraan, selisih kecil dianggap pas
            val jam = p(m, hari)
            Isi { Ringkasan(f, dimakan, sisa, pas, Modifier.padding(top = 26.dp))
                val stok = tampil?.takeIf { it.jenis == Jenis.MAKAN && !it.selesai }?.let { h.adaptif.stokMakan(hari, it.ke) }.orEmpty()
                if (stok.isNotEmpty()) Kartu(Modifier.padding(top = 14.dp), 16.dp) { Label("Dari stok rumah", Modifier.padding(top = 4.dp)); DaftarStok(m, stok) } }
        }
        Isi {
            if (n < 0) { if (daftar.isNotEmpty()) Kartu(Modifier.padding(top = 26.dp), 16.dp) { Label("Seharian", Modifier.padding(top = 4.dp, bottom = 2.dp)); daftar.forEachIndexed { i, x -> if (i > 0) Garis(); BarisTugas(x, x.kunci == sekarang?.kunci, "", { centang(x) }) { lihat(x.kunci) } } }
                Kartu(Modifier.padding(top = 14.dp), 16.dp) { Label(if (n == -1) "Mulai besok" else "Mulai ${-n} hari lagi", Modifier.padding(top = 4.dp, bottom = 2.dp)); m.program.persiapan.mulai.forEachIndexed { k, p -> if (k > 0) Garis(); BarisPoin(p) }; Garis(); Baris(Ikon.Dapur, "Menu hari pertama") { arah.sub = "menu"; arah.ke("dapur") } } }
            else {
                Kartu(Modifier.padding(top = 14.dp), 16.dp) { Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) { Label("Seharian", Modifier.weight(1f)); Redup(daftar.count { it.selesai }.let { "$it dari ${daftar.size}" }, ukuran = 13) }
                    daftar.forEachIndexed { i, x -> if (i > 0) Garis(); BarisTugas(x, x.kunci == sekarang?.kunci, when (x.jenis) { Jenis.MAKAN -> "${menu.makan[x.ke].kkal}"; Jenis.LATIHAN -> "${m.penghitung.menit} menit"; else -> "" }, { centang(x) }) { lihat(x.kunci) } } }
                Kartu(Modifier.padding(top = 14.dp), 16.dp) { Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.spacedBy(18.dp), Alignment.CenterVertically) { Duga(log.air, Catatan.AIR_TARGET) { c.aturAir(it) }
                    Column(Modifier.weight(1f)) { Label("Air minum"); Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.Bottom) { Angka("${angkaJalan(log.air)}", ukuran = 34); Redup(" / ${Catatan.AIR_TARGET} gelas", Modifier.padding(bottom = 4.dp), 15) } }; TombolBulat(Ikon.Tambah, "Tambah segelas", isi = w.isiLembut) { v.getar(true); c.aturAir(log.air + 1) } } }
            }
            if (h.harusPesan.isNotEmpty()) Kartu(Modifier.padding(top = 14.dp), 16.dp) { h.harusPesan.forEachIndexed { k, o -> if (k > 0) Garis(); Baris(Ikon.Keranjang, "Pesan ${kalimat(o.barang.nama).lowercase()}", kanan = if (o.sisa == 0.0) "habis" else if (o.lagi < 0) "sudah lewat" else if (o.lagi == 0) "hari ini" else "${o.lagi} hari lagi", warna = w.lampu) { arah.lembar = "online:${o.barang.id}" } } }
            Celah(28.dp)
        }
    }
}
private fun jamSekarang() = jam().toLocalTime().let { it.hour + it.minute / 60f }
private fun p(m: Milik, t: LocalDate) = m.program.jamMakan.getValue(m.hitung.kunciJadwal(t)).map { jamAngka(it) }

/** Satu tugas dengan satu tombol utama. `kapan` kosong berarti sekarang waktunya. */
@Composable
private fun Dikerjakan(m: Milik, harian: Harian, x: Tugas, kapan: String, centang: () -> Unit) { val arah = LokalArah.current; val c = m.catatan; val w = LokalWarna.current; val hari = hariIni(); val makan = x.takeIf { it.jenis == Jenis.MAKAN }?.let { m.hitung.menuHariIni.makan.getOrNull(it.ke) }; val masak = x.resep != null && !x.selesai && !c.cek(harian.kunciMasak(hari, x.resep)); val ingatkan = nyalakanPengingat()
    val ikon = when (x.jenis) { Jenis.MAKAN, Jenis.BEKAL -> Ikon.makanan(x.judul); Jenis.TIMBANG -> Ikon.Progres; Jenis.LATIHAN -> Ikon.Latihan; Jenis.BELANJA -> Ikon.Keranjang; Jenis.SIAPKAN -> Ikon.Kotak; Jenis.MALAM -> Ikon.Salju }
    val sekarang = kapan.isEmpty() && !x.selesai; val status = if (x.selesai) "Sudah" else kapan.ifEmpty { "Sekarang" }; val pil = @Composable { Pil(status, latar = if (sekarang) w.lampuLembut else w.b1, warna = if (sekarang) w.lampu else w.redup) }
    val layar = androidx.compose.ui.platform.LocalConfiguration.current; val sesak = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f || layar.screenHeightDp < 640
    val hidangan = x.jenis == Jenis.MAKAN || x.jenis == Jenis.BEKAL; val bergambar = hidangan && !sesak
    Column(Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(24.dp)).background(w.kartu)) {
        if (bergambar) SampulHidangan(x.judul, tinggi = 150.dp) { Box(Modifier.padding(14.dp)) { pil() } }
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = if (bergambar) 16.dp else 18.dp, bottom = 10.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f)) { if (!bergambar) pil(); Judul(x.judul, Modifier.padding(top = if (bergambar) 0.dp else 10.dp), 26, 3)
                val ket = if (x.jenis == Jenis.LATIHAN) "${m.penghitung.menit} menit" else x.ket; if (ket.isNotEmpty()) Redup(ket, Modifier.padding(top = 4.dp), 15)
                if (makan != null && makan.pengganti.isNotEmpty()) Teks("${kalimat(makan.pengganti.removePrefix("@")).lowercase()} nggak ada", Modifier.padding(top = 3.dp), 15, warna = w.lampu) }
            if (hidangan && !bergambar) Hidangan(x.judul, 64.dp) else if (!bergambar) Cap(ikon, 56.dp, w.isiLembut) }
        if (x.sekalian.isNotEmpty() && !x.selesai) Column(Modifier.padding(top = 12.dp), Arrangement.spacedBy(6.dp)) { x.sekalian.forEach { t -> Row { Box(Modifier.padding(top = 8.dp).size(6.dp).background(w.isi, CircleShape)); Teks(t, Modifier.padding(start = 12.dp), 15) } } }
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            when (x.jenis) {
                Jenis.MAKAN -> { if (masak) Tombol("Masak, ${x.menit} menit", Modifier.weight(1f), utama = true) { arah.buka("masak:${x.resep}") } else Tombol(if (x.selesai) "Dimakan" else "Sudah dimakan", Modifier.weight(1f), utama = !x.selesai, ikon = if (x.selesai) Ikon.Cek else null, tekan = centang)
                    TombolBulat(Ikon.Tukar, "Tukar menu", ukuran = 50.dp, aktif = !x.selesai) { arah.lembar = "tukar:${x.ke}" }; TombolBulat(Ikon.Buku, "Rincian dan resep", ukuran = 50.dp) { arah.bukaMakan(m, x.ke) } }
                Jenis.BEKAL -> { Tombol("Masak, ${x.menit} menit", Modifier.weight(1f), utama = !x.selesai) { arah.buka("masak:${x.resep}") }; TombolBulat(Ikon.Buku, "Resepnya") { arah.buka("resep:${x.resep}") } }
                Jenis.TIMBANG -> Tombol(if (x.selesai) "Ubah berat hari ini" else "Catat berat", Modifier.weight(1f), utama = !x.selesai) { arah.lembar = "catat:bb" }
                Jenis.LATIHAN -> Tombol(if (x.selesai) "Lihat latihan" else "Mulai latihan", Modifier.weight(1f), utama = !x.selesai) { arah.ke("gerak") }
                Jenis.BELANJA -> Tombol("Buka daftarnya", Modifier.weight(1f), utama = !x.selesai) { arah.buka("belanja:${x.alamat}") }
                Jenis.SIAPKAN -> Tombol(if (x.selesai) "Lihat isinya" else "Mulai isi", Modifier.weight(1f), utama = !x.selesai) { arah.buka("plastik") }
                Jenis.MALAM -> { Tombol(if (x.selesai) "Beres" else "Sudah", Modifier.weight(1f), utama = !x.selesai, ikon = if (x.selesai) Ikon.Cek else null, tekan = centang); TombolBulat(Ikon.Buku, "Takaran dan caranya") { arah.buka("malam") } }
            } }
        if (!x.selesai) when { x.jenis == Jenis.BEKAL -> TombolTeks("Sudah dimasak", tekan = centang); masak -> TombolTeks("Sudah dimakan", tekan = centang); x.jenis == Jenis.BELANJA -> TombolTeks("Sudah belanja semua", tekan = centang); x.jenis == Jenis.SIAPKAN -> TombolTeks("Sudah diisi semua", tekan = centang); x.jenis == Jenis.TIMBANG -> TombolTeks("Lewati hari ini") { c.aturCek(harian.lewatTimbang(hari), true) }; x.jenis == Jenis.LATIHAN -> TombolTeks("Sudah latihan", tekan = centang)
            x.jenis == Jenis.MALAM && "malam" !in Pengingat.pilihan -> TombolTeks("Ingatkan aku tiap malam") { ingatkan("malam", true) } }
        Celah(6.dp)
    } } }
/** Kartu angka hari ini: cincin kalori di kiri, protein, karbo, dan lemak di kanan. Nadanya netral, lewat sedikit tetap "Pas". */
@Composable
private fun Ringkasan(f: Fase, dimakan: List<Makan>, sisa: Int, pas: Boolean, modifier: Modifier) { val w = LokalWarna.current; val masuk = dimakan.sumOf { it.kkal }; val lewat = sisa < 0 && !pas
    val bagian by animateFloatAsState((masuk / f.kkal.toFloat()).coerceIn(0f, 1f), spring(dampingRatio = 1f, stiffness = Spring.StiffnessLow), label = "cincin")
    Kartu(modifier) { Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) {
        Box(Modifier.size(if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f) 104.dp else 118.dp).semantics(mergeDescendants = true) { contentDescription = if (pas) "Kalori pas dengan target" else if (lewat) "${-sisa} kkal lewat target" else "$sisa kkal tersisa dari ${f.kkal}" }, Alignment.Center) {
            Canvas(Modifier.matchParentSize()) { val t = 9.dp.toPx(); val r = Size(size.width - t, size.height - t); val o = Offset(t / 2, t / 2)
                drawArc(w.b2, 0f, 360f, false, o, r, style = Stroke(t)); if (bagian > 0) drawArc(if (lewat) w.lampu else w.isi, -90f, 360f * bagian, false, o, r, style = Stroke(t, cap = StrokeCap.Round)) }
            Column(horizontalAlignment = Alignment.CenterHorizontally) { Angka(if (pas) "Pas" else ribuan(angkaJalan(abs(sisa))), ukuran = 28, rata = TextAlign.Center); TeksTetap(if (pas) "target" else if (lewat) "kkal lewat" else "kkal sisa", 12, false, w.redup) } }
        Column(Modifier.weight(1f), Arrangement.spacedBy(12.dp)) { listOf(Triple("Protein", dimakan.sumOf { it.protein } to f.protein, w.isi), Triple("Karbo", dimakan.sumOf { it.karbo } to f.karbo, w.kuning), Triple("Lemak", dimakan.sumOf { it.lemak } to f.lemak, w.b5)).forEach { (nama, gt, warna) -> val (g, t) = gt
            Column(Modifier.semantics(mergeDescendants = true) { }) { Row(verticalAlignment = Alignment.Bottom) { Teks(nama, Modifier.weight(1f), 14); Teks("${angkaJalan(g)}", ukuran = 14, tebal = true); Redup(" / $t g", ukuran = 13) }; Batang(if (t > 0) g / t.toFloat() else 0f, Modifier.padding(top = 5.dp).height(5.dp), warna) } } }
    } } }
/** Tidak ada lagi yang ditunggu hari ini, jadi yang ditampilkan awal hari berikutnya. */
@Composable
private fun Beres(harian: Harian, daftar: List<Tugas>, n: Int) = Column(Modifier.fillMaxWidth().padding(top = 16.dp)) { val besok = harian.tugas(hariIni().plusDays(1)).firstOrNull(); val belum = daftar.any { !it.selesai }; Judul(if (daftar.any { it.jenis == Jenis.BELANJA && !it.selesai } && besok?.jenis == Jenis.BELANJA) "Belanjanya besok aja" else if (n < 0 && daftar.isEmpty()) "Belum ada yang perlu dikerjakan" else if (belum) "Cukup buat hari ini" else "Beres buat hari ini", ukuran = 28); if (besok != null) Redup("Besok ${besok.pukul}: ${besok.judul.replaceFirstChar { it.lowercase() }}.", Modifier.padding(top = 5.dp), 16) }
@Composable
private fun BarisTugas(x: Tugas, kini: Boolean, kanan: String, centang: () -> Unit, buka: () -> Unit) { val w = LokalWarna.current
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.ketuk(peran = androidx.compose.ui.semantics.Role.Checkbox, tekan = centang).semantics { contentDescription = "Centang ${x.judul}"; toggleableState = if (x.selesai) androidx.compose.ui.state.ToggleableState.On else androidx.compose.ui.state.ToggleableState.Off }.size(42.dp, 48.dp), Alignment.CenterStart) { Centangan(x.selesai, 25.dp) }
        Row(Modifier.weight(1f).ketuk(tekan = buka).padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { if (x.jenis == Jenis.MAKAN || x.jenis == Jenis.BEKAL) Hidangan(x.judul, 40.dp, redup = x.selesai) else Cap(when (x.jenis) { Jenis.TIMBANG -> Ikon.Progres; Jenis.LATIHAN -> Ikon.Latihan; Jenis.BELANJA -> Ikon.Keranjang; Jenis.SIAPKAN -> Ikon.Kotak; else -> Ikon.Salju }, 40.dp, w.b1, x.selesai); Teks(x.judul, Modifier.weight(1f), tebal = kini, warna = if (x.selesai) w.redup else w.tinta, baris = 3); if (kanan.isNotEmpty()) Redup(kanan, ukuran = 14); Teks(x.pukul, Modifier.width(lebar(42)), 14, baris = 1, tebal = kini, warna = if (kini) w.lampu else w.redup, rata = TextAlign.End) } } }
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
fun LembarMakan(m: Milik, x: Makan, t: LocalDate, i: Int) { val arah = LokalArah.current
    val a = m.hitung.adaptif; val takar = a.takaran(x, t); val pas = m.hitung.selaras.porsi(t) == Porsi.PAS
    Judul(x.nama); (if (pas) x.pendamping.joinToString(", ") else x.judul.split(" + ").drop(2).joinToString(", ")).let { if (it.isNotEmpty()) Redup(it, Modifier.padding(top = 3.dp), miring = true) }; if (x.pengganti.isNotEmpty() && m.hitung.adaptif.stokMakan(t, i).none { it.nama == x.pengganti }) Teks("Menggantikan rencana, karena ${kalimat(x.pengganti.removePrefix("@")).lowercase()} nggak ada.", Modifier.padding(top = 6.dp), 15, warna = LokalWarna.current.lampu)
    Celah(20.dp); EmpatAngka(x.kkal, x.protein, x.karbo, x.lemak)
    // Porsinya sudah disesuaikan, jadi yang ditimbang ditulis per makan.
    if (!pas && takar.isNotEmpty()) { Label("Sekali makan", Modifier.padding(top = 22.dp, bottom = 2.dp)); takar.forEachIndexed { k, (nama, g) -> if (k > 0) Garis(); Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), Arrangement.spacedBy(12.dp)) { Teks(kalimat(nama), Modifier.weight(1f)); Teks("$g g", tebal = true) } } }
    if (x.catatan.isNotEmpty()) Redup(x.catatan, Modifier.padding(top = 18.dp))
    AlasStok(m, m.hitung.adaptif.stokMakan(t, i), Modifier.padding(top = 18.dp))
    val r = m.program.cariResep(x); if (r != null) Tombol("Lihat resep", Modifier.fillMaxWidth().padding(top = 22.dp), utama = true) { arah.lembar = ""; arah.buka("resep:$r:$t") }
}
/** Pengganti yang bahannya ada, untuk hari ini. */
@Composable
fun LembarTukar(m: Milik, i: Int, tutup: () -> Unit) { val a = m.hitung.adaptif; val c = m.catatan; val t = maxOf(hariIni(), m.hitung.mulai); val v = LocalView.current; val pilihan = remember { a.pilihan(t, i) }
    KepalaBagian("Tukar dengan"); if (pilihan.isEmpty()) Redup("Belum ada pilihan lain yang bahannya lengkap.", Modifier.padding(vertical = 16.dp))
    pilihan.forEachIndexed { k, (nomor, x) -> if (k > 0) Garis(); Row(Modifier.fillMaxWidth().ketuk { v.getar(true); c.aturTukar(t, i, nomor); tutup() }.heightIn(min = 64.dp).padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Hidangan(x.nama, 48.dp); Teks(x.nama, Modifier.weight(1f), tebal = true); Redup("${x.kkal}") } }
    val stok = remember { a.pilihanStok(t, i) }
    if (stok.isNotEmpty()) { KepalaBagian("Dari stok rumah", modifier = Modifier.padding(top = 26.dp)); Redup("Pilih kalau barangnya ada di rumah. Menunya langsung ikut.", Modifier.padding(top = 4.dp, bottom = 4.dp), 14)
        stok.forEachIndexed { k, s -> val x = s.makan; if (k > 0) Garis(); Row(Modifier.fillMaxWidth().ketuk { v.getar(true); s.perlu.forEach { a.aturStok(it, true, t) }; c.aturTukar(t, i, s.nomor); tutup() }.heightIn(min = 64.dp).padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Hidangan(x.nama, 48.dp); Column(Modifier.weight(1f)) { Teks(x.nama, tebal = true); if (s.perlu.isNotEmpty()) Redup("Pakai " + s.perlu.map { kalimat(it).lowercase() }.gabung(), ukuran = 14) }; Redup("${x.kkal}") } } }
    if (c.tukar(t, i) != null) { Garis(); TombolTeks("Kembali ke rencana") { c.aturTukar(t, i, null); tutup() } }
}
/**
 * Barang stok rumah dan penggantinya. Satu ketukan mengganti, satu ketukan lagi mengembalikan, lalu menu, resep, dan daftar
 * belanja ikut. Nama barangnya membuka harga dan cara simpannya.
 */
@Composable
fun DaftarStok(m: Milik, daftar: List<MenuAdaptif.Stok>) { val arah = LokalArah.current; val w = LokalWarna.current
    Column(Modifier.fillMaxWidth()) { daftar.forEachIndexed { k, s -> if (k > 0) Garis()
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f).ketuk("Harga dan cara simpan") { arah.lembar = m.hitung.adaptif.alamatStok(s.nama) }.padding(vertical = 10.dp)) { Teks(kalimat(s.nama), ukuran = 15, tebal = true); Teks(s.ket, Modifier.padding(top = 1.dp), 14, warna = if (s.ada) w.redup else w.lampu) }
            TombolStok(m, s.nama, s.ada, s.mengganti, s.tanggal) } } } }
/** Daftar stok di dalam kartu lain: diberi bingkai supaya terbaca sebagai satu kelompok. Alasnya tetap warna kartu, supaya tulisan merah batanya terbaca jelas. */
@Composable
fun AlasStok(m: Milik, daftar: List<MenuAdaptif.Stok>, modifier: Modifier = Modifier) { if (daftar.isNotEmpty()) Box(modifier.fillMaxWidth().border(1.dp, LokalWarna.current.b2, RoundedCornerShape(16.dp)).padding(start = 14.dp, end = 8.dp)) { DaftarStok(m, daftar) } }
/** Tulisannya menyebut yang terjadi kalau diketuk. Letaknya tetap, jadi salah ketuk bisa langsung dibalik. */
@Composable
fun TombolStok(m: Milik, nama: String, ada: Boolean, mengganti: Boolean, t: LocalDate = hariIni()) { val w = LokalWarna.current; val v = LocalView.current
    Box(Modifier.heightIn(min = 48.dp).ketuk { v.getar(true); m.hitung.adaptif.aturStok(nama, !ada, t) }.semantics { contentDescription = if (!ada) "$nama sudah ada" else if (mengganti) "Ganti $nama" else "$nama habis" }, Alignment.Center) {
        Box(Modifier.clip(RoundedCornerShape(50)).background(if (ada) w.kartu else w.isiLembut).border(1.dp, if (ada) w.b3 else w.isiLembut, RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 8.dp)) { Teks(if (!ada) "Sudah ada" else if (mengganti) "Ganti" else "Habis", ukuran = 14, tebal = true, warna = if (ada) w.tinta else w.isi, baris = 1) } } }
