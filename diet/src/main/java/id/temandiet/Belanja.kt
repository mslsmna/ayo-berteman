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

/** Belanja sebulan sebagai garis waktu. Yang sudah lewat dan tidak dicentang langsung kelihatan. */
@Composable
fun Belanja(m: Milik) = Isi {
    val p = m.program; val h = m.hitung; val a = h.adaptif; val c = m.catatan; val w = LokalWarna.current; val arah = LokalArah.current; val total = h.belanjaSebulan; val lewat = total > p.budget
    val hari = a.jadwal.groupBy { it.tanggal!! }.toSortedMap(); val kunciDari = { isi: List<Kunjungan> -> isi.flatMap { v -> v.jenis.barang.map { v.kunci(it.nama) } } }
    val depan = hari.entries.firstOrNull { (t, isi) -> t >= hariIni() && !kunciDari(isi).all { c.cek(it) } }
    if (depan != null) { val (t, isi) = depan; val lagi = selisih(hariIni(), t); val semua = kunciDari(isi)
        Kartu(Modifier.padding(top = 16.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Teks(if (lagi == 0) "Belanja hari ini" else if (lagi == 1) "Belanja besok" else "Belanja berikutnya", ukuran = 13, tebal = true, warna = if (lagi <= 1) w.lampu else w.redup); Judul("${t.hari} ${t.dayOfMonth} ${t.bulan}", Modifier.padding(top = 2.dp), 24) }; Cap(Ikon.Keranjang, 52.dp, w.isiLembut) }
            Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(12.dp)) { AngkaLabel("${semua.size}", "barang", Modifier.weight(1f)); AngkaLabel(rupiah(isi.sumOf { h.biaya(it.jenis) }), "perkiraan", Modifier.weight(2f)) }
            Tombol("Buka daftar belanja", Modifier.fillMaxWidth().padding(top = 16.dp), utama = true) { arah.buka("belanja:$t") } } }
    Kartu(Modifier.padding(top = 12.dp)) { Label("Sebulan"); Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(12.dp)) { AngkaLabel(rupiah(angkaJalan(total)), "perkiraan belanja", Modifier.weight(1f)); AngkaLabel(rupiah(p.budget), "budget", Modifier.weight(1f), warna = w.redup) }
        Batang(total / p.budget.toFloat(), Modifier.padding(top = 14.dp), if (lewat) w.lampu else w.isi); Teks((if (lewat) "Lewat ${rupiah(total - p.budget)}." else "Sisa ${rupiah(p.budget - total)}."), Modifier.padding(top = 8.dp), 14, warna = if (lewat) w.lampu else w.redup); if (lewat) Redup(p.teks.getValue("lewat"), Modifier.padding(top = 4.dp), 14) }
    val berubah = a.berubah; if (berubah > 0) Row(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(w.lampuLembut).ketuk { arah.sub = "menu" }.padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Icon(Ikon.Tukar, null, Modifier.size(18.dp), tint = w.lampu); Teks("$berubah menu menyesuaikan", Modifier.weight(1f), 15, tebal = true, warna = w.lampu); Icon(Ikon.Kanan, null, Modifier.size(18.dp), tint = w.lampu) }
    Label("Jadwal belanja", Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp))
    Kartu(dalam = 14.dp) {
    Column(Modifier.drawBehind { val x = 12.dp.toPx(); drawLine(w.b3, Offset(x, 34.dp.toPx()), Offset(x, size.height - 40.dp.toPx()), 1.5.dp.toPx()) }) {
        hari.forEach { (t, isi) -> val semua = isi.flatMap { v -> v.jenis.barang.map { v.kunci(it.nama) to it } }; val ada = semua.count { c.cek(it.first) }; val kurang = if (t > hariIni()) emptyList() else isi.filter { a.disentuh(it) }.flatMap { v -> v.jenis.barang.filter { !c.cek(v.kunci(it.nama)) }.map { kalimat(it.nama).lowercase() } }
            Row(Modifier.fillMaxWidth().ketuk { arah.buka("belanja:$t") }.padding(vertical = 13.dp), Arrangement.spacedBy(16.dp)) { Simpul(ada / semua.size.toFloat(), t == hariIni())
                Column(Modifier.weight(1f)) { Row { Teks("${t.hari} ${t.dayOfMonth} ${t.bulan}", Modifier.weight(1f), tebal = true); Teks(rupiah(isi.sumOf { h.biaya(it.jenis) })) }; val lagi = selisih(hariIni(), t); Redup((if (ada == 0) "${semua.size} barang" else if (ada == semua.size) "lengkap" else "$ada dari ${semua.size}") + if (ada == semua.size || lagi < 0) "" else if (lagi == 0) ", hari ini" else if (lagi == 1) ", besok" else ", $lagi hari lagi", ukuran = 14)
                    if (kurang.isNotEmpty()) Teks("nggak ada: " + kurang.take(4).joinToString(", ") + if (kurang.size > 4) ", +${kurang.size - 4}" else "", Modifier.padding(top = 2.dp), 14, warna = w.lampu) } } } }
    a.kalauAda.forEach { v -> val ada = v.jenis.barang.filter { a.ada(it.nama) }; Garis(); Baris(Ikon.Keranjang, v.jenis.nama, kanan = if (ada.isEmpty()) "${v.jenis.barang.size} barang" else "${ada.size} ada") { arah.buka("belanja:kapan") } } }
    Row(Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp)) { Label("Beli online", Modifier.weight(1f)); Redup("${rupiah(h.onlineSebulan)} sebulan", ukuran = 13) }
    Kartu(dalam = 16.dp) { h.stokOnline.forEachIndexed { i, o -> if (i > 0) Garis(); val sisaHari = selisih(hariIni(), o.habis); val genting = o.sisa != null && o.lagi <= 3
        Row(Modifier.fillMaxWidth().ketuk { arah.lembar = "online:${o.barang.id}" }.heightIn(min = 62.dp).padding(vertical = 10.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) { Teks(kalimat(o.barang.nama), baris = 1); if (o.sisa != null) Batang(sisaHari / 120f, warna = if (genting) w.lampu else w.isi) }; Teks(if (o.sisa == null) "isi stok" else if (o.sisa == 0.0) "habis" else "$sisaHari hari", Modifier.widthIn(min = 62.dp), 15, warna = if (genting) w.lampu else w.redup, rata = TextAlign.End) } } }
}
@Composable
private fun Simpul(isi: Float, kini: Boolean) { val w = LokalWarna.current; val v by animateFloatAsState(isi, spring(stiffness = 120f), label = "simpul")
    Canvas(Modifier.padding(top = 1.dp).size(24.dp)) { val r = 8.dp.toPx(); drawCircle(w.kartu, r + 4.dp.toPx()); if (v >= .995f) drawCircle(w.isi, r) else { drawCircle(w.b1, r); drawArc(w.isi, -90f, 360 * v, true, Offset(center.x - r, center.y - r), Size(r * 2, r * 2)); drawCircle(if (kini) w.lampu else w.b5, r, style = Stroke(1.8.dp.toPx())) } } }

