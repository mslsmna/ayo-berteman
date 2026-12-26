package id.temandiet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

val SUB = listOf("menu" to "Menu", "resep" to "Resep", "belanja" to "Belanja", "siap" to "Siapkan")

@Composable
fun LayarDapur(m: Milik, sub: String) { val arah = LokalArah.current; val w = LokalWarna.current
    Papan { Row(Modifier.fillMaxWidth().selectableGroup()) { SUB.forEach { (k, nama) -> val ya = k == sub
        Box(Modifier.weight(1f).selectable(ya, role = Role.Tab) { arah.sub = k }.drawBehind { if (ya) drawRect(w.diPapan, Offset(0f, size.height - 4.dp.toPx()), Size(size.width, 4.dp.toPx())) }.heightIn(min = 50.dp), Alignment.Center) { Teks(nama, tebal = ya, baris = 1) } } } }
    Isi { Spacer(Modifier.height(12.dp)); when (sub) { "resep" -> KumpulanResep(m); "belanja" -> Belanja(m); "siap" -> Siapkan(m); else -> MenuSeminggu(m) } }
}

/* ---- menu seminggu ---- */
@Composable
private fun MenuSeminggu(m: Milik) {
    val h = m.hitung; val w = LokalWarna.current; val arah = LokalArah.current; var geser by rememberSaveable { mutableIntStateOf(0) }
    Pilihan(listOf(0 to "Minggu ini", 1 to "Minggu depan"), geser, Modifier.padding(bottom = 10.dp)) { geser = it }
    val awal = h.awalMinggu.plusWeeks(geser.toLong()); val n = h.hariKe(awal); if (n / 7 % 4 == 3) Redup(m.program.teks.getValue("menu"), Modifier.padding(bottom = 8.dp))
    h.mingguMenu(n).map { h.sesuaiFase(it) }.forEachIndexed { i, d -> val t = awal.plusDays(i.toLong()); val kini = t == hariIni()
        Row(Modifier.fillMaxWidth().background(if (kini) w.tipis else Color.Transparent, RoundedCornerShape(14.dp)).padding(vertical = 6.dp, horizontal = if (kini) 6.dp else 0.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            Column(Modifier.width(if (kini) 38.dp else 44.dp).clearAndSetSemantics { contentDescription = "${t.hari} ${t.dayOfMonth} ${t.bulan}, ${d.kkal} kkal" }, horizontalAlignment = Alignment.CenterHorizontally) { Teks(t.hari.take(3), ukuran = 14, warna = w.redup, baris = 1); Judul(t.dayOfMonth.toString(), ukuran = 22, kepala = false, baris = 1) }
            d.makan.forEachIndexed { k, x -> val b = RoundedCornerShape(12.dp)
                Box(Modifier.weight(1f).heightIn(max = 76.dp).aspectRatio(1f, matchHeightConstraintsFirst = false).clip(b).background(if (kini) w.lapis else w.tipis).clickable(role = Role.Button) { arah.lembar = "makan:$geser:$i:$k" }.semantics { contentDescription = "${x.label}: ${x.judul}" }, Alignment.Center) { androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(gambarMakanan(x.nama)), null, Modifier.fillMaxSize(.7f)) } }
            repeat(5 - d.makan.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    if (h.catatanFase.isNotEmpty()) Redup(h.catatanFase, Modifier.padding(top = 10.dp))
}

/* ---- resep ---- */
private val JENIS = listOf("Semua" to "", "Ikan" to "ikan|tuna|cakalang", "Ayam" to "ayam", "Udang" to "udang", "Sapi" to "sapi", "Telur, tahu" to "telur|tahu|omelet", "Minuman" to "*", "Sambal" to "**")
@Composable
private fun KumpulanResep(m: Milik) {
    val p = m.program; val arah = LokalArah.current; val w = LokalWarna.current; var jenis by rememberSaveable { mutableIntStateOf(0) }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 16.dp).selectableGroup(), Arrangement.spacedBy(8.dp)) { JENIS.forEachIndexed { i, (nama, _) -> val ya = i == jenis; val b = RoundedCornerShape(20.dp)
        Box(Modifier.clip(b).background(if (ya) w.aksi else w.tipis).selectable(ya, role = Role.Tab) { jenis = i }.heightIn(min = 44.dp).padding(horizontal = 16.dp), Alignment.Center) { Teks(nama, ukuran = 16, tebal = true, warna = if (ya) w.diAksi else w.tinta, baris = 1) } } }
    val a = p.lauk.size; val b = a + p.minuman.size; val kata = JENIS[jenis].second
    val isi = p.semuaResep.withIndex().filter { (i, r) -> when (kata) { "" -> true; "*" -> i in a until b; "**" -> i >= b; else -> i < a && Regex("\\b($kata)\\b", RegexOption.IGNORE_CASE).containsMatchIn(r.judul) } }
    BoxWithConstraints { val kolom = if (maxWidth < 560.dp) 2 else 3
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) { isi.chunked(kolom).forEach { b -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            b.forEach { (i, r) -> Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { arah.buka("resep:$i") }) {
                Box(Modifier.fillMaxWidth().aspectRatio(1.35f).background(w.tipis, RoundedCornerShape(16.dp)), Alignment.Center) { Lukisan(gambarMakanan(r.judul), 84.dp) }
                Teks(kalimat(r.judul), Modifier.padding(top = 8.dp, start = 2.dp), 16, tebal = true, baris = 2); Redup("${r.gizi[0]} kkal" + if (r.waktu.isEmpty()) "" else ", ${r.waktu}", Modifier.padding(start = 2.dp, bottom = 4.dp)) } }
            repeat(kolom - b.size) { Spacer(Modifier.weight(1f)) } } } } }
}
@Composable
fun HalamanResep(m: Milik, r: Resep) {
    val w = LokalWarna.current; var masak by rememberSaveable { mutableStateOf(false) }; var ke by rememberSaveable { mutableIntStateOf(0) }; val sudah = remember { mutableStateListOf<Int>() }
    Papan {
        Row(Modifier.padding(bottom = 14.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Box(Modifier.size(104.dp).background(w.lapis, CircleShape), Alignment.Center) { Lukisan(gambarMakanan(r.judul), 70.dp) }; Column { Judul(kalimat(r.judul), ukuran = 30); Teks(listOf(r.waktu, r.porsi).filter { it.isNotEmpty() }.joinToString(", "), ukuran = 15) } }
        EmpatAngka(r.gizi[0], r.gizi[1], r.gizi[2], r.gizi[3]); Spacer(Modifier.height(16.dp))
    }
    Isi {
        Pilihan(listOf(false to "Bahan", true to "Masak"), masak, Modifier.padding(vertical = 14.dp)) { masak = it }
        if (!masak) {
            r.bahan.forEachIndexed { i, x -> if (i > 0) Garis(); val (nama, takar) = pisahTakaran(x); val ya = i in sudah
                Centang(ya, { if (it) sudah += i else sudah -= i }, Modifier.fillMaxWidth()) { Teks(nama, Modifier.weight(1f), warna = if (ya) w.redup else w.tinta, coret = ya); Teks(takar, tebal = true, warna = if (ya) w.redup else w.tinta) } }
            if (r.pasangan.isNotEmpty()) { Garis(); BarisPoin(Poin("Pasangannya", r.pasangan)) }
            listOf(r.simpan, r.catatan).filter { it.isNotEmpty() }.forEach { Redup(it, Modifier.padding(top = 8.dp)) }
        } else {
            val layar = androidx.compose.ui.platform.LocalView.current; DisposableEffect(Unit) { layar.keepScreenOn = true; onDispose { layar.keepScreenOn = false } }
            Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, Arrangement.spacedBy(4.dp)) { r.langkah.indices.forEach { Box(Modifier.weight(1f).height(6.dp).background(if (it <= ke) w.aksi else w.garis, RoundedCornerShape(3.dp))) } }
            Row(Modifier.padding(top = 18.dp).heightIn(min = 200.dp), Arrangement.spacedBy(16.dp)) { Judul("${ke + 1}", ukuran = 72, warna = w.aksi); Teks(r.langkah[ke], Modifier.weight(1f).padding(top = 6.dp), 21) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Tombol("Mundur", Modifier.weight(1f), aktif = ke > 0) { ke-- }; Tombol(if (ke < r.langkah.lastIndex) "Lanjut" else "Ulang", Modifier.weight(1.6f), utama = ke < r.langkah.lastIndex) { ke = if (ke < r.langkah.lastIndex) ke + 1 else 0 } }
        }
    }
}

