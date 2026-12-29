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

val SUB = listOf("menu" to "Menu", "resep" to "Resep", "belanja" to "Belanja", "siap" to "Siapkan")

/** Empat halaman dapur yang bisa digeser ke samping. */
@Composable
fun LayarDapur(m: Milik) { val arah = LokalArah.current; val w = LokalWarna.current; val lingkup = rememberCoroutineScope(); val halaman = rememberPagerState(SUB.indexOfFirst { it.first == arah.sub }.coerceAtLeast(0)) { SUB.size }
    LaunchedEffect(halaman.settledPage) { arah.sub = SUB[halaman.settledPage].first }; LaunchedEffect(arah.sub) { val i = SUB.indexOfFirst { it.first == arah.sub }; if (i != halaman.currentPage && !halaman.isScrollInProgress) halaman.animateScrollToPage(i) }
    Column(Modifier.fillMaxSize()) {
        Isi { Row(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { val sempit = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 390; Row(Modifier.weight(1f), Arrangement.spacedBy(if (sempit) 14.dp else 20.dp)) { SUB.forEachIndexed { i, (_, nama) -> val warna by animateColorAsState(if (halaman.targetPage == i) w.tinta else w.redup, label = "tab")
            Box(Modifier.ketuk(peran = Role.Tab) { lingkup.launch { halaman.animateScrollToPage(i) } }.semantics { selected = halaman.targetPage == i }.heightIn(min = 48.dp), Alignment.Center) { TeksTetap(nama, if (sempit) 16 else 18, halaman.targetPage == i, warna) } } }; TombolAtur() } }
        HorizontalPager(halaman, Modifier.weight(1f).fillMaxWidth(), beyondViewportPageCount = 0) { i -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { when (SUB[i].first) { "resep" -> KumpulanResep(m); "belanja" -> Belanja(m); "siap" -> Siapkan(m); else -> MenuHarian(m) }; Celah(30.dp) } }
    }
}

/* ---- menu ---- */
@Composable
private fun MenuHarian(m: Milik) {
    val h = m.hitung; val a = h.adaptif; val w = LokalWarna.current; val arah = LokalArah.current; val v = LocalView.current; val awal = h.awalMinggu; var ke by rememberSaveable { mutableIntStateOf(selisih(awal, maxOf(hariIni(), h.mulai)).coerceIn(0, 13)) }; val daftar = rememberLazyListState((ke - 2).coerceAtLeast(0))
    LazyRow(Modifier.fillMaxWidth().padding(top = 12.dp), daftar, PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) { items(14) { i -> val t = awal.plusDays(i.toLong()); val ya = i == ke; val latar by animateColorAsState(if (ya) w.isi else Color.Transparent, label = "hari"); val warna = if (ya) w.diAtasIsi else w.tinta; val beda = t >= hariIni() && a.menu(t).makan.any { it.pengganti.isNotEmpty() }
        Column(Modifier.ketuk(peran = Role.Tab) { v.getar(); ke = i }.width(lebar(50)).clip(RoundedCornerShape(16.dp)).background(latar).padding(vertical = 10.dp).semantics { selected = ya; contentDescription = "${t.hari} ${t.dayOfMonth} ${t.bulan}" }, horizontalAlignment = Alignment.CenterHorizontally) { Teks(t.hari.take(3), Modifier.clearAndSetSemantics { }, 12, warna = if (ya) w.diAtasIsi else w.redup); Angka("${t.dayOfMonth}", Modifier.clearAndSetSemantics { }, 21, warna); Box(Modifier.padding(top = 4.dp).size(4.dp).background(if (beda) w.lampu else if (t == hariIni()) (if (ya) w.diAtasIsi else w.isi) else Color.Transparent, CircleShape)) } } }
    AnimatedContent(ke, transitionSpec = { val s = if (targetState > initialState) 1 else -1; (slideInHorizontally(spring(stiffness = 380f)) { s * it / 7 } + fadeIn(tween(220))) togetherWith (slideOutHorizontally(tween(160)) { -s * it / 9 } + fadeOut(tween(110))) }, label = "hari") { i -> val t = awal.plusDays(i.toLong()); val d = a.menu(t); val beda = d.makan.count { it.pengganti.isNotEmpty() }; val dariBelanja = d.makan.any { it.pengganti.isNotEmpty() && it.pengganti !in a.stokRumah }; val jam = m.program.jamMakan.getValue(h.kunciJadwal(t))
        Isi {
            Kartu(Modifier.padding(top = 18.dp)) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { AngkaLabel(ribuan(d.makan.sumOf { it.kkal }), "kkal", Modifier.weight(1f), 26); AngkaLabel("${d.makan.sumOf { it.protein }} g", "protein", Modifier.weight(1f), 26); AngkaLabel("${d.makan.size}", "kali makan", Modifier.weight(1f), 26) }
                if (beda > 0) Row(Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(w.lampuLembut).then(if (dariBelanja) Modifier.ketuk { arah.sub = "belanja" } else Modifier).padding(horizontal = 14.dp, vertical = 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Icon(Ikon.Tukar, null, Modifier.size(18.dp), tint = w.lampu); Teks(if (beda == 1) "1 menu diganti karena bahannya nggak ada" else "$beda menu diganti karena bahannya nggak ada", Modifier.weight(1f), 14, warna = w.lampu) } }
            Column(Modifier.padding(top = 10.dp), Arrangement.spacedBy(10.dp)) { d.makan.forEachIndexed { k, x -> val beres = c(m, t, k); val stok = a.stokMakan(t, k)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(w.kartu)) { Row(Modifier.fillMaxWidth().ketuk { arah.lembar = "makan:$t:$k" }.padding(10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Hidangan(x.nama, 68.dp, redup = beres)
                    Column(Modifier.weight(1f)) { Teks(listOf(jam.getOrElse(k) { "" }, x.label).filter { it.isNotEmpty() }.joinToString(" · "), ukuran = 13, tebal = true, warna = w.redup, baris = 1); Teks(x.nama, Modifier.padding(top = 2.dp), tebal = true, warna = if (beres) w.redup else w.tinta, baris = 2)
                        if (x.pengganti.isNotEmpty() && stok.none { it.nama == x.pengganti }) Teks("${kalimat(x.pengganti.removePrefix("@")).lowercase()} nggak ada", ukuran = 14, warna = w.lampu) else a.keterangan(x, t).let { if (it.isNotEmpty()) Redup(it, ukuran = 14, baris = 2) } }
                    Column(Modifier.padding(end = 6.dp), horizontalAlignment = Alignment.End) { Teks("${x.kkal}", tebal = true, warna = if (beres) w.redup else w.tinta); Redup("kkal", ukuran = 12) } }
                    AlasStok(m, stok, Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp)) } } }
            if (h.catatanFase.isNotEmpty()) Redup(h.catatanFase, Modifier.padding(top = 14.dp))
        } }
}
private fun c(m: Milik, t: java.time.LocalDate, i: Int) = i in m.catatan.log(t).makan

