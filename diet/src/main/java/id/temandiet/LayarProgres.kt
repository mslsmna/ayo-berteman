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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LayarProgres(m: Milik) {
    val c = m.catatan; val h = m.hitung; val berat = c.berat; val awal = c.beratAwal; val kini = c.beratKini; val target = c.target; val beda = awal - kini
    Papan {
        Row(Modifier.padding(top = 8.dp)) { Judul(koma(kini), Modifier.alignByBaseline(), 84, baris = 1); Judul("kg", Modifier.padding(start = 8.dp).alignByBaseline(), 26, kepala = false) }
        Teks((if (berat.isEmpty()) "Berat awal. Belum ada timbangan yang dicatat." else if (beda > .04) "Turun ${koma(beda)} kg dari awal." else if (beda < -.04) "Naik ${koma(-beda)} kg dari awal." else "Sama dengan berat awal.") + (h.rata7?.let { " Rata-rata 7 hari ${koma(it)} kg." } ?: ""), Modifier.padding(top = 8.dp, bottom = 8.dp))
        Batang(if (awal > target) (beda / (awal - target)).toFloat() else 0f)
        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp), Arrangement.SpaceBetween) { Teks("${koma(awal)} kg", ukuran = 15); Teks("${koma(target)} kg", ukuran = 15) }
        CatatUkuran("Berat pagi ini (kg)", "Contoh: ${koma(kini)}", "Isi angka antara 20 dan 400.") { c.catatBerat(it) }
        Spacer(Modifier.height(20.dp))
    }
    Isi {
        Bagian(true) {
            Judul("${koma(target)} kg sekitar ${h.tanggalTarget.tulis()}"); GrafikBerat(m)
            Redup("Garis adalah perkiraan" + (if (berat.isEmpty()) "" else ", titik merah adalah timbanganmu") + ". Garisnya datar seminggu di antara dua fase karena ada jeda diet. Berat naik-turun 0,5 sampai 1 kg sehari itu biasa. Yang dilihat rata-rata 7 hari.")
        }
        if (berat.isNotEmpty()) Bagian { Judul("Timbangan"); TabelUkuran(berat, "kg") }
        Bagian { Judul("Lingkar pinggang"); val lp = c.pinggang; if (lp.isEmpty()) Redup("Ukur seminggu sekali, sejajar pusar, pagi sebelum makan.") else TabelUkuran(lp, "cm"); CatatUkuran("Lingkar hari ini (cm)", "", "Isi angka antara 40 dan 250.") { c.catatPinggang(it) } }
        Bagian { KepalaBagian("7 hari terakhir", h.beruntun.let { if (it > 0) "$it hari berturut-turut" else "" })
            Tabel(listOf(listOf("Hari", "Makan", "Air", "Latihan")) + (0L..6L).map { i -> hariIni().minusDays(i).let { t -> c.log(t).let { listOf(t.hari, it.makan.size.toString(), "${it.air} gelas", if (it.gerak) "Sudah" else "-") } } }, listOf(1.1f, .8f, 1f, 1f), kepala = true) }
        h.imt?.let { v -> Bagian { Judul("IMT ${koma(v)}"); Redup("Ukuran Asia: ${h.arti(v)}." + (h.lemak?.let { " Lemak tubuh sekitar ${koma(it)}%." } ?: "")) } }
        LaporanPdf(m); Kaki()
    }
}
@Composable
fun CatatUkuran(label: String, contoh: String, keliru: String, beres: () -> Unit = {}, simpan: (String) -> Boolean) {
    var t by rememberSaveable { mutableStateOf("") }; var salah by remember { mutableStateOf(false) }; val fokus = LocalFocusManager.current
    fun kirim() { if (simpan(t)) { t = ""; salah = false; fokus.clearFocus(); beres() } else salah = true }
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) { Isian(label, t, { t = it; salah = false }, Modifier.weight(1f), contoh, KeyboardType.Decimal, selesai = ::kirim, salah = salah); Tombol("Simpan", utama = true) { kirim() } }
        if (salah) Teks(keliru, Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, 15, tebal = true, warna = if (LokalPapan.current) warnaTeks() else LokalWarna.current.cabai)
    }
}
@Composable
private fun TabelUkuran(d: List<Ukur>, satuan: String) = Tabel(d.mapIndexed { i, x -> val b = if (i > 0) x.nilai - d[i - 1].nilai else null
    listOf(x.tanggal.tulis(), "${koma(x.nilai)} $satuan", if (b == null) "awal" else if (kotlin.math.abs(b) < .05) "sama" else (if (b < 0) "turun " else "naik ") + koma(kotlin.math.abs(b))) }.takeLast(7).reversed(), listOf(1.2f, 1f, 1f))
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
        ket = withContext(Dispatchers.IO) { try { ctx.contentResolver.openOutputStream(uri, "wt")!!.use { Laporan(ctx, m).tulis(it) }; "Laporannya sudah disimpan." } catch (e: Exception) { "Belum berhasil disimpan. Coba pilih folder lain." } }
    } }
    Bagian { Judul("Laporan PDF"); Redup("Isinya berat, lingkar pinggang, catatan 14 hari, fase, dan target."); Tombol("Simpan laporan PDF", Modifier.fillMaxWidth()) { ket = ""; simpan.launch("Progres Teman Diet ${hariIni()}.pdf") }; if (ket.isNotEmpty()) Teks(ket, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
}
