package id.temandiet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

val SUB = listOf("hari" to "Minggu ini", "pack" to "Persiapan Minggu", "belanja" to "Belanja & stok", "resep" to "Resep", "latihan" to "Latihan", "jadwal" to "Jadwal", "aturan" to "Aturan & fase")

@Composable
fun LayarProgram(m: Milik, sub: String, pilih: (String) -> Unit) {
    val w = LokalWarna.current; val gulir = rememberScrollState()
    Box(Modifier.fillMaxWidth().background(w.papan), Alignment.TopCenter) {
        CompositionLocalProvider(LokalPapan provides true) {
            Row(Modifier.widthIn(max = 720.dp).fillMaxWidth().horizontalScroll(gulir).padding(horizontal = 6.dp).selectableGroup()) {
                SUB.forEach { (k, nama) -> val ya = k == sub
                    Box(Modifier.selectable(ya, role = Role.Tab) { pilih(k) }.drawBehind { if (ya) drawRect(w.diPapan, Offset(10.dp.toPx(), size.height - 4.dp.toPx()), Size(size.width - 20.dp.toPx(), 4.dp.toPx())) }.heightIn(min = 50.dp).padding(horizontal = 10.dp), Alignment.Center) { Teks(nama, tebal = ya, baris = 1) } }
            }
        }
    }
    LaunchedEffect(sub, gulir.maxValue) { if (gulir.maxValue > 0) gulir.animateScrollTo(gulir.maxValue * SUB.indexOfFirst { it.first == sub }.coerceAtLeast(0) / SUB.lastIndex) }
    key(sub) { Isi { when (sub) { "pack" -> Persiapan(m); "belanja" -> Belanja(m); "resep" -> Resep(m); "latihan" -> TabelLatihan(m); "jadwal" -> SemuaJadwal(m); "aturan" -> Aturan(m); else -> MingguIni(m) }; Kaki() } }
}

@Composable
private fun MingguIni(m: Milik) {
    val h = m.hitung; val n = h.hariKe(hariIni())
    Bagian(true) { Judul("Menu ${if (h.menuB(n)) "B" else "A"}"); Redup("Menu A dan B gantian tiap minggu. Bahan dan kalorinya sama, cara masaknya beda." + if (h.catatanFase.isEmpty()) "" else " " + h.catatanFase) }
    h.mingguMenu(n).map { h.sesuaiFase(it) }.forEachIndexed { i, d -> val t = h.awalMinggu.plusDays(i.toLong())
        Lipat("hari$t", i == n.mod(7), { Redup("${ribuan(d.kkal)} kkal\n${d.protein} g protein", rata = TextAlign.End) }, judul = { Teks("${t.hari}, ${t.dayOfMonth} ${t.bulan}", tebal = true) }) { DaftarMenu(d) } }
    Redup(m.program.teks.getValue("menu"), Modifier.padding(vertical = 16.dp))
}

@Composable
private fun Persiapan(m: Milik) {
    val p = m.program.persiapan; val c = m.catatan; val t = m.program.teks
    if (m.hitung.sebelumMulai) Perhatian("Mulai program") { Butir(p.mulai) }
    Bagian(true) {
        Judul("Persiapan tiap Minggu"); Redup("Sekitar 30 menit. " + t.getValue("persiapan"))
        p.langkah.forEachIndexed { i, (a, b) -> val ya = c.cek("pk$i"); Centang(ya, { c.aturCek("pk$i", it) }, Modifier.fillMaxWidth()) { Column(Modifier.weight(1f)) { val warna = if (ya) LokalWarna.current.redup else LokalWarna.current.tinta; Teks(a, tebal = true, warna = warna); Teks(b, warna = warna, coret = ya) } } }
        Tombol("Hapus centang untuk minggu baru") { c.hapusCek("pk") }
    }
    Bagian { Judul("Kantong freezer minggu ini", ukuran = 21); Redup("${p.beku.size} kantong. Sudah dibagi hari belanja, tinggal disusun urut per hari."); Tabel(p.beku.map { listOf(it.first, it.second.joinToString(", ")) }, listOf(.9f, 1f), tebalKolom = 0) }
    Bagian { Judul("Kantong rak", ukuran = 21); Tabel(p.rak.map { listOf(it.first, it.second.joinToString(", ")) }, listOf(.9f, 1f), tebalKolom = 0); Redup(t.getValue("rak")) }
    Bagian { Judul("Tiap malam jam 21.00, 2 menit", ukuran = 21); p.malam.forEach { (hari, isi, tambah) -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Teks(hari, Modifier.width(64.dp), tebal = true); Teks(isi.joinToString(". ") + "." + if (tambah.isEmpty()) "" else " $tambah", Modifier.weight(1f)) } }; Redup(p.rabu) }
    Bagian { Judul("Biar aman", ukuran = 21); Butir(p.aman) }
}

