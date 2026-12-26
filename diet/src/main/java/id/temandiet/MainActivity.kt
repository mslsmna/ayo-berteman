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

/** Posisi di aplikasi: tab, halaman yang ditumpuk di atasnya, dan lembar dari bawah. */
class Arah(tab: String = "hari", sub: String = "menu", lembar: String = "", tumpukan: List<String> = emptyList()) {
    var tab by mutableStateOf(tab); var sub by mutableStateOf(sub); var lembar by mutableStateOf(lembar); val tumpuk = mutableStateListOf<String>().apply { addAll(tumpukan) }
    fun ke(t: String) { tumpuk.clear(); lembar = ""; tab = t }
    fun buka(halaman: String) { lembar = ""; tumpuk += halaman }
    fun kembali() { if (tumpuk.isNotEmpty()) tumpuk.removeAt(tumpuk.lastIndex) else tab = "hari" }
    fun bukaMakan(m: Milik, x: Makan) { val r = m.program.cariResep(x); if (r != null) buka("resep:$r") else { val h = m.hitung; lembar = "makan:0:${maxOf(0, h.hariKe(hariIni())).mod(7)}:${h.menuHariIni.makan.indexOf(x)}" } }
    companion object { val Simpanan = androidx.compose.runtime.saveable.listSaver<Arah, String>({ listOf(it.tab, it.sub, it.lembar) + it.tumpuk }) { Arah(it[0], it[1], it[2], it.drop(3)) } }
}
val LokalArah = staticCompositionLocalOf<Arah> { error("Arah belum dipasang") }

@Composable
private fun LayarKode(app: Aplikasi) {
    val w = LokalWarna.current; val lingkup = rememberCoroutineScope(); var kode by rememberSaveable { mutableStateOf("") }; var sibuk by remember { mutableStateOf(false) }; var salah by remember { mutableStateOf(false) }
    fun buka() { if (sibuk || kode.isBlank()) return; sibuk = true; salah = false; lingkup.launch { val p = withContext(Dispatchers.Default) { Program.buka(app, kode) }; sibuk = false; if (p == null) salah = true else app.pakai(p) } }
    Column(Modifier.fillMaxSize().background(w.latar).verticalScroll(rememberScrollState()).imePadding()) {
        Papan { Spacer(Modifier.windowInsetsTopHeight(WindowInsets.safeDrawing)); Judul("Teman Diet", Modifier.padding(top = 56.dp), 56, kepala = true); Spacer(Modifier.height(26.dp)) }
        Isi { Bagian(true) {
            Isian("Kode program", kode, { kode = it; salah = false }, Modifier.fillMaxWidth(), "ABCD-EFGH-JKMN-PQRS", KeyboardType.Password, selesai = ::buka, salah = salah)
            if (salah) Teks("Kodenya nggak cocok. Cek lagi huruf dan angkanya.", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, tebal = true, warna = w.cabai)
            Tombol(if (sibuk) "Membuka..." else "Buka program", Modifier.fillMaxWidth(), utama = true, aktif = !sibuk) { buka() }
            Redup("Kodenya ada di chat Claude. Cukup sekali.")
        } }
    }
}

private class Tab(val id: String, val nama: String, val ikon: androidx.compose.ui.graphics.vector.ImageVector)
private val TAB = listOf(Tab("hari", "Hari ini", Gambar.Rumah), Tab("dapur", "Dapur", Gambar.Panci), Tab("plus", "Catat", Gambar.Tambah), Tab("gerak", "Latihan", Gambar.Latihan), Tab("catat", "Progres", Gambar.Progres))

