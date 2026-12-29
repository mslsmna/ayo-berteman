package id.temandiet

import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.core.view.WindowCompat
import id.bersama.Pembaruan
import java.time.LocalDate
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Semua bahan satu pemakai, siap setelah program terbuka. */
class Milik(val program: Program, val catatan: Catatan) { val hitung = Hitung(program, catatan); val penghitung = Penghitung(catatan, hitung)
    /** Naik waktu isian profil disimpan atau dibatalkan, supaya halaman Profil kembali ke isi yang berlaku. */
    var batal by mutableIntStateOf(0); private set
    fun lepasIsian() { batal++ } }

class Aplikasi : Application() {
    var milik by mutableStateOf<Milik?>(null); private set
    override fun onCreate() { super.onCreate(); Peragawan.muat(this); Awan.siapkan(this); Pengingat.muat(this); (Program.dariSimpanan(this) ?: tanpaKode.program)?.let { pakai(it) }; Pembaruan.siapkan(this, BuildConfig.REPO, BuildConfig.SALURAN, BuildConfig.VERSION_CODE) }
    /** Profil dan menu di HP yang tidak memakai kode. */
    val tanpaKode by lazy { HpTanpaKode(SimpananBerkas(java.io.File(filesDir, "tanpa-kode.json"))) }
    var versiTanpaKode by mutableIntStateOf(0); private set
    fun segarkan() { versiTanpaKode++ }
    /** Berkas menu yang dibuka dari aplikasi lain, menunggu dipasang. `berkasSalah` nyala kalau isinya bukan menu Rantang. */
    var berkasMasuk by mutableStateOf<org.json.JSONObject?>(null); private set
    var berkasSalah by mutableStateOf(false); private set
    fun terima(x: org.json.JSONObject?) { berkasSalah = x == null; berkasMasuk = x }
    fun lepasBerkas() { berkasMasuk = null; berkasSalah = false }
    /** Memasang menu dari berkas. Profil dan catatan yang sudah ada tetap dipakai. */
    fun pasangMenu(menu: org.json.JSONObject?): Boolean { berkasMasuk = null; val lama = milik; if (menu == null || lama != null && !lama.program.tanpaKode) return false; val s = lama?.catatan?.profilKini ?: tanpaKode.profil ?: return false
        if (!tanpaKode.pasang(menu, s)) return false; pakai(tanpaKode.program ?: return false); milik!!.catatan.let { c -> if (c.setelan.isEmpty()) c.simpanProfil(Setelan(hariIni(), s.badan, s.target, s.nggak)) }; return true }
    fun pakai(p: Program) { val c = Catatan(this, p.catatanAwal); c.pindahCek(p.kunciLama); c.saatBerubah = { Awan.berubah(this) { c.cadangan() } }; milik = Milik(p, c) }
    /** Program terbaru diambil diam-diam tiap aplikasi dibuka, dan dipakai kalau latihan tidak sedang berjalan. */
    fun segarkanProgram() { if (BuildConfig.REPO.isEmpty() || milik?.program?.tanpaKode != false) return
        Thread { Program.unduh(this, "https://raw.githubusercontent.com/${BuildConfig.REPO}/main/diet/src/main/assets/program.kunci")?.let { p -> android.os.Handler(mainLooper).post { if (milik?.penghitung?.sudahMulai != true) pakai(p) } } }.start() }
}

class MainActivity : ComponentActivity() {
    private val app get() = application as Aplikasi
    override fun onCreate(b: Bundle?) {
        super.onCreate(b); enableEdgeToEdge(); volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        setContent { val m = app.milik
            Tema(m?.catatan?.tema ?: "otomatis") { val w = LokalWarna.current; val jendela = LocalView.current
                SideEffect { WindowCompat.getInsetsController(window, jendela).apply { isAppearanceLightStatusBars = !w.gelap; isAppearanceLightNavigationBars = !w.gelap } }
                Crossfade(m == null, Modifier.fillMaxSize().background(w.latar), tween(500), label = "buka") { terkunci -> if (terkunci) LayarMulai(app) else app.milik?.let { Utama(it) } }
            }
        }
        if (b == null) terima(intent)
    }
    override fun onNewIntent(intent: android.content.Intent) { super.onNewIntent(intent); terima(intent) }
    /** Berkas menu yang diketuk di aplikasi pesan. Isinya baru dipasang di layar, bukan di sini. */
    private fun terima(i: android.content.Intent?) { val u = i?.takeIf { it.action == android.content.Intent.ACTION_VIEW }?.data ?: return; Thread { val x = bacaMenu(applicationContext, u); runOnUiThread { app.terima(x) } }.start() }
    override fun onStart() { super.onStart(); Pengingat.hapus(this); Pembaruan.layarTerbuka = true; Pembaruan.periksa(this); app.segarkanProgram() }
    // Penghitung latihan masih jalan: pembaruan ditunda sampai aplikasi ditinggal lagi.
    override fun onStop() { super.onStop(); Awan.tuntaskan(); Pengingat.pasang(this); val latihan = app.milik?.penghitung?.jalan == true; Pembaruan.layarTerbuka = latihan; if (!latihan) Pembaruan.pasangKalauSiap(this) }
}

