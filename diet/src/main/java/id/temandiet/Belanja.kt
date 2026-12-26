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

@Composable
fun Belanja(m: Milik) {
    val p = m.program; val h = m.hitung; val c = m.catatan; val w = LokalWarna.current; val arah = LokalArah.current; val total = h.belanjaSebulan; val lewat = total > p.budget
    Row(verticalAlignment = Alignment.Bottom) { Judul(rupiah(total), Modifier.weight(1f).alignByBaseline(), 38, kepala = false, baris = 1); Teks(if (lewat) "lewat ${rupiah(total - p.budget)}" else "sisa ${rupiah(p.budget - total)}", Modifier.alignByBaseline(), 15, tebal = true, warna = if (lewat) w.cabai else w.redup) }
    Batang(total / p.budget.toFloat(), Modifier.padding(top = 8.dp, bottom = 16.dp)); if (lewat) Redup(p.teks.getValue("lewat"), Modifier.padding(bottom = 10.dp))
    p.putaran.flatMap { it.daftar }.groupBy { it.judul }.entries.sortedBy { urutanTanggal(it.key) }.forEach { (judul, daftar) -> val jumlah = daftar.sumOf { it.barang.size }; val beres = daftar.sumOf { d -> d.barang.indices.count { c.cek(d.kunci + it) } }
        Garis(); Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { arah.buka("belanja:$judul") }.heightIn(min = 68.dp).padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Cincin(beres, jumlah); Column(Modifier.weight(1f)) { Teks(judul, tebal = true); Redup(if (beres == jumlah) "selesai" else "$beres dari $jumlah barang") }; Teks(rupiah(daftar.sumOf { h.biaya(it) }), tebal = true); Icon(Gambar.Kanan, null, Modifier.size(18.dp), tint = w.redup) } }
    KepalaBagian2("Beli online", "${rupiah(h.onlineSebulan)} sebulan")
    h.stokOnline.forEachIndexed { i, o -> if (i > 0) Garis(); val hari = selisih(hariIni(), o.habis); val genting = o.sisa != null && o.lagi <= 3
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { arah.lembar = "online:${o.barang.id}" }.heightIn(min = 60.dp).padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) { Teks(kalimat(o.barang.nama), tebal = true, baris = 1); if (o.sisa != null) Box(Modifier.fillMaxWidth().height(6.dp).background(w.garis, RoundedCornerShape(3.dp))) { Box(Modifier.fillMaxWidth((hari / 90f).coerceIn(.02f, 1f)).fillMaxHeight().background(if (genting) w.cabai else w.aksi, RoundedCornerShape(3.dp))) } }
            Teks(if (o.sisa == null) "isi stok" else if (o.sisa == 0.0) "habis" else "$hari hari", ukuran = 15, tebal = true, warna = if (genting) w.cabai else w.redup) } }
    Garis(); Baris(Gambar.Kotak, "Sudah ada di rumah") { arah.buka("stok") }
    var yakin by remember { mutableStateOf(false) }; Garis(); Baris(Gambar.Segar, if (yakin) "Ketuk lagi untuk hapus centang" else "Mulai bulan baru", panah = false) { if (yakin) c.hapusCek("r_"); yakin = !yakin }
}
@Composable
private fun KepalaBagian2(judul: String, kanan: String) { Garis(); Spacer(Modifier.height(22.dp)); KepalaBagian(judul, kanan); Spacer(Modifier.height(2.dp)) }
/** "Sabtu 9 Jan" diurutkan menurut tanggal. Bulan awal tahun dianggap sesudah Desember. */
private fun urutanTanggal(t: String): Int { val x = Regex("(\\d+) (\\w{3})").find(t) ?: return 9999; val b = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des").indexOf(x.groupValues[2]); return (if (b < 6) b + 12 else b) * 31 + x.groupValues[1].toInt() }
@Composable
private fun Cincin(isi: Int, dari: Int) { val w = LokalWarna.current
    Box(Modifier.size(36.dp).drawBehind { val t = 5.dp.toPx(); val g = androidx.compose.ui.graphics.drawscope.Stroke(t, cap = androidx.compose.ui.graphics.StrokeCap.Round); val s = Size(size.width - t, size.height - t); val o = Offset(t / 2, t / 2); drawArc(w.garis, 0f, 360f, false, o, s, style = g); if (isi > 0) drawArc(w.aksi, -90f, 360f * isi / dari, false, o, s, style = g) }, Alignment.Center) { if (isi == dari) Icon(Gambar.Cek, null, Modifier.size(16.dp), tint = w.aksi) } }

@Composable
fun HalamanBelanja(m: Milik, judul: String) { val c = m.catatan; val h = m.hitung; val w = LokalWarna.current; val arah = LokalArah.current
    val isi = m.program.putaran.withIndex().flatMap { (gi, g) -> g.daftar.withIndex().filter { it.value.judul == judul }.map { Triple(gi, it.index, it.value) } }
    Isi {
        isi.forEach { (gi, di, d) -> KepalaBagian(m.program.putaran[gi].nama, rupiah(h.biaya(d))).also { }; Spacer(Modifier.height(4.dp))
            d.barang.forEachIndexed { i, b -> if (i > 0) Garis(); val ya = c.cek(d.kunci + i)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Centang(ya, { c.aturCek(d.kunci + i, it) }, Modifier.weight(1f)) { Column(Modifier.weight(1f)) { Teks(b.nama, tebal = !ya, warna = if (ya) w.redup else w.tinta, coret = ya); Redup(b.jumlah) } }
                    Row(Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClickLabel = "Harga dan cara simpan ${b.nama}", role = Role.Button) { arah.lembar = "barang:$gi:$di:$i" }.heightIn(min = 52.dp).padding(start = 10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Teks(ribuan(h.biaya(b)), warna = if (ya) w.redup else w.tinta); Icon(Gambar.Kanan, null, Modifier.size(18.dp), tint = w.redup) } } }
            Spacer(Modifier.height(26.dp)) }
        if (isi.any { m.program.putaran[it.first].sesudah != null }) Tombol("Sesampai di rumah", Modifier.fillMaxWidth(), utama = true) { arah.buka("pulang:$judul") }
    }
}
@Composable
fun HalamanPulang(m: Milik, judul: String) = Isi { val c = m.catatan
    m.program.putaran.forEachIndexed { gi, g -> val s = g.sesudah; if (s != null && g.daftar.any { it.judul == judul }) { Spacer(Modifier.height(14.dp)); KepalaBagian(g.nama, s.first.removeSuffix(" setelah pulang"))
        s.second.forEachIndexed { i, x -> if (i > 0) Garis(); val k = "r_s${gi}_$i"; BarisCek(x, c.cek(k)) { c.aturCek(k, it) } } } } }