@Composable
private fun Utama(m: Milik) {
    val w = LokalWarna.current; val arah = rememberSaveable(saver = Arah.Simpanan) { Arah() }; var tanggal by remember { mutableStateOf(hariIni()) }
    val simpan = rememberSaveableStateHolder(); val gulir = remember { mutableMapOf<String, androidx.compose.foundation.ScrollState>() }
    LaunchedEffect(Unit) { while (true) { delay(15_000); if (tanggal != hariIni()) { tanggal = hariIni(); m.penghitung.segarkan() } } }
    BackHandler(arah.tab != "hari" || arah.tumpuk.isNotEmpty()) { arah.kembali() }
    val layar = LocalView.current; DisposableEffect(m.penghitung.jalan) { layar.keepScreenOn = m.penghitung.jalan; onDispose { layar.keepScreenOn = false } }
    val halaman = arah.tumpuk.lastOrNull(); val kunci = halaman ?: if (arah.tab == "dapur") "dapur ${arah.sub}" else arah.tab
    fun tekanTab(t: String) { if (t == "plus") arah.lembar = "catat:bb" else { if (arah.tab == t && arah.tumpuk.isEmpty()) gulir.remove(kunci); arah.ke(t) } }

    CompositionLocalProvider(LokalArah provides arah) {
        BoxWithConstraints(Modifier.fillMaxSize().background(w.latar)) {
            val isi = @Composable { mod: Modifier -> simpan.SaveableStateProvider("$tanggal $kunci") {
                Column(mod.verticalScroll(gulir.getOrPut(kunci) { androidx.compose.foundation.ScrollState(0) })) {
                    if (halaman != null) Halaman(m, halaman) else {
                        if (arah.tab != "hari") Kepala(when (arah.tab) { "dapur" -> "Dapur"; "gerak" -> m.hitung.namaLatihan(hariIni().dayOfWeek.value - 1); "catat" -> "Progres"; else -> "Lainnya" }, atur = arah.tab != "data") else Papan { Spacer(Modifier.statusBarsPadding()) }
                        when (arah.tab) { "dapur" -> LayarDapur(m, arah.sub); "gerak" -> LayarLatihan(m); "catat" -> LayarProgres(m); "data" -> LayarLainnya(m); else -> LayarHariIni(m) }
                    }
                } } }
            if (maxWidth >= 840.dp) Row(Modifier.fillMaxSize()) { Rel(arah.tab, ::tekanTab); isi(Modifier.weight(1f).fillMaxHeight().imePadding().navigationBarsPadding()) }
            else Column(Modifier.fillMaxSize()) { isi(Modifier.weight(1f).fillMaxWidth().consumeWindowInsets(WindowInsets.navigationBars.add(WindowInsets(bottom = 66.dp))).imePadding()); Bilah(arah.tab, ::tekanTab) }
            // Bilah status tetap berwarna papan walau halaman digulir.
            Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(w.papan))
        }
        if (arah.lembar.isNotEmpty()) Lembar({ arah.lembar = "" }) { IsiLembar(m, arah.lembar) { arah.lembar = "" } }
    }
}
@Composable
private fun Halaman(m: Milik, alamat: String) { val p = m.program; val isi = alamat.substringAfter(':', "")
    val judul = when (alamat.substringBefore(':')) { "resep" -> ""; "belanja" -> isi; "pulang" -> "Sesampai di rumah"; "malam" -> "Tiap malam, 21.00"; "aman" -> "Tahan berapa lama"; "stok" -> "Sudah ada di rumah"; "latihan" -> "Latihan ${m.hitung.fase.nama}"; "riwayat" -> "Riwayat"; "jadwal" -> "Jadwal harian"; "aturan" -> "Aturan"; "fase" -> "Fase"; "acara" -> "Kalau ada acara"; "kebiasaan" -> "Kebiasaan"; "rasa" -> "Tips rasa"; "pembaruan" -> "Pembaruan"; "cadangan" -> "Cadangan"; else -> "Profil" }
    Kepala(judul, kembali = true)
    when (alamat.substringBefore(':')) { "resep" -> HalamanResep(m, p.semuaResep[isi.toInt()]); "belanja" -> HalamanBelanja(m, isi); "pulang" -> HalamanPulang(m, isi); "malam" -> HalamanMalam(m); "aman" -> HalamanAman(m); "stok" -> HalamanStok(m); "latihan" -> HalamanLatihan(m); "riwayat" -> HalamanRiwayat(m); "jadwal" -> HalamanJadwal(m)
        "aturan" -> HalamanAturan(m); "fase" -> HalamanFase(m); "acara" -> HalamanAcara(m); "kebiasaan" -> HalamanKebiasaan(m); "rasa" -> HalamanTeks(p.enak + p.oat); "pembaruan" -> HalamanPembaruan(); "cadangan" -> HalamanCadangan(m); else -> HalamanProfil(m) }
}
@Composable
private fun Kepala(judul: String, atur: Boolean = false, kembali: Boolean = false) { val arah = LokalArah.current
    Papan { Row(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp, bottom = 6.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        if (kembali) Box(Modifier.offset(x = (-12).dp).size(48.dp).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button) { arah.kembali() }, Alignment.Center) { Icon(Gambar.Kembali, "Kembali", Modifier.size(24.dp), tint = LokalWarna.current.diPapan) }
        Judul(judul, Modifier.weight(1f), if (kembali) 27 else 34); if (atur) TombolAtur()
    } }
}
@Composable
fun TombolAtur() { val arah = LokalArah.current; Box(Modifier.offset(x = 8.dp).size(44.dp).clip(RoundedCornerShape(22.dp)).clickable(role = Role.Button) { arah.ke("data") }, Alignment.Center) { Icon(Gambar.Atur, "Lainnya", Modifier.size(24.dp), tint = LokalWarna.current.diPapan) } }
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
private fun Lembar(tutup: () -> Unit, isi: @Composable ColumnScope.() -> Unit) { val w = LokalWarna.current
    ModalBottomSheet(tutup, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = w.lapis, contentColor = w.tinta) { Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp), content = isi) }
}
@Composable
private fun IsiLembar(m: Milik, alamat: String, tutup: () -> Unit) { val x = alamat.split(':')
    when (x[0]) {
        "catat" -> LembarCatat(m, x[1], tutup)
        "makan" -> { val h = m.hitung; val n = h.hariKe(h.awalMinggu) + x[1].toInt() * 7; LembarMakan(m, h.sesuaiFase(h.mingguMenu(n)[x[2].toInt()]).makan[x[3].toInt()]) }
        "barang" -> LembarBarang(m, m.program.putaran[x[1].toInt()].daftar[x[2].toInt()].barang[x[3].toInt()])
        "online" -> m.hitung.stokOnline.find { it.barang.id == x[1] }?.let { LembarOnline(m, it) }
    }
}