/** Posisi di aplikasi: tab, halaman yang ditumpuk di atasnya, dan lembar dari bawah. */
class Arah(tab: String = "hari", sub: String = "menu", lembar: String = "", tumpukan: List<String> = emptyList()) {
    var tab by mutableStateOf(tab); var sub by mutableStateOf(sub); var lembar by mutableStateOf(lembar); val tumpuk = mutableStateListOf<String>().apply { addAll(tumpukan) }
    fun ke(t: String) { tumpuk.clear(); lembar = ""; tab = t }
    fun buka(halaman: String) { lembar = ""; tumpuk += halaman }
    fun kembali() { if (tumpuk.isNotEmpty()) tumpuk.removeAt(tumpuk.lastIndex) else tab = "hari" }
    fun bukaMakan(m: Milik, i: Int) { val t = maxOf(hariIni(), m.hitung.mulai); lembar = "makan:$t:$i" }
    /** Angka 2 menandai susunan alamat. Posisi dari versi lama diabaikan, supaya tidak dibaca dengan arti yang salah. Halaman stok rumah yang lama sudah pindah ke menu. */
    companion object { val Simpanan = listSaver<Arah, String>({ listOf("2", it.tab, it.sub, it.lembar) + it.tumpuk }) { if (it.size < 4 || it[0] != "2") Arah() else Arah(it[1], it[2], it[3], it.drop(4).filter { x -> x != "belanja:kapan" }) } }
}
val LokalArah = staticCompositionLocalOf<Arah> { error("Arah belum dipasang") }

private class Tab(val id: String, val nama: String, val ikon: ImageVector)
private val SEMUA_TAB = listOf(Tab("hari", "Hari ini", Ikon.Rumah), Tab("dapur", "Dapur", Ikon.Dapur), Tab("gerak", "Latihan", Ikon.Latihan), Tab("catat", "Progres", Ikon.Progres))

@Composable
private fun Utama(m: Milik) { val w = LokalWarna.current; val arah = rememberSaveable(saver = Arah.Simpanan) { Arah() }; var tanggal by remember { mutableStateOf(hariIni()) }; val simpan = rememberSaveableStateHolder(); val gulir = remember { mutableMapOf<String, ScrollState>() }
    val daftarTab = remember(m) { SEMUA_TAB.filter { it.id != "gerak" || m.program.adaLatihan } }; LaunchedEffect(m) { if (arah.tab == "gerak" && !m.program.adaLatihan) arah.ke("hari") }
    // Belanja yang sudah jalan dikunci susunan lauknya, supaya harga atau budget baru tidak mengganti yang sudah dibeli.
    LaunchedEffect(m, tanggal) { snapshotFlow { m.catatan.versi }.collect { m.hitung.bekukan() } }
    val app = LocalContext.current.applicationContext as Aplikasi; LaunchedEffect(app.berkasMasuk, app.berkasSalah) { if ((app.berkasMasuk != null || app.berkasSalah) && arah.tumpuk.lastOrNull() != "berkas") arah.buka("berkas") }
    LaunchedEffect(Unit) { while (true) { delay(3_000); if (tanggal != hariIni()) { tanggal = hariIni(); m.penghitung.segarkan() } } }
    BackHandler(arah.tab != "hari" || arah.tumpuk.isNotEmpty()) { arah.kembali() }
    val layar = LocalView.current; DisposableEffect(m.penghitung.jalan) { layar.keepScreenOn = m.penghitung.jalan; onDispose { layar.keepScreenOn = false } }
    val kunci = arah.tumpuk.lastOrNull() ?: arah.tab; val dalam = arah.tumpuk.size; val masak = kunci.startsWith("masak:")
    fun tekanTab(t: String) { layar.getar(); if (arah.tab == t && dalam == 0) gulir.remove(t); arah.ke(t) }
    CompositionLocalProvider(LokalArah provides arah) {
        BoxWithConstraints(Modifier.fillMaxSize().background(w.latar)) { val rel = maxWidth >= 840.dp
            val isi = @Composable { mod: Modifier ->
                AnimatedContent(Triple(dalam, kunci, tanggal), mod, transitionSpec = { val d = targetState.first - initialState.first
                    if (d == 0) (fadeIn(tween(240, 70)) + scaleIn(tween(240, 70), .985f)) togetherWith fadeOut(tween(90)) else { val s = if (d > 0) 1 else -1; (slideInHorizontally(spring(dampingRatio = 1f, stiffness = 420f)) { s * it / 5 } + fadeIn(tween(220))) togetherWith (slideOutHorizontally(spring(dampingRatio = 1f, stiffness = 420f)) { -s * it / 9 } + fadeOut(tween(130))) } }, label = "halaman") { (n, k, t) ->
                    // Tanggalnya milik halaman itu sendiri: waktu harinya berganti, halaman kemarin dan hari ini sempat tampil bersamaan.
                    simpan.SaveableStateProvider("$t $n $k") { if (k == "dapur") LayarDapur(m) else if (k.startsWith("masak:")) HalamanMasak(m, k.substringAfter(':').toInt())
                        else Column(Modifier.fillMaxSize().verticalScroll(gulir.getOrPut(k) { ScrollState(0) })) { if (n > 0) Halaman(m, k) else when (k) { "gerak" -> LayarLatihan(m); "catat" -> LayarProgres(m); "data" -> LayarLainnya(m); else -> LayarHariIni(m) } } } } }
            if (rel) Row(Modifier.fillMaxSize()) { if (!masak) Rel(daftarTab, arah.tab, ::tekanTab); isi(Modifier.weight(1f).fillMaxHeight().imePadding().navigationBarsPadding()) }
            else Column(Modifier.fillMaxSize()) { isi(Modifier.weight(1f).fillMaxWidth().then(if (masak) Modifier else Modifier.consumeWindowInsets(WindowInsets.navigationBars.add(WindowInsets(bottom = 68.dp))).imePadding())); if (!masak) Bilah(daftarTab, arah.tab, ::tekanTab) }
            if (!masak) Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(w.latar))
        }
        if (arah.lembar.isNotEmpty()) Lembar({ arah.lembar = "" }) { tutup -> IsiLembar(m, arah.lembar, tutup) }
    } }