/* ---- resep ---- */
private val JENIS = listOf("Semua" to "", "Ikan" to "ikan|tuna|cakalang", "Ayam" to "ayam", "Udang" to "udang", "Sapi" to "sapi", "Telur, tahu" to "telur|tahu|omelet", "Minuman" to "*", "Sambal" to "**")
@Composable
private fun KumpulanResep(m: Milik) {
    val p = m.program; val a = m.hitung.adaptif; val arah = LokalArah.current; val w = LokalWarna.current; val v = LocalView.current; var jenis by rememberSaveable { mutableIntStateOf(0) }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = TEPI, vertical = 12.dp), Arrangement.spacedBy(8.dp)) { JENIS.forEachIndexed { i, (nama, _) -> val latar by animateColorAsState(if (i == jenis) w.isi else w.kartu, label = "jenis"); Box(Modifier.ketuk(peran = Role.Tab) { v.getar(); jenis = i }.semantics { selected = i == jenis }.clip(RoundedCornerShape(21.dp)).background(latar).heightIn(min = 42.dp).padding(horizontal = 17.dp), Alignment.Center) { Teks(nama, ukuran = 15, tebal = i == jenis, warna = if (i == jenis) w.diAtasIsi else w.tinta) } } }
    AnimatedContent(jenis, transitionSpec = { fadeIn(tween(200, 60)) togetherWith fadeOut(tween(90)) }, label = "resep") { j -> val lauk = p.lauk.size; val minum = lauk + p.minuman.size; val kata = JENIS[j].second
        val isi = p.semuaResep.withIndex().filter { (i, r) -> when (kata) { "" -> true; "*" -> i in lauk until minum; "**" -> i >= minum; else -> i < lauk && Regex("\\b($kata)\\b", RegexOption.IGNORE_CASE).containsMatchIn(r.judul) } }.sortedBy { (i, r) -> if (i < lauk && !a.bisa(r)) 1 else 0 }.map { (i, _) -> IndexedValue(i, a.resep(i)) }
        Isi { Column(Modifier.padding(top = 4.dp), Arrangement.spacedBy(12.dp)) { isi.chunked(2).forEach { baris -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) { baris.forEach { (i, r) -> val bisa = i >= lauk || a.bisa(r)
            Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(20.dp)).background(w.kartu).ketuk { arah.buka("resep:$i") }) { SampulHidangan(r.judul, tinggi = 118.dp) { if (r.waktu.isNotEmpty()) Pil(r.waktu.replace("menit", "mnt"), Modifier.align(Alignment.TopEnd).padding(10.dp), w.kartu) }
                Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 12.dp).graphicsLayer { alpha = if (bisa) 1f else .55f }) { Teks(kalimat(r.judul), ukuran = 15, tebal = true, baris = 2); if (bisa) Teks("${r.gizi[0]} kkal · ${r.gizi[1]} g protein", Modifier.padding(top = 6.dp), 13, warna = w.redup, baris = 2) else Teks("${kalimat(a.kurang(r.utama) ?: "").lowercase()} nggak ada", Modifier.padding(top = 6.dp), 13, warna = w.lampu) } } }
            if (baris.size == 1) Box(Modifier.weight(1f)) } } } } }
}
@Composable
fun HalamanResep(m: Milik, nomor: Int, t: java.time.LocalDate = hariIni()) { val a = m.hitung.adaptif; val r = a.resep(nomor, t); val w = LokalWarna.current; val v = LocalView.current; val arah = LokalArah.current; val siap = remember { mutableStateListOf<Int>() }
    Isi {
        SampulHidangan(r.judul, Modifier.padding(top = 4.dp).clip(RoundedCornerShape(24.dp)), 190.dp)
        Judul(kalimat(r.judul), Modifier.padding(top = 18.dp), 28); Row(Modifier.padding(top = 8.dp, bottom = 18.dp), Arrangement.spacedBy(8.dp)) { listOf(r.waktu, r.porsi).filter { it.isNotEmpty() }.forEach { Pil(it) } }
        Kartu { EmpatAngka(r.gizi[0], r.gizi[1], r.gizi[2], r.gizi[3]) }
        Tombol("Mulai masak", Modifier.fillMaxWidth().padding(top = 24.dp), utama = true) { arah.buka("masak:$nomor") }
        val stok = a.stokResep(nomor); if (stok.isNotEmpty()) Kartu(Modifier.padding(top = 16.dp), 16.dp) { Label("Dari stok rumah", Modifier.padding(top = 4.dp)); DaftarStok(m, stok) }
        val letak = listOf('p' to if (a.dagingBeku(nomor)) "Dari freezer" else "Sudah di plastik", 'b' to "Dari wadah bumbu beku", 's' to "Ambil saat masak").map { (k, t) -> t to r.bahan.indices.filter { r.tempat.getOrNull(it) == k } }.filter { it.second.isNotEmpty() }.ifEmpty { listOf("Bahan" to r.bahan.indices.toList()) }
        letak.forEach { (judul, isi) -> KepalaBagian(judul, modifier = Modifier.padding(top = 28.dp, bottom = 4.dp))
        isi.forEachIndexed { k, i -> val x = r.bahan[i]; if (k > 0) Garis(); val (nama, takar) = pisahTakaran(x); val ya = i in siap; val ganti = a.pengganti(r, i, t); val warna = if (ya) w.redup else w.tinta
            Row(Modifier.fillMaxWidth().ketuk(peran = Role.Checkbox) { v.getar(!ya); if (ya) siap -= i else siap += i }.semantics { toggleableState = if (ya) androidx.compose.ui.state.ToggleableState.On else androidx.compose.ui.state.ToggleableState.Off }.heightIn(min = 54.dp).padding(vertical = 9.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Centangan(ya, 24.dp); Column(Modifier.weight(1f)) { Teks(nama, warna = if (ganti != null) w.redup else warna, coret = ganti != null); r.cara.getOrNull(i)?.takeIf { it.isNotEmpty() && ganti == null }?.let { Redup(it, Modifier.padding(top = 2.dp), 14) }; if (ganti != null) Teks(if (ganti == "lewati") "nggak ada, lewati saja" else "pakai $ganti", ukuran = 15, warna = w.lampu) }; Teks(takar, tebal = true, warna = if (ganti != null) w.redup else warna) } } }
        listOf((if (m.hitung.selaras.porsi(t) == Porsi.PAS) r.pasangan else tanpaGramKarbo(r.pasangan)) to "Pasangan", r.simpan to "Simpan", r.catatan to "Catatan").filter { it.first.isNotEmpty() }.let { if (it.isNotEmpty()) Celah(18.dp); it.forEach { (t, k) -> Garis(); Row(Modifier.padding(vertical = 13.dp), Arrangement.spacedBy(14.dp)) { Redup(k, Modifier.width(lebar(76))); Teks(t, Modifier.weight(1f), 15) } } }
    }
}
/** Mode masak: satu langkah satu layar, digeser. Layarnya tetap menyala. */
@Composable
fun HalamanMasak(m: Milik, nomor: Int) { val r = m.hitung.adaptif.resep(nomor); val w = LokalWarna.current; val v = LocalView.current; val arah = LokalArah.current; val lingkup = rememberCoroutineScope(); val halaman = rememberPagerState { r.langkah.size }
    DisposableEffect(Unit) { v.keepScreenOn = true; onDispose { v.keepScreenOn = false } }
    Column(Modifier.fillMaxSize().background(w.b1).statusBarsPadding().navigationBarsPadding()) {
        Isi { Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Redup(kalimat(r.judul), Modifier.weight(1f), baris = 1); TombolBulat(Ikon.Silang, "Tutup", ukuran = 44.dp, isi = w.b2) { arah.kembali() } }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.spacedBy(5.dp)) { r.langkah.indices.forEach { i -> val t by animateFloatAsState(if (i <= halaman.targetPage) 1f else 0f, tween(350), label = "langkah"); Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(w.b3)) { Box(Modifier.fillMaxWidth(t).fillMaxHeight().background(w.isi)) } } } }
        HorizontalPager(halaman, Modifier.weight(1f).fillMaxWidth()) { i -> Box(Modifier.fillMaxSize().padding(horizontal = TEPI), Alignment.CenterStart) { Column(Modifier.verticalScroll(rememberScrollState())) { val x = r.langkah[i]; val cicip = x.startsWith("Cicipi"); Row(verticalAlignment = Alignment.Bottom) { Angka("${i + 1}", ukuran = 96, warna = w.isi); if (cicip) Pil("Cek rasa", Modifier.padding(start = 14.dp, bottom = 18.dp), w.isi, w.diAtasIsi) }
                Teks(x, Modifier.padding(top = 14.dp), if (x.length > 150) 21 else if (x.length > 90) 23 else 25, warna = w.tinta) } } }
        Isi { Row(Modifier.padding(bottom = 20.dp), Arrangement.spacedBy(10.dp)) { TombolBulat(Ikon.Kiri, "Langkah sebelumnya", aktif = halaman.currentPage > 0, isi = w.b2) { lingkup.launch { halaman.animateScrollToPage(halaman.currentPage - 1) } }; val akhir = halaman.currentPage == r.langkah.lastIndex; Tombol(if (akhir) "Selesai" else "Langkah berikutnya", Modifier.weight(1f), utama = true) { v.getar(akhir); if (akhir) { m.catatan.aturCek(Harian(m.hitung).kunciMasak(hariIni(), nomor), true); arah.kembali() } else lingkup.launch { halaman.animateScrollToPage(halaman.currentPage + 1) } } } }
    } }

