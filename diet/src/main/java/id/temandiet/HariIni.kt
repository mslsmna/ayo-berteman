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
fun LayarHariIni(m: Milik) {
    val h = m.hitung; val c = m.catatan; val arah = LokalArah.current; val f = h.fase; val hari = hariIni(); val n = h.hariKe(hari); val sebelum = n < 0
    val menu = h.menuHariIni; val log = c.log(hari); val dimakan = menu.makan.filterIndexed { i, _ -> i in log.makan }
    val sisa = f.kkal - dimakan.sumOf { it.kkal }
    val pas = !sebelum && sisa <= 0 && -sisa <= f.kkal * .08   // angka menu perkiraan, selisih kecil dianggap pas
    var pilih by rememberSaveable { mutableIntStateOf(-1) }
    val i = if (pilih in menu.makan.indices) pilih else menu.makan.indices.firstOrNull { it !in log.makan } ?: 0
    Papan {
        PekanIni(m)
        Row(Modifier.semantics(mergeDescendants = true) { }.padding(top = 14.dp, bottom = 12.dp), verticalAlignment = Alignment.Bottom) {
            Judul(if (pas) "Pas" else ribuan(kotlin.math.abs(sisa)), Modifier.alignByBaseline(), 84, baris = 1)
            Judul(if (sebelum) "kkal sehari" else if (pas) "target hari ini" else if (sisa < 0) "kkal lewat" else "kkal lagi", Modifier.padding(start = 8.dp).alignByBaseline(), 26, kepala = false)
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 20.dp), Arrangement.spacedBy(14.dp)) {
            listOf(Triple("protein", dimakan.sumOf { it.protein }, f.protein), Triple("karbo", dimakan.sumOf { it.karbo }, f.karbo), Triple("lemak", dimakan.sumOf { it.lemak }, f.lemak)).forEach { (nama, v, target) ->
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }) { Batang(v / target.toFloat(), Modifier.padding(bottom = 5.dp)); Teks("$v/$target g $nama", ukuran = 14, baris = 1) }
            }
        }
    }
    Isi {
        PetakMakan(menu, if (sebelum) emptySet() else log.makan, i, Modifier.padding(top = 14.dp, bottom = 18.dp)) { pilih = it }
        MakanIni(m, menu.makan[i], if (sebelum) null else i in log.makan) { ya -> c.centangMakan(i, ya); pilih = -1 }
        Spacer(Modifier.height(18.dp))
        if (sebelum) { Judul("${-n} hari lagi mulai", Modifier.padding(bottom = 4.dp)); m.program.persiapan.mulai.forEachIndexed { k, x -> Garis(); BarisCek(x, c.cek("awal$k")) { c.aturCek("awal$k", it) } } }
        else {
            h.harusPesan.forEach { o -> Garis(); Baris(Gambar.Keranjang, "Pesan ${kalimat(o.barang.nama).lowercase()}", kanan = if (o.sisa == 0.0) "habis" else if (o.lagi < 0) "sudah lewat" else if (o.lagi == 0) "hari ini" else "${o.lagi} hari lagi", warna = LokalWarna.current.cabai) { arah.lembar = "online:${o.barang.id}" } }
            NantiMalam(m, menu)
            Garis(); Baris(Gambar.Latihan, h.namaLatihan(hari.dayOfWeek.value - 1), kanan = if (log.gerak) "selesai" else "${m.penghitung.menit} menit") { arah.ke("gerak") }
            Garis(); AirPutih(c, log.air)
        }
    }
}