@Composable
private fun Halaman(m: Milik, alamat: String) { val p = m.program; val arah = LokalArah.current; val isi = alamat.substringAfter(':', ""); val jenis = alamat.substringBefore(':')
    Isi { KepalaHalaman(when (jenis) { "belanja" -> LocalDate.parse(isi).let { "${it.hari} ${it.dayOfMonth} ${it.bulan}" }; "pulang" -> "Sesampai di rumah"; "malam" -> "Malam hari"; "plastik" -> "Isi plastik lauk"; "aman" -> "Tahan berapa lama"; "latihan" -> "Latihan ${m.hitung.fase.nama.lowercase()}"; "riwayat" -> "Riwayat"; "jadwal" -> "Jadwal harian"; "aturan" -> "Aturan"; "fase" -> "Fase"; "acara" -> "Kalau ada acara"; "kebiasaan" -> "Kebiasaan"; "rasa" -> "Tips rasa"; "cadangan" -> "Cadangan"; "pengingat" -> "Pengingat"; "profil" -> "Profil"; "berubah" -> "Yang berubah"; "budget" -> "Budget belanja"; "berkas" -> if (p.tanpaKode) "Berkas menu" else "Menu buat HP lain"; "tentang" -> "Tentang Rantang"; "kode" -> "Kode program"; else -> "" }, true) }
    when (jenis) { "resep" -> HalamanResep(m, isi.substringBefore(':').toInt(), isi.substringAfter(':', "").takeIf { it.isNotEmpty() }?.let { LocalDate.parse(it) } ?: hariIni()); "gerak" -> HalamanGerakan(m, isi); "belanja" -> HalamanBelanja(m, isi); "pulang" -> HalamanPulang(m, isi); "malam" -> HalamanMalam(m); "plastik" -> HalamanPlastik(m); "aman" -> HalamanAman(m); "latihan" -> HalamanLatihan(m); "riwayat" -> HalamanRiwayat(m); "jadwal" -> HalamanJadwal(m)
        "aturan" -> HalamanAturan(m); "fase" -> HalamanFase(m); "acara" -> HalamanAcara(m); "kebiasaan" -> HalamanKebiasaan(m); "rasa" -> HalamanTeks(p.enak + p.oat); "pembaruan" -> HalamanPembaruan(); "cadangan" -> HalamanCadangan(m); "pengingat" -> HalamanPengingat(m); "berubah" -> HalamanBerubah(m, isi); "budget" -> HalamanBudget(m); "berkas" -> HalamanBerkas(m); "tentang" -> HalamanTentang(m); "kode" -> Isi { IsiKode(LocalContext.current.applicationContext as Aplikasi) { arah.ke("hari") } }; else -> HalamanProfil(m) }
    Celah(32.dp) }
