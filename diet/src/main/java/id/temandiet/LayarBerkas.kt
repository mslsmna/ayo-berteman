package id.temandiet

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/** Simpanan berupa satu berkas di folder aplikasi. Ditulis ke berkas lain dulu, supaya yang lama tetap utuh kalau terputus. */
class SimpananBerkas(private val f: File) : Simpanan {
    override fun baca(): String? = try { f.takeIf { it.exists() }?.readText() } catch (e: Exception) { null }
    override fun tulis(t: String) { val baru = File(f.path + ".baru"); baru.writeText(t); if (!baru.renameTo(f)) { f.writeText(t); baru.delete() } }
}
/** Membaca berkas menu yang dipilih atau dibuka dari aplikasi lain. Null kalau bukan berkas menu Rantang. */
fun bacaMenu(ctx: Context, u: Uri): JSONObject? = try { ctx.contentResolver.openInputStream(u)?.use { i -> val b = ByteArray(BESAR_MAKS + 1); var n = 0; while (n <= BESAR_MAKS) { val x = i.read(b, n, b.size - n); if (x < 0) break; n += x }; if (n > BESAR_MAKS) null else BerkasMenu.baca(String(b, 0, n)) } } catch (e: Exception) { null }
private const val BESAR_MAKS = 2_000_000
private const val BUKAN_MENU = "Berkas itu bukan menu dari Rantang, atau terpotong waktu dikirim. Minta dikirim ulang sebagai berkas."

/** Berkasnya dibuat di folder sementara, lalu dikirim lewat aplikasi pilihan pemakai. */
private fun kirimMenu(ctx: Context, p: Program) { val f = File(File(ctx.cacheDir, "kirim").apply { mkdirs() }, "menu-rantang.txt"); f.writeText(BerkasMenu.buat(p.isi)); val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".berkas", f)
    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).apply { clipData = ClipData.newRawUri("menu", u) }, "Kirim berkas menu")) }
private fun kirimTautan(ctx: Context) = ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Pasang Rantang: https://github.com/${BuildConfig.REPO}/releases/download/${BuildConfig.SALURAN}/${BuildConfig.SALURAN}.apk"), "Kirim tautan pasang"))

/* ---- HP yang belum punya menu ---- */
/** Pertama dibuka: isi profil, atau masukkan kode program. Sesudah profil tersimpan, tinggal menunggu berkas menunya. */
@Composable
fun LayarMulai(app: Aplikasi) { var di by rememberSaveable { mutableStateOf(if (app.tanpaKode.profil != null) "menu" else "awal") }; val asal = if (app.tanpaKode.profil != null) "menu" else "awal"; BackHandler(di != asal) { di = asal }
    var tolak by rememberSaveable { mutableStateOf(false) }; LaunchedEffect(app.berkasMasuk) { if (app.berkasMasuk != null && app.tanpaKode.profil == null && di == "awal") { tolak = false; di = "profil" } }; LaunchedEffect(app.berkasSalah) { if (app.berkasSalah && app.tanpaKode.profil == null) { tolak = true; app.lepasBerkas() } }
    AnimatedContent(di, Modifier.fillMaxSize(), transitionSpec = { fadeIn(tween(220, 60)) togetherWith fadeOut(tween(120)) }, label = "mulai") { d -> when (d) {
        "kode" -> LayarKode(app) { di = asal }
        "profil" -> IsiProfilPertama(app, { di = asal }) { di = "menu" }
        "menu" -> TungguMenu(app, { di = "profil" }) { di = "kode" }
        else -> BukaPertama(tolak, { di = "profil" }) { di = "kode" } } } }
