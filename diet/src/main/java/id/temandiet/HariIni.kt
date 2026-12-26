package id.temandiet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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

@Composable
fun LayarHariIni(m: Milik, ke: (Tujuan) -> Unit) {
    val h = m.hitung; val c = m.catatan; val f = h.fase; val hari = hariIni(); val n = h.hariKe(hari); val sebelum = n < 0
    val menu = h.menuHariIni; val log = c.log(hari); val dimakan = menu.makan.filterIndexed { i, _ -> i in log.makan }
    val sisa = f.kkal - dimakan.sumOf { it.kkal }
    val pas = !sebelum && sisa <= 0 && -sisa <= f.kkal * .08   // angka menu perkiraan, selisih kecil dianggap pas
    Papan {
        PekanIni(m)
        Row(Modifier.semantics(mergeDescendants = true) { }.padding(top = 18.dp), verticalAlignment = Alignment.Bottom) {
            Judul(if (pas) "Pas" else ribuan(kotlin.math.abs(sisa)), Modifier.alignByBaseline(), 84, baris = 1)
            Judul(if (sebelum) "kkal sehari" else if (pas) "target hari ini" else if (sisa < 0) "kkal lewat target" else "kkal lagi", Modifier.padding(start = 8.dp).alignByBaseline(), 26, kepala = false)
        }
        Row(Modifier.padding(top = 12.dp, bottom = 16.dp).fillMaxWidth().height(40.dp).clearAndSetSemantics { contentDescription = "Sudah dimakan ${ribuan(dimakan.sumOf { it.kkal })} dari target ${ribuan(f.kkal)} kkal" }, Arrangement.spacedBy(3.dp)) {
            val w = LokalWarna.current
            menu.makan.forEachIndexed { i, x -> val ya = i in log.makan; Box(Modifier.weight(x.kkal.toFloat()).fillMaxHeight().background(if (ya) w.diPapan else w.papan2, RoundedCornerShape(3.dp)), Alignment.Center) { Judul(x.kkal.toString(), ukuran = 16, warna = if (ya) w.papan else w.diPapan, kepala = false, baris = 1) } }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 20.dp), Arrangement.spacedBy(14.dp)) {
            listOf(Triple("Protein", dimakan.sumOf { it.protein }, f.protein), Triple("Karbo", dimakan.sumOf { it.karbo }, f.karbo), Triple("Lemak", dimakan.sumOf { it.lemak }, f.lemak)).forEach { (nama, v, target) ->
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }) { Teks(nama, ukuran = 15); Judul("$v / $target g", ukuran = 22, kepala = false, baris = 1); Batang(v / target.toFloat(), Modifier.padding(top = 5.dp)) }
            }
        }
    }
    Isi {
        if (sebelum) {
            Bagian(true) { Judul("Sebelum mulai"); m.program.persiapan.mulai.forEachIndexed { i, x -> Centang(x, c.cek("awal$i")) { c.aturCek("awal$i", it) } }; Tombol("Buka daftar belanja", Modifier.fillMaxWidth()) { ke(Tujuan.Program("belanja")) } }
            Bagian { Judul("Menu hari pertama"); DaftarMenu(menu) }
        } else {
            if (h.harusPesan.isNotEmpty()) Perhatian("Waktunya pesan online") {
                h.harusPesan.forEach { o -> Teks(tebalLalu(o.barang.nama, if (o.sisa == 0.0) ": stok habis, pesan sekarang." else if (o.lagi < 0) ": lewat dari batas pesan (${o.pesan.tulis()}), pesan sekarang. Habis sekitar ${o.habis.tulis()}." else if (o.lagi == 0) ": pesan hari ini. Habis sekitar ${o.habis.tulis()}." else ": pesan paling lambat ${o.pesan.tulis()}. Habis sekitar ${o.habis.tulis()}.")) }
                Redup("Pengiriman dihitung ${m.program.kirimHari / 7} minggu. Kalau sudah pesan dan barangnya sampai, isi sisa stok yang baru."); TombolPolos("Isi sisa stok") { ke(Tujuan.Program("belanja")) }
            }
            Bagian(true) {
                KepalaBagian("Makan hari ini", "${dimakan.size} dari ${menu.makan.size}")
                if (h.catatanFase.isNotEmpty()) Redup(h.catatanFase)
                val lanjut = menu.makan.indices.firstOrNull { it !in log.makan }
                Column { menu.makan.forEachIndexed { i, x -> if (i > 0) Garis(); BarisMakan(x, i in log.makan, i == lanjut) { c.centangMakan(i, it) } } }
            }
            if (menu.cair.isNotEmpty()) Perhatian("Jam 21.00 malam ini") { Teks("Pindahkan ${menu.cair.joinToString(", ").lowercase()} dari freezer ke kulkas bawah buat besok.") }
        }
        Bagian(!sebelum && menu.cair.isNotEmpty()) { AirPutih(c, log.air) }
        Bagian {
            Judul("Latihan"); Teks(h.latihanHariIni)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Tombol("Buka latihan") { ke(Tujuan.Latihan) }; Centang(log.gerak, { c.aturGerak(it) }) { Teks("Sudah latihan", Modifier.padding(top = 1.dp)) } }
        }
        val jadwal = m.program.jadwal.getValue(h.kunciJadwal(hari)).baris; val kini = jam().toLocalTime().let { it.hour * 60 + it.minute }
        val berikut = if (sebelum) null else jadwal.firstOrNull { (a, _) -> a.split('.', ':').let { it[0].toInt() * 60 + (it.getOrNull(1)?.take(2)?.toIntOrNull() ?: 0) } >= kini }
        Lipat("jadwalHari", judul = { Judul("Jadwal hari ini", ukuran = 21); if (berikut != null) Redup("${berikut.first} ${berikut.second}", Modifier) }) { BarisJam(jadwal) }
        c.kondisi.takeIf { it.isNotEmpty() }?.let { k -> Bagian { Judul("Buat kondisimu", ukuran = 21); k.forEach { Teks(it) } } }
        Kaki()
    }
}