@Composable
private fun Belanja(m: Milik) {
    val p = m.program; val h = m.hitung; val c = m.catatan; val w = LokalWarna.current; val total = h.belanjaSebulan
    Bagian(true) {
        Judul(rupiah(total), ukuran = 40)
        Teks(buildAnnotatedString { append("Belanja pasar sebulan, "); if (total <= p.budget) append("sisa ${rupiah(p.budget - total)}") else withStyle(SpanStyle(color = w.cabai, fontWeight = FontWeight.Bold)) { append("lewat ${rupiah(total - p.budget)}") }; append(" dari budget ${rupiah(p.budget)}.") })
        Batang(total / p.budget.toFloat(), Modifier.padding(vertical = 4.dp))
        Teks("Belanja online sekitar ${rupiah(h.onlineSebulan)} sebulan, di luar budget pasar.")
        Redup("Ketuk harga buat mengganti, totalnya ikut berubah. ${p.teks.getValue("lewat")} ${p.harian}")
    }
    p.putaran.forEach { g ->
        Column(Modifier.padding(top = 14.dp, bottom = 10.dp)) { Judul(g.nama); Redup("${g.kapan}, ${g.daftar.size} daftar sebulan") }
        g.daftar.forEach { DaftarBelanja(m, it) }
        g.sesudah?.let { (waktu, langkah) -> Lipat("sesudah${g.nama}", judul = { Teks("Pulang belanja, langsung kerjakan", tebal = true); Redup(waktu) }) { Butir(langkah, nomor = true) } }
    }
    Bagian {
        Judul("Belanja online"); Redup("Isi sisa stok sekarang. Setelah itu sisanya berkurang sendiri tiap hari, batas pesan dihitung ${p.kirimHari / 7} minggu sebelum habis, dan pengingatnya muncul di Hari ini 3 hari sebelumnya.")
        h.stokOnline.forEach { StokBarang(m, it) }
    }
    Bagian { Judul("Sudah ada di rumah", ukuran = 21); p.stok.forEach { (a, b, x) -> Column { Teks(tebalLalu(a, ": $b")); Redup(x) } } }
    Bagian { Redup(p.ulang); Tombol("Mulai bulan baru") { c.hapusCek("r_") } }
}
@Composable
private fun DaftarBelanja(m: Milik, d: Daftar) {
    val c = m.catatan; val h = m.hitung; val beres = d.barang.indices.count { c.cek(d.kunci + it) }
    Lipat(d.kunci, beres in 1 until d.barang.size, { Teks(rupiah(h.biaya(d)), tebal = true) }, judul = { Teks(d.judul, tebal = true); Redup(if (beres == d.barang.size) "Sudah belanja" else "$beres dari ${d.barang.size} dibeli") }) {
        Batang(beres / d.barang.size.toFloat())
        d.barang.forEachIndexed { i, b -> val k = d.kunci + i; val ya = c.cek(k)
            Column(Modifier.padding(top = 4.dp)) {
                Centang(ya, { c.aturCek(k, it) }, Modifier.fillMaxWidth()) { Column(Modifier.weight(1f)) {
                    Teks("${b.nama} · ${b.jumlah}", tebal = !ya, warna = if (ya) LokalWarna.current.redup else LokalWarna.current.tinta, coret = ya)
                    if (b.bagi.isNotEmpty()) Teks(tebalLalu("Bagi: ", b.bagi)); if (b.simpan.isNotEmpty()) Teks(tebalLalu("Simpan: ", b.simpan), warna = LokalWarna.current.redup)
                } }
                HargaBarang(b.nama, b.satuan, h.harga(b), h.biaya(b)) { c.aturHarga(b.nama, it) }
            } }
    }
}
/** Isian yang tersimpan sambil diketik. Tulisannya baru dirapikan setelah kolomnya ditinggalkan, supaya kursor tidak melompat. */
@Composable
private fun IsianSimpan(label: String, nilai: String, jenis: KeyboardType, modifier: Modifier = Modifier, contoh: String = "", simpan: (String) -> Unit) {
    var t by rememberSaveable { mutableStateOf(nilai) }; var fokus by remember { mutableStateOf(false) }; val pengatur = LocalFocusManager.current
    LaunchedEffect(nilai, fokus) { if (!fokus) t = nilai }
    Isian(label, t, { t = it; simpan(it) }, modifier.onFokus { fokus = it }, contoh, jenis, selesai = { pengatur.clearFocus() })
}
@Composable
private fun HargaBarang(nama: String, satuan: String, harga: Int, biaya: Int, ubah: (String) -> Unit) = Row(Modifier.fillMaxWidth().padding(start = 38.dp, bottom = 12.dp), Arrangement.spacedBy(12.dp), Alignment.Bottom) {
    IsianSimpan("Harga per $satuan (Rp)", ribuan(harga), KeyboardType.Number, Modifier.width(150.dp).semantics { contentDescription = "Harga $nama per $satuan" }, simpan = ubah)
    Teks(rupiah(biaya), Modifier.weight(1f).padding(bottom = 13.dp), tebal = true, rata = TextAlign.End)
}
@Composable
private fun StokBarang(m: Milik, o: StokOnline) {
    val b = o.barang; val c = m.catatan; val h = m.hitung
    Column(Modifier.padding(vertical = 8.dp), Arrangement.spacedBy(6.dp)) {
        Teks(b.nama, tebal = true); Redup(b.ket)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IsianSimpan("Sisa (${b.satuan})", o.sisa?.let { koma(it) } ?: "", KeyboardType.Decimal, Modifier.weight(1f), contoh = "Belum diisi") { c.aturOnline(b.id, it, maxOf(hariIni(), h.mulai)) }
            IsianSimpan("Harga per ${b.isi} ${b.satuan} (Rp)", ribuan(h.hargaOnline(b)), KeyboardType.Number, Modifier.weight(1f)) { c.aturHarga("@" + b.id, it) }
        }
        when { o.sisa == null -> Redup("Belum diisi, jadi belum ada pengingat. Kalau kosong, isi 0."); o.sisa == 0.0 -> Teks("Habis, pesan sekarang.", tebal = true); else -> Teks("Pesan paling lambat ${o.pesan.tulis()}, habis sekitar ${o.habis.tulis()}.", tebal = o.lagi <= 3) }
    }
}