@Composable
private fun Halus(isi: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().imePadding()) { Isi(isi = isi); Celah(24.dp) }
@Composable
fun TandaRantang(modifier: Modifier = Modifier) = Box(modifier.size(60.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF2D6A4D)), Alignment.Center) { Image(painterResource(R.drawable.ikon_depan), null, Modifier.requiredSize(110.dp)) }
@Composable
private fun BukaPertama(tolak: Boolean, profil: () -> Unit, kode: () -> Unit) = Halus { TandaRantang(Modifier.padding(top = 32.dp)); Judul("Rantang", Modifier.padding(top = 16.dp), 36)
    Teks("Isi tinggi, berat, umur, dan gender. Menu, porsi, dan belanjanya dihitung dari situ.", Modifier.padding(top = 10.dp)); if (tolak) Teks(BUKAN_MENU, Modifier.padding(top = 14.dp), 15, warna = LokalWarna.current.lampu)
    Tombol("Isi profil", Modifier.fillMaxWidth().padding(top = 28.dp), utama = true, tekan = profil); Tombol("Aku punya kode program", Modifier.fillMaxWidth().padding(top = 10.dp), tekan = kode)
    Redup("Isian profilnya cuma disimpan di HP ini.", Modifier.padding(top = 16.dp), 14) }
@Composable
fun KepalaMundur(judul: String, mundur: () -> Unit) = Row(Modifier.padding(top = 6.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.offset(x = (-13).dp).ketuk(tekan = mundur).size(48.dp), Alignment.Center) { androidx.compose.material3.Icon(Ikon.Kiri, "Kembali", Modifier.size(24.dp), tint = LokalWarna.current.tinta) }; Judul(judul, Modifier.offset(x = (-8).dp), 24, 1) }
@Composable
private fun IsiProfilPertama(app: Aplikasi, mundur: () -> Unit, lanjut: () -> Unit) = Halus { val v = LocalView.current; var f by rememberSaveable(stateSaver = SimpananFormulir) { mutableStateOf(app.tanpaKode.profil?.let { Formulir.dari(it) } ?: Formulir()) }; val s = f.setelan(hariIni()); KepalaMundur("Profil", mundur)
    if (app.berkasMasuk != null) Teks("Berkas menunya sudah diterima. Isi profil dulu, supaya porsinya pas.", Modifier.padding(bottom = 14.dp))
    IsianProfil(f) { f = it }
    KartuJatah(s?.let { jatah(it.badan, it.target) }, s?.badan, modifier = Modifier.padding(top = 22.dp)) { Tombol("Simpan", Modifier.fillMaxWidth().padding(top = 18.dp), utama = true, aktif = s != null) { if (s != null) { v.getar(true); app.tanpaKode.isiProfil(s); app.segarkan(); if (!app.pasangMenu(app.berkasMasuk)) lanjut() } } }
    Redup("Angka kalorinya perkiraan. Kalau punya penyakit atau ragu, tanya dulu ke dokter atau puskesmas.", Modifier.padding(start = 4.dp, top = 14.dp, end = 4.dp), 14) }
@Composable
private fun TungguMenu(app: Aplikasi, profil: () -> Unit, kode: () -> Unit) = Halus { val s = remember(app.versiTanpaKode) { app.tanpaKode.profil }; val ctx = LocalContext.current; var salah by rememberSaveable { mutableStateOf(false) }; val lingkup = rememberCoroutineScope()
    val buka = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) lingkup.launch { val x = withContext(Dispatchers.IO) { bacaMenu(ctx, u) }; salah = !app.pasangMenu(x) } }
    // Berkas yang dibuka dari aplikasi pesan langsung dipasang, karena HP ini memang lagi menunggunya.
    LaunchedEffect(app.berkasMasuk) { if (app.berkasMasuk != null) salah = !app.pasangMenu(app.berkasMasuk) }; LaunchedEffect(app.berkasSalah) { if (app.berkasSalah) { salah = true; app.lepasBerkas() } }
    TandaRantang(Modifier.padding(top = 32.dp)); Judul("Tinggal menunya", Modifier.padding(top = 16.dp), 30); Teks("Minta berkas menu dari HP yang sudah punya menunya, lalu buka di sini. Di HP itu letaknya di Lainnya, Menu buat HP lain.", Modifier.padding(top = 10.dp))
    AnimatedVisibility(salah) { Teks(BUKAN_MENU, Modifier.padding(top = 14.dp).semantics { liveRegion = LiveRegionMode.Polite }, 15, warna = LokalWarna.current.lampu) }
    Tombol("Buka berkas menu", Modifier.fillMaxWidth().padding(top = 24.dp), utama = true) { salah = false; buka.launch(arrayOf("*/*")) }
    if (s != null) KartuJatah(jatah(s.badan, s.target), s.badan, modifier = Modifier.padding(top = 22.dp)) { Tombol("Ubah profil", Modifier.fillMaxWidth().padding(top = 16.dp), tekan = profil) }
    Box(Modifier.fillMaxWidth().padding(top = 6.dp), Alignment.Center) { TombolTeks("Aku punya kode program", tekan = kode) } }
