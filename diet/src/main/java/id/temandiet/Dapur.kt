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
        Isi { Row(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Row(Modifier.weight(1f), Arrangement.spacedBy(20.dp)) { SUB.forEachIndexed { i, (_, nama) -> val warna by animateColorAsState(if (halaman.targetPage == i) w.tinta else w.redup, label = "tab")
            Box(Modifier.ketuk(peran = Role.Tab) { lingkup.launch { halaman.animateScrollToPage(i) } }.semantics { selected = halaman.targetPage == i }.heightIn(min = 48.dp), Alignment.Center) { Teks(nama, ukuran = 18, tebal = halaman.targetPage == i, warna = warna, baris = 1) } } }; TombolAtur() } }
        HorizontalPager(halaman, Modifier.weight(1f).fillMaxWidth(), beyondViewportPageCount = 0) { i -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { when (SUB[i].first) { "resep" -> KumpulanResep(m); "belanja" -> Belanja(m); "siap" -> Siapkan(m); else -> MenuHarian(m) }; Celah(30.dp) } }
    }
}

/* ---- menu ---- */
@Composable
private fun MenuHarian(m: Milik) {
    val h = m.hitung; val a = h.adaptif; val w = LokalWarna.current; val arah = LokalArah.current; val v = LocalView.current; val awal = h.awalMinggu; var ke by rememberSaveable { mutableIntStateOf(selisih(awal, maxOf(hariIni(), h.mulai)).coerceIn(0, 13)) }; val daftar = rememberLazyListState((ke - 2).coerceAtLeast(0))
    LazyRow(Modifier.fillMaxWidth().padding(top = 12.dp), daftar, PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) { items(14) { i -> val t = awal.plusDays(i.toLong()); val ya = i == ke; val latar by animateColorAsState(if (ya) w.tinta else Color.Transparent, label = "hari"); val warna = if (ya) w.latar else w.tinta; val beda = t >= hariIni() && a.menu(t).makan.any { it.pengganti.isNotEmpty() }
        Column(Modifier.ketuk(peran = Role.Tab) { v.getar(); ke = i }.width(50.dp).clip(RoundedCornerShape(16.dp)).background(latar).padding(vertical = 10.dp).semantics { selected = ya; contentDescription = "${t.hari} ${t.dayOfMonth} ${t.bulan}" }, horizontalAlignment = Alignment.CenterHorizontally) { Teks(t.hari.take(3), Modifier.clearAndSetSemantics { }, 12, warna = if (ya) w.latar else w.redup); Angka("${t.dayOfMonth}", Modifier.clearAndSetSemantics { }, 21, warna); Box(Modifier.padding(top = 4.dp).size(4.dp).background(if (beda) w.lampu else if (t == hariIni()) w.isi else Color.Transparent, CircleShape)) } } }
    AnimatedContent(ke, transitionSpec = { val s = if (targetState > initialState) 1 else -1; (slideInHorizontally(spring(stiffness = 380f)) { s * it / 7 } + fadeIn(tween(220))) togetherWith (slideOutHorizontally(tween(160)) { -s * it / 9 } + fadeOut(tween(110))) }, label = "hari") { i -> val t = awal.plusDays(i.toLong()); val d = a.menu(t); val beda = d.makan.count { it.pengganti.isNotEmpty() }; val jam = m.program.jamMakan.getValue(h.kunciJadwal(t))
        Isi {
            Row(Modifier.padding(top = 22.dp, bottom = 10.dp)) { Angka(ribuan(d.makan.sumOf { it.kkal }), Modifier.alignByBaseline(), 40); Redup("kkal, ${d.makan.sumOf { it.protein }} g protein" + if (beda > 0) ", $beda menyesuaikan" else "", Modifier.padding(start = 8.dp).alignByBaseline(), miring = true) }
            Column(Modifier.drawBehind { val x = 78.dp.toPx(); drawLine(w.b3, Offset(x, 36.dp.toPx()), Offset(x, size.height - 36.dp.toPx()), 1.5.dp.toPx()) }) { d.makan.forEachIndexed { k, x -> val beres = c(m, t, k)
                Row(Modifier.fillMaxWidth().ketuk { arah.lembar = "makan:$t:$k" }.heightIn(min = 72.dp).padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Redup(jam.getOrElse(k) { "" }, Modifier.width(41.dp), 14, baris = 1); Box(Modifier.background(w.latar, CircleShape).padding(5.dp)) { Cap(Ikon.makanan(x.nama), 46.dp, if (x.pengganti.isNotEmpty()) w.b3 else w.b1, beres) }
                    Column(Modifier.weight(1f)) { Teks(x.nama, tebal = true, warna = if (beres) w.redup else w.tinta); if (x.pengganti.isNotEmpty()) Teks("${kalimat(x.pengganti.removePrefix("@")).lowercase()} nggak ada", ukuran = 14, warna = w.lampu, miring = true) else if (x.pendamping.isNotEmpty()) Redup(x.pendamping.joinToString(", "), ukuran = 14, miring = true, baris = 1) }; Teks("${x.kkal}", warna = if (beres) w.redup else w.tinta) } } }
            if (h.catatanFase.isNotEmpty()) Redup(h.catatanFase, Modifier.padding(top = 14.dp))
        } }
}
private fun c(m: Milik, t: java.time.LocalDate, i: Int) = i in m.catatan.log(t).makan

