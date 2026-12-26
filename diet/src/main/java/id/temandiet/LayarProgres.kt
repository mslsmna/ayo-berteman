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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LayarProgres(m: Milik) {
    val c = m.catatan; val h = m.hitung; val arah = LokalArah.current; val awal = c.beratAwal; val kini = c.beratKini; val target = c.target; val beda = awal - kini
    Papan {
        Row(Modifier.padding(top = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f)) { Judul(koma(kini), Modifier.alignByBaseline(), 84, baris = 1); Judul("kg", Modifier.padding(start = 6.dp).alignByBaseline(), 26, kepala = false) }
            Tombol("Catat", utama = true) { arah.lembar = "catat:bb" }
        }
        Batang(if (awal > target) (beda / (awal - target)).toFloat() else 0f)
        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 18.dp), Arrangement.SpaceBetween) { Teks(koma(awal), ukuran = 15); Teks(if (beda > .04) "turun ${koma(beda)} kg" else if (beda < -.04) "naik ${koma(-beda)} kg" else "", ukuran = 15, tebal = true); Teks(koma(target), ukuran = 15) }
    }
    Isi {
        Spacer(Modifier.height(14.dp)); KepalaBagian("${koma(target)} kg", h.tanggalTarget.tulis()); Spacer(Modifier.height(6.dp)); GrafikBerat(m)
        Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 20.dp), Arrangement.spacedBy(8.dp)) {
            AngkaKecil(h.rata7?.let { koma(it) } ?: "-", "rata-rata 7 hari", Modifier.weight(1.25f)); AngkaKecil(c.pinggang.lastOrNull()?.let { "${koma(it.nilai)} cm" } ?: "-", "pinggang", Modifier.weight(1f).clickable(onClickLabel = "Catat pinggang") { arah.lembar = "catat:lp" }); AngkaKecil(h.imt?.let { koma(it) } ?: "-", "IMT", Modifier.weight(.7f)) }
        Garis(); TujuhHari(m); Garis(); Baris(Gambar.Jam, "Riwayat") { arah.buka("riwayat") }; LaporanPdf(m); Garis()
    }
}
/** Tujuh hari terakhir sebagai kotak: makin penuh, makin sesuai rencana. */
@Composable
private fun TujuhHari(m: Milik) { val c = m.catatan; val w = LokalWarna.current; val h = m.hitung; val hari = (6L downTo 0L).map { hariIni().minusDays(it) }
    Column(Modifier.padding(vertical = 18.dp).clearAndSetSemantics { contentDescription = hari.joinToString(". ") { t -> c.log(t).let { "${t.hari}: makan ${it.makan.size}, air ${it.air} gelas, latihan ${if (it.gerak) "sudah" else "belum"}" } } }, Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Spacer(Modifier.width(32.dp)); hari.forEach { Teks(it.hari.take(3), Modifier.weight(1f), 13, tebal = it == hariIni(), warna = w.redup, rata = TextAlign.Center, baris = 1) } }
        listOf<Pair<androidx.compose.ui.graphics.vector.ImageVector, (LogHari, java.time.LocalDate) -> Float>>(Gambar.Panci to { l, t -> l.makan.size / h.mingguMenu(maxOf(0, h.hariKe(t)))[h.hariKe(t).mod(7)].makan.size.toFloat() }, Gambar.Tetes to { l, _ -> l.air / Catatan.AIR_TARGET.toFloat() }, Gambar.Latihan to { l, _ -> if (l.gerak) 1f else 0f }).forEach { (ikon, nilai) ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Icon(ikon, null, Modifier.size(24.dp), tint = w.aksi); Spacer(Modifier.width(2.dp))
                hari.forEach { t -> val v = nilai(c.log(t), t).coerceIn(0f, 1f); Box(Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(6.dp)).background(w.tipis), Alignment.BottomCenter) { Box(Modifier.fillMaxWidth().fillMaxHeight(v).background(w.aksi)) } } } }
    }
}
@Composable
fun HalamanRiwayat(m: Milik) = Isi { val c = m.catatan; var apa by rememberSaveable { mutableStateOf("bb") }
    Pilihan(listOf("bb" to "Berat", "lp" to "Pinggang"), apa, Modifier.padding(vertical = 14.dp)) { apa = it }
    val d = if (apa == "bb") c.berat else c.pinggang; val satuan = if (apa == "bb") "kg" else "cm"
    if (d.isEmpty()) Redup("Belum ada catatan.")
    d.mapIndexed { i, x -> Triple(x.tanggal.tulis(), "${koma(x.nilai)} $satuan", if (i == 0) "" else (x.nilai - d[i - 1].nilai).let { if (kotlin.math.abs(it) < .05) "0" else (if (it > 0) "+" else "−") + koma(kotlin.math.abs(it)) }) }.takeLast(90).reversed().forEachIndexed { i, (a, b, s) -> if (i > 0) Garis()
        Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), Arrangement.spacedBy(10.dp)) { Teks(a, Modifier.weight(1.3f)); Teks(b, Modifier.weight(1f), tebal = true); Redup(s, Modifier.width(52.dp), TextAlign.End) } } }