@Composable
private fun LayarKode(app: Aplikasi, mundur: () -> Unit) = Halus { KepalaMundur("Kode program", mundur); IsiKode(app) { } }
/** Kode program bisa dimasukkan waktu pertama buka, atau belakangan. Catatan dan profil yang sudah ada tetap dipakai. */
@Composable
fun IsiKode(app: Aplikasi, sesudah: () -> Unit) = Column { val w = LokalWarna.current; val v = LocalView.current; val lingkup = rememberCoroutineScope(); var kode by rememberSaveable { mutableStateOf("") }; var sibuk by remember { mutableStateOf(false) }; var salah by remember { mutableStateOf(false) }
    fun buka() { if (sibuk || kode.isBlank()) return; sibuk = true; salah = false; lingkup.launch { val p = withContext(Dispatchers.Default) { Program.buka(app, kode) }; sibuk = false; if (p == null) { salah = true; v.getar(true) } else { app.pakai(p); sesudah() } } }
    Isian("Kode program", kode, { kode = it; salah = false }, Modifier.fillMaxWidth(), "ABCD-EFGH-JKMN-PQRS", KeyboardType.Password, selesai = ::buka, salah = salah)
    AnimatedVisibility(salah) { Teks("Kodenya nggak cocok. Cek lagi huruf dan angkanya.", Modifier.padding(top = 10.dp).semantics { liveRegion = LiveRegionMode.Polite }, 15, warna = w.lampu) }
    Tombol(if (sibuk) "Membuka..." else "Buka program", Modifier.fillMaxWidth().padding(top = 14.dp), utama = true, aktif = !sibuk) { buka() }; Redup("Kodenya ada di chat Claude. Cukup sekali.", Modifier.padding(top = 14.dp)) }

