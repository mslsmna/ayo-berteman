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
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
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
import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import id.bersama.Pembaruan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Semua bahan satu pemakai, siap setelah program terbuka. */
class Milik(val program: Program, val catatan: Catatan) { val hitung = Hitung(program, catatan); val penghitung = Penghitung(catatan, hitung) }

class Aplikasi : Application() {
    var milik by mutableStateOf<Milik?>(null); private set
    override fun onCreate() { super.onCreate(); Program.dariSimpanan(this)?.let { pakai(it) }; Pembaruan.siapkan(this, BuildConfig.REPO, BuildConfig.SALURAN, BuildConfig.VERSION_CODE) }
    fun pakai(p: Program) { milik = Milik(p, Catatan(this, p.catatanAwal)) }
}

class MainActivity : ComponentActivity() {
    private val app get() = application as Aplikasi
    override fun onCreate(b: Bundle?) {
        super.onCreate(b); enableEdgeToEdge(); volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        setContent { val m = app.milik
            Tema(m?.catatan?.tema ?: "otomatis") {
                val w = LokalWarna.current; val jendela = LocalView.current
                SideEffect { WindowCompat.getInsetsController(window, jendela).apply { isAppearanceLightStatusBars = !w.gelap; isAppearanceLightNavigationBars = !w.gelap } }
                if (m == null) LayarKode(app) else Utama(m)
            }
        }
    }
    override fun onStart() { super.onStart(); Pembaruan.layarTerbuka = true; Pembaruan.periksa(this) }
    // Penghitung latihan masih jalan: pembaruan ditunda sampai aplikasi ditinggal lagi.
    override fun onStop() { super.onStop(); val latihan = app.milik?.penghitung?.jalan == true; Pembaruan.layarTerbuka = latihan; if (!latihan) Pembaruan.pasangKalauSiap(this) }
}

sealed interface Tujuan { data object Latihan : Tujuan; class Program(val sub: String) : Tujuan }

@Composable
private fun LayarKode(app: Aplikasi) {
    val w = LokalWarna.current; val lingkup = rememberCoroutineScope(); var kode by rememberSaveable { mutableStateOf("") }; var sibuk by remember { mutableStateOf(false) }; var salah by remember { mutableStateOf(false) }
    fun buka() { if (sibuk || kode.isBlank()) return; sibuk = true; salah = false; lingkup.launch { val p = withContext(Dispatchers.Default) { Program.buka(app, kode) }; sibuk = false; if (p == null) salah = true else app.pakai(p) } }
    Column(Modifier.fillMaxSize().background(w.latar).verticalScroll(rememberScrollState()).imePadding()) {
        Papan { Spacer(Modifier.windowInsetsTopHeight(WindowInsets.safeDrawing)); Judul("Teman Diet", Modifier.padding(top = 56.dp), 56, kepala = true); Teks("Program dietmu tersimpan terkunci di aplikasi ini.", Modifier.padding(top = 6.dp, bottom = 26.dp)) }
        Isi { Bagian(true) {
            Isian("Kode program", kode, { kode = it; salah = false }, Modifier.fillMaxWidth(), "ABCD-EFGH-JKMN-PQRS", KeyboardType.Password, selesai = ::buka, salah = salah)
            if (salah) Teks("Kodenya nggak cocok. Cek lagi huruf dan angkanya.", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, tebal = true, warna = w.cabai)
            Tombol(if (sibuk) "Membuka..." else "Buka program", Modifier.fillMaxWidth(), utama = true, aktif = !sibuk) { buka() }
            Redup("Kodenya ada di chat Claude. Cukup dimasukkan sekali, huruf besar kecil dan tanda hubung nggak berpengaruh.")
        } }
    }
}

private class Tab(val id: String, val nama: String, val ikon: androidx.compose.ui.graphics.vector.ImageVector)
private val TAB = listOf(Tab("hari", "Hari ini", Gambar.Rumah), Tab("prog", "Program", Gambar.Program), Tab("plus", "Catat", Gambar.Tambah), Tab("gerak", "Latihan", Gambar.Latihan), Tab("catat", "Progres", Gambar.Progres))