@Composable
fun HalamanBelanja(m: Milik, alamat: String) = Isi { val c = m.catatan; val h = m.hitung; val a = h.adaptif; val w = LokalWarna.current; val arah = LokalArah.current; val v = LocalView.current
    val stok = alamat == "kapan"; val isi = if (stok) a.kalauAda else a.jadwal.filter { it.tanggal.toString() == alamat }
    Redup(if (stok) "Centang berarti barangnya ada di rumah, jadi nggak perlu dibeli. Hapus centangnya kalau habis, menunya ikut menyesuaikan." else "Begitu ada satu yang kamu centang, yang belum dicentang di bagian ini dianggap nggak dapat, dan menunya ikut menyesuaikan.", Modifier.padding(bottom = 6.dp))
    val berubah = a.berubah; AnimatedVisibility(berubah > 0) { Baris(Ikon.Tukar, "$berubah menu menyesuaikan", warna = w.lampu) { arah.ke("dapur"); arah.sub = "menu" } }
    @Composable fun BarisBarang(k: Kunjungan, i: Int, garis: Boolean, pakai: String) { val b = k.jenis.barang[i]; val ya = if (stok) a.ada(b.nama) else c.cek(k.kunci(b.nama)); if (garis) Garis()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).ketuk(peran = androidx.compose.ui.semantics.Role.Checkbox) { v.getar(!ya); c.aturCek(k.kunci(b.nama), !ya) }.semantics(mergeDescendants = true) { toggleableState = if (ya) androidx.compose.ui.state.ToggleableState.On else androidx.compose.ui.state.ToggleableState.Off }.heightIn(min = 62.dp).padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Centangan(ya)
                Column { Teks(b.nama, warna = if (ya) w.redup else w.tinta); Redup(b.jumlah, ukuran = 14, miring = true); if (pakai.isNotEmpty()) Teks(pakai, Modifier.padding(top = 2.dp), 14, warna = w.isi) } }
            Row(Modifier.ketuk("Buka") { arah.lembar = "barang:${k.jenis.id}:$i" }.heightIn(min = 62.dp).padding(start = 12.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Teks(ribuan(h.biaya(b)), ukuran = 15, warna = if (ya) w.redup else w.tinta); Icon(Ikon.Kanan, "Harga dan cara simpan ${b.nama}", Modifier.size(17.dp), tint = w.redup) } } }
    if (stok) { val pakai = remember(m.program) { isi.associate { k -> k.jenis.id to k.jenis.barang.map { m.program.dipakaiDi(it.nama) } } }
        isi.forEach { k -> val daftar = pakai.getValue(k.jenis.id); val dipakai = k.jenis.barang.indices.filter { daftar[it].isNotEmpty() }; val lain = k.jenis.barang.indices - dipakai.toSet()
            if (isi.size > 1) KepalaBagian(k.jenis.nama, modifier = Modifier.padding(top = 18.dp, bottom = 2.dp))
            dipakai.forEachIndexed { n, i -> BarisBarang(k, i, n > 0, m.program.ringkasDipakai(daftar[i])) }
            if (lain.isNotEmpty()) { KepalaBagian("Belum dipakai di resep", modifier = Modifier.padding(top = 24.dp, bottom = 2.dp)); Redup("Camilan pilihan atau perlengkapan. Centangnya boleh dibiarkan.", Modifier.padding(bottom = 4.dp), 14)
                lain.forEachIndexed { n, i -> BarisBarang(k, i, n > 0, "") } } }
        return@Isi }
    isi.forEach { k -> val penuh = k.jenis.barang.all { c.cek(k.kunci(it.nama)) }
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Judul(k.jenis.nama, ukuran = 20); Redup(rupiah(h.biaya(k.jenis)), ukuran = 14, miring = true) }; TombolTeks(if (penuh) "Hapus centang" else "Centang semua", warna = w.tinta) { v.getar(true); c.centangSemua(k.jenis.barang.map { k.kunci(it.nama) }, !penuh) } }
        if (!a.disentuh(k)) Redup("Belum dicentang, jadi masih dianggap lengkap.", Modifier.padding(top = 2.dp), 14)
        k.jenis.barang.indices.forEach { i -> BarisBarang(k, i, i > 0, "") } }
    if (isi.any { it.jenis.sesudah != null }) Tombol("Sesampai di rumah", Modifier.fillMaxWidth().padding(top = 24.dp), utama = true) { arah.buka("pulang:$alamat") }
}
@Composable
fun HalamanPulang(m: Milik, alamat: String) = Isi { val c = m.catatan
    m.hitung.adaptif.jadwal.filter { it.tanggal.toString() == alamat }.forEach { k -> k.jenis.sesudah?.let { (waktu, langkah) -> KepalaBagian(k.jenis.nama, waktu.removeSuffix(" setelah pulang"), Modifier.padding(top = 18.dp, bottom = 2.dp)); langkah.forEachIndexed { i, x -> if (i > 0) Garis(); BarisCek(x, c.cek(k.kunciPulang(i))) { c.aturCek(k.kunciPulang(i), it) } }; if (k.jenis.tiap == 14) { val arah = LokalArah.current; Tombol("Lihat isi tiap plastik", Modifier.fillMaxWidth().padding(top = 12.dp), utama = true) { arah.buka("plastik") } } } } }