/* ---- resep ---- */
private val JENIS = listOf("Semua" to "", "Ikan" to "ikan|tuna|cakalang", "Ayam" to "ayam", "Udang" to "udang", "Sapi" to "sapi", "Telur, tahu" to "telur|tahu|omelet", "Minuman" to "*", "Sambal" to "**")
@Composable
private fun KumpulanResep(m: Milik) {
    val p = m.program; val a = m.hitung.adaptif; val arah = LokalArah.current; val w = LokalWarna.current; val v = LocalView.current; var jenis by rememberSaveable { mutableIntStateOf(0) }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = TEPI, vertical = 12.dp), Arrangement.spacedBy(8.dp)) { JENIS.forEachIndexed { i, (nama, _) -> val latar by animateColorAsState(if (i == jenis) w.tinta else w.b1, label = "jenis"); Box(Modifier.ketuk(peran = Role.Tab) { v.getar(); jenis = i }.semantics { selected = i == jenis }.clip(RoundedCornerShape(21.dp)).background(latar).heightIn(min = 42.dp).padding(horizontal = 17.dp), Alignment.Center) { Teks(nama, ukuran = 15, tebal = i == jenis, warna = if (i == jenis) w.latar else w.tinta) } } }
    AnimatedContent(jenis, transitionSpec = { fadeIn(tween(200, 60)) togetherWith fadeOut(tween(90)) }, label = "resep") { j -> val lauk = p.lauk.size; val minum = lauk + p.minuman.size; val kata = JENIS[j].second
        val isi = p.semuaResep.withIndex().filter { (i, r) -> when (kata) { "" -> true; "*" -> i in lauk until minum; "**" -> i >= minum; else -> i < lauk && Regex("\\b($kata)\\b", RegexOption.IGNORE_CASE).containsMatchIn(r.judul) } }.sortedBy { (i, r) -> if (i < lauk && !a.bisa(r)) 1 else 0 }
        Isi { isi.forEachIndexed { k, (i, r) -> if (k > 0) Garis(); val bisa = i >= lauk || a.bisa(r)
            Row(Modifier.fillMaxWidth().ketuk { arah.buka("resep:$i") }.padding(vertical = 13.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Cap(Ikon.makanan(r.judul), 48.dp, redup = !bisa)
                Column(Modifier.weight(1f)) { Teks(kalimat(r.judul), tebal = true, warna = if (bisa) w.tinta else w.redup, baris = 2); if (bisa) BatangGizi(r.gizi[1], r.gizi[2], r.gizi[3], Modifier.padding(top = 7.dp).widthIn(max = 170.dp), 3.dp) else Teks("${kalimat(a.kurang(r.utama) ?: "").lowercase()} nggak ada", ukuran = 14, warna = w.lampu, miring = true) }
                Column(horizontalAlignment = Alignment.End) { Teks("${r.gizi[0]}"); if (r.waktu.isNotEmpty()) Redup(r.waktu.replace("menit", "mnt"), ukuran = 13) } } } } }
}
@Composable
fun HalamanResep(m: Milik, nomor: Int) { val r = m.program.semuaResep[nomor]; val a = m.hitung.adaptif; val w = LokalWarna.current; val v = LocalView.current; val arah = LokalArah.current; val siap = remember { mutableStateListOf<Int>() }
    Isi {
        Judul(kalimat(r.judul), Modifier.padding(top = 4.dp), 31); Redup(listOf(r.waktu, r.porsi).filter { it.isNotEmpty() }.joinToString(", "), Modifier.padding(top = 5.dp, bottom = 20.dp), miring = true); EmpatAngka(r.gizi[0], r.gizi[1], r.gizi[2], r.gizi[3])
        Tombol("Mulai masak", Modifier.fillMaxWidth().padding(top = 24.dp), utama = true) { arah.buka("masak:$nomor") }
        KepalaBagian("Bahan", modifier = Modifier.padding(top = 30.dp, bottom = 4.dp))
        r.bahan.forEachIndexed { i, x -> if (i > 0) Garis(); val (nama, takar) = pisahTakaran(x); val ya = i in siap; val ganti = a.pengganti(r, i); val warna = if (ya) w.redup else w.tinta
            Row(Modifier.fillMaxWidth().ketuk(peran = Role.Checkbox) { v.getar(!ya); if (ya) siap -= i else siap += i }.semantics { toggleableState = if (ya) androidx.compose.ui.state.ToggleableState.On else androidx.compose.ui.state.ToggleableState.Off }.heightIn(min = 54.dp).padding(vertical = 9.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Centangan(ya, 24.dp); Column(Modifier.weight(1f)) { Teks(nama, warna = if (ganti != null) w.redup else warna, coret = ganti != null); if (ganti != null) Teks(if (ganti == "lewati") "nggak ada, lewati saja" else "pakai $ganti", ukuran = 15, warna = w.lampu) }; Teks(takar, tebal = true, warna = if (ganti != null) w.redup else warna) } }
        listOf(r.pasangan to "Pasangan", r.simpan to "Simpan", r.catatan to "Catatan").filter { it.first.isNotEmpty() }.let { if (it.isNotEmpty()) Celah(18.dp); it.forEach { (t, k) -> Garis(); Row(Modifier.padding(vertical = 13.dp), Arrangement.spacedBy(14.dp)) { Redup(k, Modifier.width(76.dp)); Teks(t, Modifier.weight(1f), 15) } } }
    }
}
/** Mode masak: satu langkah satu layar, digeser. Layarnya tetap menyala. */
@Composable
fun HalamanMasak(m: Milik, nomor: Int) { val r = m.program.semuaResep[nomor]; val w = LokalWarna.current; val v = LocalView.current; val arah = LokalArah.current; val lingkup = rememberCoroutineScope(); val halaman = rememberPagerState { r.langkah.size }
    DisposableEffect(Unit) { v.keepScreenOn = true; onDispose { v.keepScreenOn = false } }
    Column(Modifier.fillMaxSize().background(w.b1).statusBarsPadding().navigationBarsPadding()) {
        Isi { Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Redup(kalimat(r.judul), Modifier.weight(1f), baris = 1); TombolBulat(Ikon.Silang, "Tutup", ukuran = 44.dp, isi = w.b2) { arah.kembali() } }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.spacedBy(5.dp)) { r.langkah.indices.forEach { i -> val t by animateFloatAsState(if (i <= halaman.targetPage) 1f else 0f, tween(350), label = "langkah"); Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(w.b3)) { Box(Modifier.fillMaxWidth(t).fillMaxHeight().background(w.isi)) } } } }
        HorizontalPager(halaman, Modifier.weight(1f).fillMaxWidth()) { i -> Box(Modifier.fillMaxSize().padding(horizontal = TEPI), Alignment.CenterStart) { Column(Modifier.verticalScroll(rememberScrollState())) { Angka("${i + 1}", ukuran = 96, warna = w.isi); Teks(r.langkah[i], Modifier.padding(top = 14.dp), 25, warna = w.tinta) } } }
        Isi { Row(Modifier.padding(bottom = 20.dp), Arrangement.spacedBy(10.dp)) { TombolBulat(Ikon.Kiri, "Langkah sebelumnya", aktif = halaman.currentPage > 0, isi = w.b2) { lingkup.launch { halaman.animateScrollToPage(halaman.currentPage - 1) } }; val akhir = halaman.currentPage == r.langkah.lastIndex; Tombol(if (akhir) "Selesai" else "Langkah berikutnya", Modifier.weight(1f), utama = true) { v.getar(akhir); if (akhir) arah.kembali() else lingkup.launch { halaman.animateScrollToPage(halaman.currentPage + 1) } } } }
    } }