/* ---- persiapan ---- */
@Composable
private fun Siapkan(m: Milik) = Isi { val p = m.program.persiapan; val c = m.catatan; val a = m.hitung.adaptif; val w = LokalWarna.current; val arah = LokalArah.current
    val plastik = a.paket(); val ruang = plastik.flatMap { it.ruang }; val isi = ruang.count { c.cek(it.kunci) }
    Row(Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(22.dp)).background(w.kartu).ketuk { arah.buka("plastik") }.padding(18.dp), Arrangement.spacedBy(18.dp), Alignment.CenterVertically) { GambarPlastik(listOf(true, true), Modifier.size(38.dp, 74.dp))
        Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) { Judul("Isi plastik lauk", ukuran = 20); Redup("${a.jumlahPlastik(plastik)} plastik, sekali tiap 2 minggu. Sesudah itu nggak ada persiapan lagi."); if (isi > 0) Teks(if (isi == ruang.size) "Semua sudah diisi" else "$isi dari ${ruang.size} masakan sudah diisi", Modifier.padding(top = 3.dp), 15, tebal = true) }; Icon(Ikon.Kanan, null, Modifier.size(20.dp), tint = w.redup) }
    if (p.langkah.isNotEmpty()) {
    KepalaBagian("Minggu pagi", "30 menit", Modifier.padding(top = 28.dp, bottom = 4.dp)); p.langkah.forEachIndexed { i, x -> if (i > 0) Garis(); BarisCek(x, c.cek("pk$i")) { c.aturCek("pk$i", it) } }
    if (p.langkah.indices.any { c.cek("pk$it") }) TombolTeks("Hapus centang") { c.hapusCek("pk") }
    }
    KepalaBagian("Minggu ini tinggal ambil", modifier = Modifier.padding(top = 26.dp, bottom = 6.dp)); val hari = (0L..6L).map { m.hitung.awalMinggu.plusDays(it) }.map { it to a.ambil(it) }.filter { it.second.isNotEmpty() }
    hari.forEachIndexed { i, (t, isi) -> if (i > 0) Garis(); Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Column(Modifier.width(lebar(34))) { Redup(t.hari.take(3), ukuran = 13); Angka("${t.dayOfMonth}", ukuran = 19) }
        Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) { isi.forEach { (x, pokok) -> Row(Modifier.fillMaxWidth().ketuk { arah.buka("resep:${x.resep}:$t") }, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Hidangan(x.nama, 32.dp); Teks(x.nama, Modifier.weight(1f), 15); Redup(pokok, ukuran = 14) } }; a.masakTelur(t)?.let { Redup(it.replaceFirstChar { x -> x.lowercase() }, Modifier.padding(start = 42.dp), 14) } } } }
    Redup(m.program.teks["rak"].orEmpty(), Modifier.padding(top = 6.dp, bottom = 14.dp), 14)
    Garis(); Baris(Ikon.Jam, "Malam hari, 3 menit") { arah.buka("malam") }; Garis(); Baris(Ikon.Salju, "Tahan berapa lama") { arah.buka("aman") }
}
@Composable
fun HalamanMalam(m: Milik) = Isi { val a = m.hitung.adaptif; val awal = m.hitung.awalMinggu; val w = LokalWarna.current; Redup("Lauknya dipindahkan sekali buat dua hari, jadi nggak tiap malam.", Modifier.padding(bottom = 6.dp))
    (0L..6L).map { awal.plusDays(it) }.map { it to a.malam(it) }.filter { it.second.isNotEmpty() }.forEachIndexed { i, (t, isi) -> if (i > 0) Garis(); Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), Arrangement.spacedBy(14.dp)) { Teks(t.hari, Modifier.width(lebar(70)), tebal = t == hariIni(), warna = if (t == hariIni()) w.lampu else w.redup); Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) { isi.forEach { Teks(it) } } } }
    m.program.persiapan.malam.firstOrNull { it.third.isNotEmpty() }?.let { Garis(); BarisPoin(Poin("Takaran rendam oat", it.third)) }; if (m.program.persiapan.telur.isNotEmpty()) { Garis(); BarisPoin(Poin("Cara mengukus telur", m.program.persiapan.telur)) } }