@Composable
private fun Resep(m: Milik) {
    val p = m.program
    Bagian(true) { Redup("Nilai gizi resep utama dihitung untuk lauknya saja. Ditambah pasangan karbo dan sayur, satu porsi makan jadi sekitar 450 sampai 600 kkal.") }
    Lipat("enak", judul = { Teks("Biar makin enak tanpa tambah kalori", tebal = true) }) { Butir(p.enak) }
    listOf("Sambal dan bumbu dasar" to p.sambal, "Lauk utama" to p.lauk, "Minuman dan snack dingin" to p.minuman).forEach { (judul, daftar) -> Judul(judul, Modifier.padding(top = 18.dp, bottom = 10.dp)); daftar.forEach { SatuResep(it) } }
}
@Composable
private fun SatuResep(r: Resep) = Lipat("resep${r.judul}", kanan = { Redup("${r.gizi[0]} kkal") }, judul = { Teks(r.judul, tebal = true); Redup(r.porsi + if (r.waktu.isEmpty()) "" else ", ${r.waktu}") }) {
    ciri(r).takeIf { it.isNotEmpty() }?.let { Redup(it) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { listOf("${r.gizi[0]}" to "kkal", "${r.gizi[1]} g" to "protein", "${r.gizi[2]} g" to "karbo", "${r.gizi[3]} g" to "lemak").forEach { (a, b) -> Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }) { Judul(a, ukuran = 24, kepala = false, baris = 1); Redup(b) } } }
    Judul("Bahan", Modifier.padding(top = 8.dp), 21); Butir(r.bahan)
    Judul("Langkah", Modifier.padding(top = 8.dp), 21); Butir(r.langkah, nomor = true)
    if (r.pasangan.isNotEmpty()) Teks(tebalLalu("Pasangan: ", r.pasangan)); listOf(r.simpan, r.catatan).filter { it.isNotEmpty() }.forEach { Redup(it) }
}