@Composable
fun KepalaHalaman(judul: String, kembali: Boolean = false) { val arah = LokalArah.current
    Column(Modifier.statusBarsPadding().padding(top = 6.dp, bottom = 16.dp)) { if (kembali) Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.offset(x = (-13).dp).ketuk { arah.kembali() }.size(48.dp), Alignment.Center) { Icon(Ikon.Kiri, "Kembali", Modifier.size(24.dp), tint = LokalWarna.current.tinta) }; if (judul.isNotEmpty()) Judul(judul, Modifier.offset(x = (-8).dp), 24, 2) } else Judul(judul, Modifier.padding(top = 8.dp), 31) } }
@Composable
fun TombolAtur() { val arah = LokalArah.current; Box(Modifier.offset(x = 12.dp).ketuk { arah.ke("data") }.size(48.dp), Alignment.Center) { Icon(Ikon.Atur, "Lainnya", Modifier.size(24.dp), tint = LokalWarna.current.redup) } }
@Composable
private fun ButirNav(t: Tab, ya: Boolean, modifier: Modifier, tekan: () -> Unit) { val w = LokalWarna.current; val warna by animateColorAsState(if (ya) w.tinta else w.redup, tween(200), label = "nav")
    Column(modifier.ketuk(peran = Role.Tab, tekan = tekan).semantics { selected = ya }.height(68.dp).padding(top = 10.dp), Arrangement.spacedBy(9.dp), Alignment.CenterHorizontally) { Icon(t.ikon, null, Modifier.size(24.dp), tint = if (ya) w.isi else warna); Teks(t.nama, ukuran = 12, tebal = ya, warna = warna, baris = 1) } }
@Composable
private fun Bilah(TAB: List<Tab>, tab: String, pilih: (String) -> Unit) { val w = LokalWarna.current; val ke = TAB.indexOfFirst { it.id == tab }; val x by animateFloatAsState(maxOf(ke, 0).toFloat(), spring(dampingRatio = .78f, stiffness = 380f), label = "penanda"); val ada by animateFloatAsState(if (ke >= 0) 1f else 0f, label = "ada")
    Column(Modifier.background(w.kartu)) { Garis(); Row(Modifier.fillMaxWidth().drawBehind { val l = size.width / TAB.size; val p = 58.dp.toPx(); val t = 30.dp.toPx(); drawRoundRect(w.isiLembut.copy(alpha = ada), Offset(l * (x + .5f) - p / 2, 7.dp.toPx()), Size(p, t), CornerRadius(t / 2)) }.navigationBarsPadding()) { TAB.forEach { t -> ButirNav(t, t.id == tab, Modifier.weight(1f)) { pilih(t.id) } } } } }
@Composable
private fun Rel(TAB: List<Tab>, tab: String, pilih: (String) -> Unit) { val w = LokalWarna.current; Row(Modifier.fillMaxHeight()) { Column(Modifier.width(96.dp).fillMaxHeight().statusBarsPadding().navigationBarsPadding(), Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) { TAB.forEach { t -> ButirNav(t, t.id == tab, Modifier.fillMaxWidth()) { pilih(t.id) } } }; Box(Modifier.width(1.dp).fillMaxHeight().background(w.garis)) } }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Lembar(hilang: () -> Unit, isi: @Composable ColumnScope.(() -> Unit) -> Unit) { val w = LokalWarna.current; val keadaan = rememberModalBottomSheetState(skipPartiallyExpanded = true); val lingkup = rememberCoroutineScope(); val tutup: () -> Unit = { lingkup.launch { keadaan.hide() }.invokeOnCompletion { hilang() } }
    ModalBottomSheet(hilang, sheetState = keadaan, containerColor = w.kartu, contentColor = w.tinta, shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)) { Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = TEPI).padding(bottom = 26.dp)) { isi(tutup) } } }
@Composable
private fun IsiLembar(m: Milik, alamat: String, tutup: () -> Unit) { val x = alamat.split(':')
    when (x[0]) { "catat" -> LembarCatat(m, x[1], tutup); "tukar" -> LembarTukar(m, x[1].toInt(), tutup); "makan" -> m.hitung.adaptif.menu(LocalDate.parse(x[1])).makan.getOrNull(x[2].toInt())?.let { LembarMakan(m, it, LocalDate.parse(x[1]), x[2].toInt()) }
        "barang" -> LembarBarang(m, x[1], x[2].toInt(), x.getOrNull(3).orEmpty()); "online" -> m.hitung.stokOnline.find { it.barang.id == x[1] }?.let { LembarOnline(m, it) } } }