@Composable
private fun Utama(m: Milik) {
    val w = LokalWarna.current; var tab by rememberSaveable { mutableStateOf("hari") }; var sub by rememberSaveable { mutableStateOf("hari") }; var lembar by rememberSaveable { mutableStateOf(false) }; var tanggal by remember { mutableStateOf(hariIni()) }
    val simpan = rememberSaveableStateHolder(); val gulir = remember { mutableMapOf<String, androidx.compose.foundation.ScrollState>() }
    fun ke(t: String) { gulir.remove(t); tab = t }
    fun tuju(t: Tujuan) = when (t) { Tujuan.Latihan -> ke("gerak"); is Tujuan.Program -> { sub = t.sub; gulir.remove("prog"); ke("prog") } }
    LaunchedEffect(Unit) { while (true) { delay(15_000); if (tanggal != hariIni()) { tanggal = hariIni(); m.penghitung.segarkan() } } }
    BackHandler(tab != "hari") { ke("hari") }
    val layar = LocalView.current; DisposableEffect(m.penghitung.jalan) { layar.keepScreenOn = m.penghitung.jalan; onDispose { layar.keepScreenOn = false } }

    BoxWithConstraints(Modifier.fillMaxSize().background(w.latar)) {
        val lebar = maxWidth >= 840.dp
        val isi = @Composable { mod: Modifier -> simpan.SaveableStateProvider("$tanggal " + if (tab == "prog") tab + sub else tab) {
            Column(mod.verticalScroll(gulir.getOrPut(if (tab == "prog") tab + sub else tab) { androidx.compose.foundation.ScrollState(0) })) {
                Kepala(m, tab) { ke("data") }
                when (tab) { "prog" -> LayarProgram(m, sub) { gulir.remove("prog$it"); sub = it }; "gerak" -> LayarLatihan(m); "catat" -> LayarProgres(m); "data" -> LayarPengaturan(m); else -> LayarHariIni(m, ::tuju) }
            } } }
        if (lebar) Row(Modifier.fillMaxSize()) { Rel(tab) { if (it == "plus") lembar = true else ke(it) }; isi(Modifier.weight(1f).fillMaxHeight().imePadding().navigationBarsPadding()) }
        else Column(Modifier.fillMaxSize()) { isi(Modifier.weight(1f).fillMaxWidth().consumeWindowInsets(WindowInsets.navigationBars.add(WindowInsets(bottom = 66.dp))).imePadding()); Bilah(tab) { if (it == "plus") lembar = true else ke(it) } }
        // Bilah status tetap berwarna papan walau halaman digulir.
        Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(w.papan))
    }
    if (lembar) CatatCepat(m, { lembar = false }) { t -> lembar = false; if (t == "gerak") ke("gerak") else if (t == "catat") ke("catat") else tuju(Tujuan.Program(t)) }
}
@Composable
private fun Kepala(m: Milik, tab: String, atur: () -> Unit) {
    val t = hariIni(); val h = m.hitung; val f = h.fase; val n = h.hariKe(t); val tgl = "${t.hari}, ${t.dayOfMonth} ${t.bulan}"
    val kecil = if (tab != "hari") tgl else if (n < 0) "Program mulai ${h.mulai.hari}, " + (if (n == -1) "besok" else "${-n} hari lagi") else "Minggu ${n / 7 + 1}, hari ${n % 7 + 1}. ${f.nama}: ${f.dari} ke ${f.ke} kg"
    Papan { Row(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Teks(kecil, ukuran = 15); Judul(when (tab) { "prog" -> "Program"; "gerak" -> "Latihan"; "catat" -> "Progres"; "data" -> "Pengaturan"; else -> tgl }, ukuran = 36) }
        if (tab != "data") Box(Modifier.offset(x = 12.dp).size(48.dp).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClick = atur), Alignment.Center) { Icon(Gambar.Atur, "Pengaturan", Modifier.size(24.dp), tint = LokalWarna.current.diPapan) }
    } }
}
@Composable
private fun ButirNav(t: Tab, ya: Boolean, modifier: Modifier, tekan: () -> Unit) {
    val w = LokalWarna.current; val plus = t.id == "plus"; val warna = if (ya || plus) w.aksi else w.redup
    Column(modifier.selectable(ya, role = if (plus) Role.Button else Role.Tab, onClick = tekan).drawBehind { if (ya) drawRect(w.papan, size = Size(size.width, 4.dp.toPx())) }.heightIn(min = 66.dp).padding(top = 6.dp), Arrangement.spacedBy(3.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        if (plus) Box(Modifier.size(36.dp, 27.dp).background(w.aksi, RoundedCornerShape(6.dp)), Alignment.Center) { Icon(t.ikon, null, Modifier.size(22.dp), tint = w.diAksi) } else Icon(t.ikon, null, Modifier.size(25.dp), tint = warna)
        Teks(t.nama, ukuran = 14, tebal = ya || plus, warna = warna, baris = 1)
    }
}
@Composable
private fun Bilah(tab: String, pilih: (String) -> Unit) = Column(Modifier.background(LokalWarna.current.lapis)) { Garis(); Row(Modifier.fillMaxWidth().navigationBarsPadding()) { TAB.forEach { t -> ButirNav(t, t.id == tab, Modifier.weight(1f)) { pilih(t.id) } } } }
@Composable
private fun Rel(tab: String, pilih: (String) -> Unit) { val w = LokalWarna.current
    Row(Modifier.fillMaxHeight().background(w.lapis)) { Column(Modifier.width(96.dp).fillMaxHeight().statusBarsPadding().navigationBarsPadding(), Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) { TAB.forEach { t -> ButirNav(t, t.id == tab, Modifier.fillMaxWidth()) { pilih(t.id) } } }; Box(Modifier.width(1.dp).fillMaxHeight().background(w.garis)) } }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatatCepat(m: Milik, tutup: () -> Unit, tuju: (String) -> Unit) {
    val c = m.catatan; val w = LokalWarna.current; var isian by rememberSaveable { mutableStateOf("") }; val air = c.log(hariIni()).air
    ModalBottomSheet(tutup, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = w.lapis, contentColor = w.tinta) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
            Judul("Catat cepat", Modifier.padding(bottom = 8.dp))
            val pilihan = listOf(Triple(Gambar.Timbang, "Berat badan") { isian = if (isian == "bb") "" else "bb" }, Triple(Gambar.Lingkar, "Lingkar pinggang") { isian = if (isian == "lp") "" else "lp" }, Triple(Gambar.Gelas, "Tambah segelas air ($air hari ini)") { c.aturAir(air + 1) },
                Triple(Gambar.Latihan, "Mulai latihan") { tuju("gerak") }, Triple(Gambar.Kotak, "Persiapan Minggu") { tuju("pack") }, Triple(Gambar.Unduh, "Laporan PDF") { tuju("catat") })
            pilihan.forEachIndexed { i, (ikon, teks, tekan) -> if (i > 0) Garis()
                Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = tekan).heightIn(min = 56.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Icon(ikon, null, Modifier.size(24.dp), tint = w.aksi); Teks(teks, tebal = true) }
                if (i == 0 && isian == "bb") Box(Modifier.padding(bottom = 14.dp)) { CatatUkuran("Berat pagi ini (kg)", "Contoh: ${koma(c.beratKini)}", "Isi angka antara 20 dan 400.", tutup) { c.catatBerat(it) } }
                if (i == 1 && isian == "lp") Box(Modifier.padding(bottom = 14.dp)) { CatatUkuran("Lingkar pinggang (cm)", "", "Isi angka antara 40 dan 250.", tutup) { c.catatPinggang(it) } }
            }
        }
    }
}