@Composable
private fun PekanIni(m: Milik) {
    val h = m.hitung; val w = LokalWarna.current; val n = h.hariKe(hariIni()); val awal = h.awalMinggu; val menu = h.mingguMenu(n)
    Row(Modifier.padding(top = 8.dp).fillMaxWidth(), Arrangement.spacedBy(3.dp), Alignment.CenterVertically) {
        for (i in 0..6) { val t = awal.plusDays(i.toLong()); val tuntas = h.tuntas(t, menu[i]); val kini = t == hariIni(); val b = RoundedCornerShape(6.dp); val warna = if (tuntas) w.papan else w.diPapan
            Column(Modifier.weight(1f).background(if (tuntas) w.diPapan else Color.Transparent, b).border(2.dp, if (kini) w.diPapan else Color.Transparent, b).padding(vertical = 5.dp).clearAndSetSemantics { contentDescription = "${t.hari} ${t.dayOfMonth} ${t.bulan}" + (if (kini) ", hari ini" else "") + if (tuntas) ", menu selesai" else "" }, horizontalAlignment = Alignment.CenterHorizontally) {
                Teks(t.hari.take(3), ukuran = 13, warna = warna, baris = 1); Judul(t.dayOfMonth.toString(), ukuran = 20, warna = warna, kepala = false, baris = 1) } }
        TombolAtur()
    }
}
/** Menu sehari sebagai gambar. Yang sudah dimakan diberi centang, yang dipilih diberi bingkai. */
@Composable
private fun PetakMakan(d: HariMenu, sudah: Set<Int>, pilih: Int, modifier: Modifier, tekan: (Int) -> Unit) { val w = LokalWarna.current
    Row(modifier.fillMaxWidth().selectableGroup(), Arrangement.spacedBy(8.dp)) {
        d.makan.forEachIndexed { i, x -> val ya = i in sudah; val b = RoundedCornerShape(14.dp)
            Column(Modifier.weight(1f, fill = false).widthIn(max = 100.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(b).background(if (ya) w.aksi.copy(alpha = .14f) else w.tipis).then(if (i == pilih) Modifier.border(2.5.dp, w.aksi, b) else Modifier)
                    .selectable(i == pilih, role = Role.Tab) { tekan(i) }.semantics { contentDescription = "${x.label}: ${x.nama}, ${x.kkal} kkal" + if (ya) ", sudah dimakan" else "" }, Alignment.Center) {
                    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(gambarMakanan(x.nama)), null, Modifier.fillMaxSize(.68f), alpha = if (ya) .35f else 1f)
                    if (ya) KotakCentang(true, 26.dp)
                }
                Teks(x.kkal.toString(), Modifier.clearAndSetSemantics { }, 14, tebal = i == pilih, warna = if (i == pilih) w.tinta else w.redup, baris = 1)
            }
        }
    }
}
@Composable
private fun MakanIni(m: Milik, x: Makan, sudah: Boolean?, ubah: (Boolean) -> Unit) { val arah = LokalArah.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "Lihat rinciannya", role = Role.Button) { arah.bukaMakan(m, x) }, Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Piring(x, 128.dp)
        Column(Modifier.weight(1f)) { Redup(x.label.substringBefore(" + ")); Judul(x.nama, ukuran = 25); if (x.pendamping.isNotEmpty()) Redup(x.pendamping.joinToString(", "), Modifier.padding(top = 3.dp)) }
    }
    if (sudah != null) Tombol(if (sudah) "Batalkan" else "Sudah dimakan", Modifier.fillMaxWidth().padding(top = 14.dp), utama = !sudah) { ubah(!sudah) }
}
/** Pekerjaan jam 21.00 supaya besok tinggal masak. */
@Composable
private fun NantiMalam(m: Milik, d: HariMenu) { val arah = LokalArah.current; val oat = m.program.persiapan.malam.getOrNull(hariIni().dayOfWeek.value - 1)?.third?.isNotEmpty() == true
    val isi = listOfNotNull(d.cair.takeIf { it.isNotEmpty() }?.joinToString(" dan ") { namaPendek(it) }?.let { "cairkan $it" }, if (oat) "rendam oat" else null)
    if (isi.isNotEmpty()) { Garis(); Baris(Gambar.Salju, isi.joinToString(", ").replaceFirstChar { it.uppercase() }, kanan = "21.00") { arah.buka("malam") } } }
@Composable
private fun AirPutih(c: Catatan, air: Int) { val w = LokalWarna.current
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Icon(Gambar.Tetes, null, Modifier.size(24.dp), tint = w.aksi)
        Row(Modifier.weight(1f)) { repeat(Catatan.AIR_TARGET) { i -> val isi = i < air
            // Ketuk gelas ke-n untuk mencatat n gelas, ketuk lagi gelas terakhir untuk menguranginya.
            Box(Modifier.weight(1f).height(48.dp).clickable(role = Role.Button) { c.aturAir(if (air == i + 1) i else i + 1) }.semantics { contentDescription = "Gelas ${i + 1}" + if (isi) ", sudah diminum" else "" }, Alignment.Center) {
                Box(Modifier.padding(horizontal = 2.dp).fillMaxWidth().height(28.dp).drawBehind {
                    val t = 1.5.dp.toPx(); val r = 5.dp.toPx(); val jalur = androidx.compose.ui.graphics.Path().apply { moveTo(t / 2, 0f); lineTo(t / 2, size.height - r); quadraticTo(t / 2, size.height - t / 2, r, size.height - t / 2); lineTo(size.width - r, size.height - t / 2); quadraticTo(size.width - t / 2, size.height - t / 2, size.width - t / 2, size.height - r); lineTo(size.width - t / 2, 0f) }
                    if (isi) drawPath(jalur, w.aksi); drawPath(jalur, w.aksi, style = androidx.compose.ui.graphics.drawscope.Stroke(t))
                }) } } }
        Teks("$air", Modifier.widthIn(min = 20.dp), tebal = true, rata = TextAlign.End)
    }
}

/** Rincian satu kali makan, muncul dari bawah kalau tidak ada resepnya. */
@Composable
fun LembarMakan(m: Milik, x: Makan) {
    Row(Modifier.padding(bottom = 16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Piring(x, 112.dp); Column(Modifier.weight(1f)) { Judul(x.nama); if (x.pendamping.isNotEmpty()) Redup(x.pendamping.joinToString(", ")) } }
    EmpatAngka(x.kkal, x.protein, x.karbo, x.lemak); if (x.catatan.isNotEmpty()) Teks(x.catatan, Modifier.padding(top = 14.dp))
    val r = m.program.cariResep(x); val arah = LokalArah.current; if (r != null) Tombol("Lihat resep", Modifier.fillMaxWidth().padding(top = 18.dp), utama = true) { arah.lembar = ""; arah.buka("resep:$r") }
}
@Composable
fun EmpatAngka(kkal: Int, p: Int, k: Int, l: Int) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { listOf("$kkal" to "kkal", "$p g" to "protein", "$k g" to "karbo", "$l g" to "lemak").forEach { (a, b) -> AngkaKecil(a, b, Modifier.weight(1f)) } }