/* ---- persiapan ---- */
@Composable
private fun Siapkan(m: Milik) = Isi { val p = m.program.persiapan; val c = m.catatan; val a = m.hitung.adaptif; val w = LokalWarna.current; val arah = LokalArah.current
    KepalaBagian("Minggu pagi", "30 menit", Modifier.padding(top = 18.dp, bottom = 4.dp)); p.langkah.forEachIndexed { i, x -> if (i > 0) Garis(); BarisCek(x, c.cek("pk$i")) { c.aturCek("pk$i", it) } }
    if (p.langkah.indices.any { c.cek("pk$it") }) TombolTeks("Hapus centang") { c.hapusCek("pk") }
    KepalaBagian("Kantong", "minggu ini", Modifier.padding(top = 26.dp, bottom = 6.dp)); for (i in 0L..6L) { val t = m.hitung.awalMinggu.plusDays(i); val isi = a.kantong(t); if (isi.isNotEmpty()) { if (i > 0) Garis(); Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Column(Modifier.width(34.dp)) { Redup(t.hari.take(3), ukuran = 13); Angka("${t.dayOfMonth}", ukuran = 19) }
        @OptIn(ExperimentalLayoutApi::class) FlowRow(Modifier.weight(1f), Arrangement.spacedBy(16.dp), Arrangement.spacedBy(6.dp)) { isi.forEach { (nama, takar) -> Row(verticalAlignment = Alignment.CenterVertically) { Icon(Ikon.makanan(nama), null, Modifier.size(22.dp), tint = w.redup); Teks(namaPendek(nama).let { if (it == "nasi") "beras" else it }, Modifier.padding(start = 6.dp), 15); Teks(takar, Modifier.padding(start = 5.dp), 15, tebal = true) } } } } } }
    Garis(); Baris(Ikon.Jam, "Tiap malam, 21.00") { arah.buka("malam") }; Garis(); Baris(Ikon.Salju, "Tahan berapa lama") { arah.buka("aman") }
}
@Composable
fun HalamanMalam(m: Milik) = Isi { val a = m.hitung.adaptif; val awal = m.hitung.awalMinggu; for (i in 0L..6L) { val t = awal.plusDays(i); if (i > 0) Garis(); val isi = listOfNotNull(a.cairkan(t)?.let { "Cairkan $it" }, a.rendam(t)?.let { "Besok: rendam kantong $it 20 menit sebelum masak" }, if (a.menu(t.plusDays(1)).makan[0].judul.startsWith("Overnight")) "Rendam oat" else null)
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), Arrangement.spacedBy(14.dp)) { Teks(t.hari, Modifier.width(70.dp), tebal = t == hariIni(), warna = if (t == hariIni()) LokalWarna.current.lampu else LokalWarna.current.redup); Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) { if (isi.isEmpty()) Redup("Bebas") else isi.forEach { Teks(it) } } } }
    Garis(); BarisPoin(Poin("Rendam oat", m.program.persiapan.malam.first { it.third.isNotEmpty() }.third)); Garis(); BarisPoin(Poin("Rabu, tambahan 5 menit", m.program.persiapan.rabu.substringAfter(": ").replaceFirstChar { it.uppercase() })) }