/** Plastik panjang yang diikat karet di tengah, jadi dua ruang. */
@Composable
fun GambarPlastik(terisi: List<Boolean>, modifier: Modifier = Modifier) { val w = LokalWarna.current
    Canvas(modifier.clearAndSetSemantics { }) { val n = terisi.size.coerceAtLeast(1); val leher = 5.dp.toPx(); val ujung = 9.dp.toPx(); val t = (size.height - ujung - leher * (n - 1)) / n; val garis = 1.6.dp.toPx(); val r = 9.dp.toPx(); val tengah = size.width / 2
        drawPath(Path().apply { moveTo(tengah - 8.dp.toPx(), 0f); lineTo(tengah + 8.dp.toPx(), 0f); lineTo(tengah + 2.dp.toPx(), ujung); lineTo(tengah - 2.dp.toPx(), ujung); close() }, w.b4)
        terisi.forEachIndexed { i, ya -> val y = ujung + i * (t + leher)
            drawRoundRect(if (ya) w.b2 else w.latar, Offset(garis, y), Size(size.width - garis * 2, t), CornerRadius(r, r)); drawRoundRect(if (ya) w.isi else w.b4, Offset(garis, y), Size(size.width - garis * 2, t), CornerRadius(r, r), style = Stroke(garis))
            drawLine(w.lampu, Offset(tengah - 5.dp.toPx(), y - leher / 2 + if (i == 0) leher / 4 else 0f), Offset(tengah + 5.dp.toPx(), y - leher / 2 + if (i == 0) leher / 4 else 0f), 2.4.dp.toPx(), StrokeCap.Round) } } }