/** Halamannya digulir sampai kabar yang baru muncul kelihatan. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.kelihatan(kabar: Any?): Modifier { val x = remember { BringIntoViewRequester() }; val dp = LocalDensity.current.density
    // Ruang di atasnya ikut diminta, supaya kabarnya nggak berhenti di balik jam dan sinyal.
    LaunchedEffect(kabar) { delay(100); x.bringIntoView(Rect(0f, -110 * dp, dp, 40 * dp)) }; return bringIntoViewRequester(x) }

/* ---- halaman berkas menu ---- */
/** Mengirim menu ke HP lain, atau di HP tanpa kode: mengganti menunya dengan berkas yang lebih baru. */
@Composable
fun HalamanBerkas(m: Milik) = Isi { val ctx = LocalContext.current
    if (m.program.tanpaKode) { GantiMenu(); return@Isi }
    val app = ctx.applicationContext as Aplikasi; var tolak by rememberSaveable { mutableStateOf("") }; LaunchedEffect(app.berkasMasuk, app.berkasSalah) { if (app.berkasSalah) tolak = BUKAN_MENU else if (app.berkasMasuk != null) tolak = "HP ini memakai kode program, jadi berkas menu tadi nggak dipasang."; app.lepasBerkas() }
    if (tolak.isNotEmpty()) Teks(tolak, Modifier.kelihatan(tolak).padding(bottom = 14.dp).semantics { liveRegion = LiveRegionMode.Polite }, warna = LokalWarna.current.lampu)
    Teks("Menu di HP lain jadi sama dengan punyamu, dan porsinya dihitung dari profil di HP itu.")
    Label("Caranya", Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp)); Kartu(dalam = 16.dp) { listOf("Pasang Rantang di HP itu, lalu pilih Isi profil.", "Kirim berkas menunya dari sini, misalnya lewat WhatsApp.", "Di HP itu, ketuk Buka berkas menu dan pilih berkas yang tadi dikirim.").forEachIndexed { i, t -> if (i > 0) Garis(); Row(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(14.dp)) { Teks("${i + 1}", tebal = true, warna = LokalWarna.current.isi); Teks(t, Modifier.weight(1f)) } } }
    Tombol("Kirim berkas menu", Modifier.fillMaxWidth().padding(top = 18.dp), utama = true) { kirimMenu(ctx, m.program) }
    if (BuildConfig.REPO.isNotEmpty()) Tombol("Kirim tautan pasang Rantang", Modifier.fillMaxWidth().padding(top = 10.dp)) { kirimTautan(ctx) }
    Kartu(Modifier.padding(top = 18.dp)) { Label("Yang ikut"); Teks("Menu dua minggu, resep, daftar belanja dan harganya, dan cara menyimpannya.", Modifier.padding(top = 4.dp)); Label("Yang nggak ikut", Modifier.padding(top = 16.dp)); Teks("Berat, target, budget, jadwal, latihan, dan semua catatanmu.", Modifier.padding(top = 4.dp)) }
    Redup("Lauknya bisa beda kalau budget di HP itu beda, atau ada yang nggak dimakan.", Modifier.padding(start = 4.dp, top = 14.dp, end = 4.dp), 14) }
@Composable
private fun GantiMenu() { val ctx = LocalContext.current; val app = ctx.applicationContext as Aplikasi; val lingkup = rememberCoroutineScope(); var ket by rememberSaveable { mutableStateOf("") }; var siap by remember { mutableStateOf(app.berkasMasuk) }; val v = LocalView.current
    LaunchedEffect(app.berkasMasuk, app.berkasSalah) { if (app.berkasSalah) ket = BUKAN_MENU; app.berkasMasuk?.let { siap = it; ket = "" }; app.lepasBerkas() }
    val buka = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) lingkup.launch { val x = withContext(Dispatchers.IO) { bacaMenu(ctx, u) }; siap = x; ket = if (x == null) BUKAN_MENU else "" } }
    Teks("Menunya dari berkas yang dikirim HP lain. Kalau dapat berkas yang lebih baru, buka di sini.")
    if (siap != null) Box(Modifier.kelihatan(siap)) { Kabar("Berkas menunya siap dipasang", "Menu dan daftar belanjanya diganti. Profil, budget, dan catatanmu tetap ada.", Ikon.Tukar, "Ganti menu") { v.getar(true); val ya = app.pasangMenu(siap); siap = null; ket = if (ya) "Menunya sudah diganti." else BUKAN_MENU } }
    Tombol("Buka berkas menu", Modifier.fillMaxWidth().padding(top = 18.dp), utama = siap == null) { ket = ""; buka.launch(arrayOf("*/*")) }
    if (ket.isNotEmpty()) Teks(ket, Modifier.padding(top = 14.dp).semantics { liveRegion = LiveRegionMode.Polite }, warna = if (ket == BUKAN_MENU) LokalWarna.current.lampu else LokalWarna.current.tinta)
    val arah = LokalArah.current; Box(Modifier.fillMaxWidth().padding(top = 10.dp), Alignment.Center) { TombolTeks("Aku punya kode program") { arah.buka("kode") } } }