@Composable
fun LembarBarang(m: Milik, b: Barang) { val c = m.catatan; val h = m.hitung
    Row(Modifier.padding(bottom = 14.dp)) { Judul(b.nama, Modifier.weight(1f)); Judul(rupiah(h.biaya(b)), kepala = false) }
    IsianSimpan("Harga per ${b.satuan} (Rp)", ribuan(h.harga(b)), KeyboardType.Number, Modifier.fillMaxWidth()) { c.aturHarga(b.nama, it) }
    listOf("Cara bagi" to b.bagi, "Simpan" to b.simpan).filter { it.second.isNotEmpty() }.forEach { (a, t) -> Teks(a, Modifier.padding(top = 16.dp), tebal = true); Teks(t) }
}
@Composable
fun LembarOnline(m: Milik, o: StokOnline) { val b = o.barang; val c = m.catatan; val h = m.hitung
    Judul(kalimat(b.nama)); Redup(b.ket, Modifier.padding(top = 2.dp, bottom = 16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        IsianSimpan("Sisa (${b.satuan})", o.sisa?.let { koma(it) } ?: "", KeyboardType.Decimal, Modifier.weight(1f), contoh = "Belum diisi") { c.aturOnline(b.id, it, maxOf(hariIni(), h.mulai)) }
        IsianSimpan("Harga per ${b.isi} ${b.satuan}", ribuan(h.hargaOnline(b)), KeyboardType.Number, Modifier.weight(1f)) { c.aturHarga("@" + b.id, it) }
    }
    Teks(if (o.sisa == null) "Isi sisanya supaya ada pengingat. Kalau kosong, isi 0." else if (o.sisa == 0.0) "Habis, pesan sekarang." else "Pesan paling lambat ${o.pesan.tulis()}. Habis sekitar ${o.habis.tulis()}.", Modifier.padding(top = 14.dp), tebal = o.sisa != null && o.lagi <= 3)
}
/** Isian yang tersimpan sambil diketik. Tulisannya baru dirapikan setelah kolomnya ditinggalkan, supaya kursor tidak melompat. */
@Composable
private fun IsianSimpan(label: String, nilai: String, jenis: KeyboardType, modifier: Modifier = Modifier, contoh: String = "", simpan: (String) -> Unit) {
    var t by rememberSaveable { mutableStateOf(nilai) }; var fokus by remember { mutableStateOf(false) }; val pengatur = LocalFocusManager.current
    LaunchedEffect(nilai, fokus) { if (!fokus) t = nilai }
    Isian(label, t, { t = it; simpan(it) }, modifier.onFokus { fokus = it }, contoh, jenis, selesai = { pengatur.clearFocus() })
}