@Composable
private fun TabelLatihan(m: Milik) {
    val p = m.program; val f = m.hitung.fase; val x = p.latihan.getValue(f.nama)
    Bagian(true) { Judul("Latihan ${f.nama}"); Redup(p.teks.getValue("latihan")); Tabel(p.jadwalLatihan.map { listOf(it.first, it.second) }, listOf(.32f, 1f), tebalKolom = 0) }
    listOf("Kekuatan A" to x.a, "Kekuatan B" to x.b).forEach { (judul, isi) -> Bagian { Judul(judul, ukuran = 21); isi.forEachIndexed { i, g -> if (i > 0) Garis(); Column(Modifier.padding(vertical = 3.dp)) { Teks(g.nama, tebal = true); Teks(g.set); Redup("${g.alat}. ${if (g.tempo == "-") "" else "Tempo ${g.tempo}. "}Istirahat ${g.istirahat}.") } } } }
    Bagian { (listOf("Stepper" to x.stepper, "Cara naik level" to x.progres) + p.gerak).forEach { (a, b) -> Judul(a, Modifier.padding(top = 4.dp), 21); Teks(b) } }
    Perhatian("Kapan harus berhenti") { Butir(p.berhenti) }
    Redup("Latihan fase lain berganti sendiri sesuai berat badan terakhir yang kamu catat.", Modifier.padding(bottom = 16.dp))
}
@Composable
private fun SemuaJadwal(m: Milik) = m.program.jadwal.entries.forEachIndexed { i, (k, j) -> Lipat("jadwal$k", k == m.hitung.kunciJadwal(hariIni()), garis = i > 0, judul = { Judul(j.judul, ukuran = 21) }) { BarisJam(j.baris) } }
@Composable
private fun Aturan(m: Milik) {
    val p = m.program
    Bagian(true) { Judul("${p.fase.size} fase menuju ${p.fase.last().ke} kg"); p.fase.forEach { f -> Column(Modifier.padding(bottom = 6.dp)) { Teks("${f.nama}: ${f.dari} ke ${f.ke} kg", tebal = true); Teks("${ribuan(f.kkal)} kkal sehari, sekitar ${f.minggu} minggu"); Redup("Protein ${f.protein} g, karbo ${f.karbo} g, lemak ${f.lemak} g. Turun sekitar ${koma(f.laju)} kg per minggu.") } }; Teks(p.teks.getValue("fase")) }
    Bagian { Judul("Aturan cepat", ukuran = 21); Butir(p.aturan); Redup(p.teks.getValue("hindari")) }
    Judul("Kalau ada acara", Modifier.padding(top = 14.dp, bottom = 10.dp)); p.acara.forEach { (a, b) -> Lipat("acara$a", judul = { Teks(a, tebal = true) }) { Butir(b) } }
    (p.kebiasaan + ("Oat itu apa?" to p.oat)).forEach { (a, b) -> Bagian { Judul(a, ukuran = 21); Butir(b) } }
}