/* ---- persiapan ---- */
@Composable
private fun Siapkan(m: Milik) { val p = m.program.persiapan; val c = m.catatan; val w = LokalWarna.current; val arah = LokalArah.current
    KepalaBagian("Minggu pagi", "30 menit"); Spacer(Modifier.height(4.dp))
    p.langkah.forEachIndexed { i, x -> if (i > 0) Garis(); BarisCek(x, c.cek("pk$i")) { c.aturCek("pk$i", it) } }
    if (p.langkah.indices.any { c.cek("pk$it") }) TombolPolos("Hapus centang") { c.hapusCek("pk") }
    Judul("Kantong per hari", Modifier.padding(top = 20.dp, bottom = 8.dp))
    val semua = (p.beku + p.rak).groupBy { it.first.take(3) }
    listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").filter { it in semua }.forEach { hari -> Garis()
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Teks(hari, Modifier.width(40.dp), tebal = true)
            semua.getValue(hari).flatMap { it.second }.forEach { x -> val (nama, takar) = pisahTakaran(x); Column(Modifier.semantics(mergeDescendants = true) { contentDescription = x }, horizontalAlignment = Alignment.CenterHorizontally) { Petak(gambarMakanan(nama), 52.dp); Teks(takar.ifEmpty { nama }, Modifier.clearAndSetSemantics { }, 14, warna = w.redup, baris = 1) } } } }
    Garis(); Baris(Gambar.Jam, "Tiap malam") { arah.buka("malam") }
    Garis(); Baris(Gambar.Salju, "Tahan berapa lama") { arah.buka("aman") }
}
@Composable
fun HalamanMalam(m: Milik) = Isi { val p = m.program.persiapan; Spacer(Modifier.height(10.dp))
    p.malam.forEachIndexed { i, (hari, isi, tambah) -> if (i > 0) Garis(); val kini = hari == hariIni().hari
        Row(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(12.dp)) { Column(Modifier.width(72.dp)) { Teks(hari, tebal = true, warna = if (kini) LokalWarna.current.cabai else LokalWarna.current.tinta) }; Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) { isi.forEach { Teks(it.replace(Regex("\\s*\\(.*?\\)"), "")) }; if (tambah.isNotEmpty()) Redup(tambah) } } }
    Garis(); Redup(p.rabu, Modifier.padding(top = 14.dp)) }