/** Mencatat berat, pinggang, atau air. Angkanya mulai dari catatan terakhir, jadi biasanya cukup beberapa ketukan. */
@Composable
fun LembarCatat(m: Milik, awal: String, tutup: () -> Unit) {
    val c = m.catatan; val w = LokalWarna.current; var apa by rememberSaveable { mutableStateOf(awal) }; var salah by remember(apa) { mutableStateOf(false) }
    Pilihan(listOf("bb" to "Berat", "lp" to "Pinggang", "air" to "Air"), apa) { apa = it }
    if (apa == "air") { val air = c.log(hariIni()).air
        PengaturAngka({ c.aturAir(air - 1) }, { c.aturAir(air + 1) }) { Judul("$air", ukuran = 84, baris = 1, kepala = false) }; Redup("gelas hari ini", Modifier.fillMaxWidth(), TextAlign.Center); Tombol("Selesai", Modifier.fillMaxWidth().padding(top = 18.dp), utama = true, tekan = tutup)
    } else key(apa) {
        val mula = if (apa == "bb") c.beratKini else c.pinggang.lastOrNull()?.nilai ?: 90.0; var t by rememberSaveable { mutableStateOf(koma(mula)) }
        fun geser(b: Double) { t = koma((angka(t) + b).coerceIn(0.0, 400.0)); salah = false }
        fun simpan() { if (if (apa == "bb") c.catatBerat(t) else c.catatPinggang(t)) tutup() else salah = true }
        PengaturAngka({ geser(-.1) }, { geser(.1) }) { val u = with(androidx.compose.ui.platform.LocalDensity.current) { 84.dp.toSp() }
            BasicTextField(t, { t = it.take(6); salah = false }, Modifier.fillMaxWidth().semantics { contentDescription = if (apa == "bb") "Berat dalam kg" else "Pinggang dalam cm" }, textStyle = TextStyle(w.tinta, u, FontWeight.ExtraBold, fontFamily = Rapat, textAlign = TextAlign.Center, fontFeatureSettings = "tnum"), singleLine = true, cursorBrush = SolidColor(w.aksi),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done), keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { simpan() })) }
        Redup(if (salah) "Cek lagi angkanya." else if (apa == "bb") "kg pagi ini" else "cm, sejajar pusar", Modifier.fillMaxWidth(), TextAlign.Center); Tombol("Simpan", Modifier.fillMaxWidth().padding(top = 18.dp), utama = true) { simpan() }
    }
}
@Composable
private fun PengaturAngka(kurang: () -> Unit, tambah: () -> Unit, tengah: @Composable BoxScope.() -> Unit) { val w = LokalWarna.current
    Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) { listOf(Triple(Gambar.Kurang, "Kurangi", kurang), null, Triple(Gambar.Tambah, "Tambah", tambah)).forEach { x -> if (x == null) Box(Modifier.weight(1f), Alignment.Center, content = tengah)
        else Box(Modifier.size(60.dp).clip(CircleShape).background(w.tipis).clickable(role = Role.Button, onClick = x.third), Alignment.Center) { Icon(x.first, x.second, Modifier.size(28.dp), tint = w.tinta) } } } }

@Composable
private fun GrafikBerat(m: Milik) {
    val w = LokalWarna.current; val ctx = LocalContext.current; val h = m.hitung; val data = remember(m.catatan.cadangan()) { Grafik(h) }; val huruf = remember { ctx.resources.getFont(R.font.sofia_tebal) }
    Canvas(Modifier.fillMaxWidth().widthIn(max = 688.dp).aspectRatio(1.72f).semantics { contentDescription = "Perkiraan berat dari ${koma(h.perkiraan.first().kg)} kg sampai ${koma(h.perkiraan.last().kg)} kg pada ${h.tanggalTarget.tulis()}" }) {
        val s = size.width / 360f; drawIntoCanvas { k -> k.nativeCanvas.save(); k.nativeCanvas.scale(s, s); data.gambar(k.nativeCanvas, size.height / s, huruf, w.tinta.toArgb(), w.redup.toArgb(), w.aksi.toArgb(), w.cabai.toArgb()); k.nativeCanvas.restore() }
    }
}
@Composable
private fun LaporanPdf(m: Milik) {
    val ctx = LocalContext.current; val lingkup = rememberCoroutineScope(); var ket by rememberSaveable { mutableStateOf("") }
    val simpan = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri -> if (uri != null) lingkup.launch {
        ket = withContext(Dispatchers.IO) { try { ctx.contentResolver.openOutputStream(uri, "wt")!!.use { Laporan(ctx, m).tulis(it) }; "tersimpan" } catch (e: Exception) { "gagal, coba lagi" } }
    } }
    Garis(); Baris(Gambar.Unduh, "Laporan PDF", kanan = ket) { ket = ""; simpan.launch("Progres Teman Diet ${hariIni()}.pdf") }
}