@Composable
private fun PekanIni(m: Milik) {
    val h = m.hitung; val w = LokalWarna.current; val n = h.hariKe(hariIni()); val awal = h.awalMinggu; val menu = h.mingguMenu(n)
    Row(Modifier.padding(top = 10.dp).fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        for (i in 0..6) { val t = awal.plusDays(i.toLong()); val tuntas = h.tuntas(t, menu[i]); val kini = t == hariIni(); val b = RoundedCornerShape(6.dp); val warna = if (tuntas) w.papan else w.diPapan
            Column(Modifier.weight(1f).background(if (tuntas) w.diPapan else Color.Transparent, b).border(2.dp, if (kini) w.diPapan else Color.Transparent, b).padding(vertical = 5.dp).clearAndSetSemantics { contentDescription = "${t.hari} ${t.dayOfMonth} ${t.bulan}" + (if (kini) ", hari ini" else "") + if (tuntas) ", menu selesai" else "" }, horizontalAlignment = Alignment.CenterHorizontally) {
                Teks(t.hari.take(3), ukuran = 14, warna = warna, baris = 1); Judul(t.dayOfMonth.toString(), ukuran = 21, warna = warna, kepala = false, baris = 1) } }
    }
}
@Composable
private fun BarisMakan(x: Makan, ya: Boolean, lanjut: Boolean, ubah: (Boolean) -> Unit) {
    val w = LokalWarna.current; val warna = if (ya) w.redup else w.tinta
    Row(Modifier.fillMaxWidth().toggleable(ya, role = Role.Checkbox, onValueChange = ubah).heightIn(min = 68.dp).padding(vertical = 12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        KotakCentang(ya, 28.dp)
        Column(Modifier.weight(1f)) {
            Teks(buildAnnotatedString { withStyle(SpanStyle(color = w.redup, fontSize = androidx.compose.ui.unit.TextUnit(15f, androidx.compose.ui.unit.TextUnitType.Sp))) { append(x.label) }; if (lanjut) withStyle(SpanStyle(color = w.cabai, fontWeight = FontWeight.Bold, fontSize = androidx.compose.ui.unit.TextUnit(15f, androidx.compose.ui.unit.TextUnitType.Sp))) { append("  berikutnya") } })
            Teks(x.judul, tebal = !ya, warna = warna)
        }
        Judul(x.kkal.toString(), ukuran = 24, warna = warna, kepala = false)
    }
}
@Composable
fun DaftarMenu(d: HariMenu) = Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    d.makan.forEach { x -> Column { Redup(x.label); Teks(x.judul, tebal = true); Redup("${x.kkal} kkal, ${x.protein} g protein"); if (x.catatan.isNotEmpty()) Redup(x.catatan) } }
}
@Composable
private fun AirPutih(c: Catatan, air: Int) {
    val w = LokalWarna.current
    KepalaBagian("Air putih", "$air dari ${Catatan.AIR_TARGET} gelas")
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clearAndSetSemantics { }, Arrangement.spacedBy(4.dp)) {
        repeat(Catatan.AIR_TARGET) { i -> val isi = i < air
            Box(Modifier.weight(1f).height(28.dp).drawBehind {
                val t = 1.5.dp.toPx(); val r = 5.dp.toPx(); val jalur = androidx.compose.ui.graphics.Path().apply { moveTo(t / 2, 0f); lineTo(t / 2, size.height - r); quadraticTo(t / 2, size.height - t / 2, r, size.height - t / 2); lineTo(size.width - r, size.height - t / 2); quadraticTo(size.width - t / 2, size.height - t / 2, size.width - t / 2, size.height - r); lineTo(size.width - t / 2, 0f) }
                if (isi) drawPath(jalur, w.aksi); drawPath(jalur, w.aksi, style = androidx.compose.ui.graphics.drawscope.Stroke(t))
            }) }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { Tombol("Tambah segelas", Modifier.weight(1f), utama = true, aktif = air < Catatan.AIR_MAKS) { c.aturAir(air + 1) }; Tombol("Kurangi", aktif = air > 0) { c.aturAir(air - 1) } }
}
@Composable
fun BarisJam(baris: List<Pair<String, String>>) = baris.forEach { (a, b) -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Teks(a, Modifier.width(52.dp), tebal = true); Teks(b, Modifier.weight(1f)) } }
@Composable
fun Kaki() { Garis(); Redup("Semua catatan cuma disimpan di HP ini. Angka kalori dan harga adalah perkiraan. Kalau punya penyakit (gula, darah tinggi, jantung, sendi) atau ragu, tanya dulu ke dokter atau puskesmas.", Modifier.padding(top = 16.dp)) }