private fun wadah(lauk: String) = when (lauk) { "ikan" -> "Ikan karang"; else -> lauk.replaceFirstChar { it.uppercase() } }
@Composable
fun HalamanPlastik(m: Milik) = Isi { val a = m.hitung.adaptif; val c = m.catatan; val p = m.program; val w = LokalWarna.current; val arah = LokalArah.current; val v = LocalView.current
    val isiPaket = a.paket(); p.freezer?.let { f -> val gram = a.beratFreezer(isiPaket); val lewat = gram > f.muat * 1000
        Row(verticalAlignment = Alignment.Bottom) { Angka("${koma(gram / 1000.0)}", Modifier.alignByBaseline(), 44); Redup("kg dari ${f.muat} kg muat freezer", Modifier.padding(start = 8.dp).alignByBaseline()) }
        Batang(gram / (f.muat * 1000f), Modifier.padding(top = 8.dp, bottom = if (gram > f.muat * 900) 8.dp else 20.dp), if (lewat) w.lampu else w.isi); if (gram > f.muat * 900) Teks(if (lewat) "Kepenuhan. Cadangannya masuk kulkas bawah dan dipakai duluan." else "Mepet. Yang dimasak dalam dua hari ini langsung masuk kulkas bawah aja.", Modifier.padding(bottom = 18.dp), 15, warna = w.lampu) }
    Teks(p.teks["paket"].orEmpty()); var klip by rememberSaveable { mutableStateOf(false) }; if (klip) Redup(p.teks["klip"].orEmpty(), Modifier.padding(top = 8.dp)) else TombolTeks("Adanya plastik klip?") { klip = true }
    KepalaBagian("Masak dua bumbu ini dulu", modifier = Modifier.padding(top = 18.dp, bottom = 2.dp)); p.semuaResep.withIndex().filter { it.value.judul.startsWith("Sambal Rica") || it.value.judul.startsWith("Bumbu Kuning") }.forEachIndexed { k, (i, r) -> if (k > 0) Garis(); Baris(Ikon.makanan(r.judul), kalimat(r.judul), kanan = r.waktu) { arah.buka("resep:$i") } }
    val semua = isiPaket; semua.forEachIndexed { n, plastik -> val nama = wadah(plastik.lauk); val kembar = semua.filter { it.lauk == plastik.lauk }
        KepalaBagian(if (kembar.size > 1) "$nama ${kembar.indexOf(plastik) + 1}" else nama, "plastik ${n + 1}" + plastik.gram.let { if (it > 0) ", ${koma(it / 1000.0)} kg" else "" }, Modifier.padding(top = 30.dp, bottom = 12.dp))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(16.dp)) { GambarPlastik(plastik.ruang.map { c.cek(it.kunci) }, Modifier.width(40.dp).fillMaxHeight())
            Column(Modifier.weight(1f)) { plastik.ruang.forEachIndexed { k, u -> val r = a.resep(u.resep, u.tanggal); val ya = c.cek(u.kunci); if (k > 0) Garis()
                Column(Modifier.padding(top = if (k > 0) 14.dp else 6.dp, bottom = 16.dp), Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth().ketuk(peran = Role.Checkbox) { v.getar(!ya); c.aturCek(u.kunci, !ya) }.semantics(mergeDescendants = true) { toggleableState = if (ya) androidx.compose.ui.state.ToggleableState.On else androidx.compose.ui.state.ToggleableState.Off }, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Redup((if (plastik.ruang.size == 1) "" else if (k == 0) "Atas, " else "Bawah, isi dulu, ") + "${u.tanggal.hari} ${u.tanggal.dayOfMonth} ${u.tanggal.bulan}", ukuran = 14); Teks(kalimat(r.judul), ukuran = 18, tebal = true, warna = if (ya) w.redup else w.tinta) }; Centangan(ya) }
                    r.bahan.indices.filter { r.tempat.getOrNull(it) == 'p' }.forEach { i -> IsiPlastik(r.bahan[i], a.pengganti(r, i, u.tanggal)) }; if (u.kangkung && a.ada("Kangkung", u.tanggal)) IsiPlastik("Kangkung rebus 200 g", null)
                    if (u.kali != 1f) Teks(if (u.kali < 1) "Isi setengah dari takaran ini, cukup buat 1 porsi." else "Isi dua kali takaran ini, buat 2 porsi.", Modifier.padding(top = 4.dp), 15, warna = w.lampu)
                    if (r.isi.isNotEmpty()) Redup(r.isi, Modifier.padding(top = 4.dp)) } } } } }
    val cadangan = if ("sisa" in p.teks) a.cadangan() else emptyList(); if (cadangan.isNotEmpty()) { KepalaBagian("Cadangan", "plastik ${semua.size + 1}", Modifier.padding(top = 24.dp, bottom = 6.dp)); Redup(cadangan.joinToString(", ") { (nama, g) -> "$nama ±$g g" }.replaceFirstChar { it.uppercase() } + ". Tanpa bumbu" + (if (cadangan.size > 1) ", dipisah karet" else "") + ". Dipakai kalau ada lauk yang habis atau mau diganti.") }
    p.teks["sayur"]?.let { KepalaBagian("Kol dan wortel", "plastik ${semua.size + 1 + minOf(1, cadangan.size)}", Modifier.padding(top = 24.dp, bottom = 6.dp)); Redup(it) }
    if (p.persiapan.wadah.isNotEmpty()) { KepalaBagian("Wadah bumbu beku", "satu wadah", Modifier.padding(top = 26.dp, bottom = 2.dp)); Redup("Buat daging sapi, yang sudah beku di kantongnya sendiri."); p.persiapan.wadah.forEachIndexed { i, x -> if (i > 0) Garis(); BarisPoin(x) } }
}
@Composable
private fun IsiPlastik(bahan: String, ganti: String?) { val w = LokalWarna.current; val (nama, takar) = pisahTakaran(bahan)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { Row(Modifier.weight(1f)) { Teks(nama, ukuran = 15, coret = ganti != null, warna = if (ganti != null) w.redup else w.tinta); if (ganti != null) Teks(if (ganti == "lewati") "lewati" else ganti, Modifier.padding(start = 8.dp), 15, warna = w.lampu) }; Teks(takar, ukuran = 15, tebal = true, warna = if (ganti != null) w.redup else w.tinta) } }