@Composable
fun LembarBarang(m: Milik, b: Barang) { val c = m.catatan; val h = m.hitung
    Row(Modifier.padding(bottom = 18.dp)) { Judul(b.nama, Modifier.weight(1f).alignByBaseline()); Angka(rupiah(h.biaya(b)), Modifier.alignByBaseline(), 24) }
    IsianSimpan("Harga per ${b.satuan} (Rp)", ribuan(h.harga(b)), KeyboardType.Number, Modifier.fillMaxWidth()) { c.aturHarga(b.nama, it) }
    listOf("Cara bagi" to b.bagi, "Simpan" to b.simpan).filter { it.second.isNotEmpty() }.forEach { (a, t) -> Redup(a, Modifier.padding(top = 18.dp), 14); Teks(t) }
    val arah = LokalArah.current; val resep = remember(b.nama) { m.program.dipakaiDi(b.nama) }
    if (resep.isNotEmpty()) { Redup("Dipakai di", Modifier.padding(top = 18.dp, bottom = 2.dp), 14); resep.forEachIndexed { n, i -> val r = m.program.semuaResep[i]; if (n > 0) Garis(); Baris(Ikon.makanan(r.judul), kalimat(r.judul)) { arah.buka("resep:$i") } } }
}
@Composable
fun LembarOnline(m: Milik, o: StokOnline) { val b = o.barang; val c = m.catatan; val h = m.hitung
    Judul(kalimat(b.nama)); Redup(b.ket, Modifier.padding(top = 3.dp, bottom = 20.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        IsianSimpan("Sisa (${b.satuan})", o.sisa?.let { koma(it) } ?: "", KeyboardType.Decimal, Modifier.weight(1f), contoh = "Belum diisi") { c.aturOnline(b.id, it, maxOf(hariIni(), h.mulai)) }
        IsianSimpan("Harga per ${b.isi} ${b.satuan}", ribuan(h.hargaOnline(b)), KeyboardType.Number, Modifier.weight(1f)) { c.aturHarga("@" + b.id, it) }
    }
    Teks(if (o.sisa == null) "Isi sisanya supaya ada pengingat. Kalau kosong, isi 0." else if (o.sisa == 0.0) "Habis, pesan sekarang." else "Pesan paling lambat ${o.pesan.tulis()}. Habis sekitar ${o.habis.tulis()}.", Modifier.padding(top = 18.dp), warna = if (o.sisa != null && o.lagi <= 3) LokalWarna.current.lampu else LokalWarna.current.tinta)
}
