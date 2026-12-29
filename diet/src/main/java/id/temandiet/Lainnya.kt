package id.temandiet

import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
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
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import id.bersama.Pembaruan

@Composable
fun LayarLainnya(m: Milik) { val c = m.catatan; val arah = LokalArah.current; val p = Pembaruan; val izin = p.bolehMemasang(LocalContext.current)
    Isi { KepalaHalaman("Lainnya"); val h = m.hitung; val n = h.hariKe(hariIni()); val w = LokalWarna.current; val kode0 = !m.program.tanpaKode
        Kartu(Modifier.padding(bottom = 22.dp)) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Box(Modifier.size(56.dp).clip(RoundedCornerShape(17.dp)).background(Color(0xFF2D6A4D)), Alignment.Center) { Image(painterResource(R.drawable.ikon_depan), null, Modifier.requiredSize(102.dp)) }
            Column(Modifier.weight(1f)) { Judul("Rantang", ukuran = 20); Redup(if (n < 0) "Mulai ${h.mulai.dayOfMonth} ${h.mulai.bulan}" else if (!kode0) "Menu dari berkas" else if (h.selaras.pakaiFase) "${h.fase.nama}, hari ke-${n + 1}" else "Hari ke-${n + 1}", Modifier.padding(top = 2.dp), 14) } } }
        val kode = !m.program.tanpaKode; val kini = c.profilKini
        Label("Kamu", Modifier.padding(start = 4.dp, bottom = 8.dp)); Kartu(dalam = 16.dp) { BarisKet(Ikon.Orang, "Profil", "${koma(kini.badan.tinggi)} cm, ${koma(kini.badan.berat)} kg, ${kini.badan.umur} tahun") { arah.buka("profil") }; Garis(); BarisKet(Ikon.Keranjang, "Budget belanja", tulisBudget(h)) { arah.buka("budget") }
            Garis(); BarisKet(Ikon.Tukar, if (kode) "Menu buat HP lain" else "Berkas menu", if (kode) "menunya sama, porsinya beda" else "ganti menu dengan berkas yang baru") { arah.buka("berkas") } }
        Label(if (kode) "Program" else "Dapur", Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp)); Kartu(dalam = 16.dp) {
        // HP tanpa kode tidak punya jadwal, aturan, dan fase, karena itu milik yang menyusun programnya.
        (if (kode) listOfNotNull(Triple(Ikon.Jam, "Jadwal harian", "jadwal"), Triple(Ikon.Tanda, "Aturan", "aturan"), if (h.selaras.pakaiFase) Triple(Ikon.Tangga, "Fase", "fase") else null, Triple(Ikon.Acara, "Kalau ada acara", "acara"), Triple(Ikon.Orang, "Kebiasaan", "kebiasaan"), Triple(Ikon.Dapur, "Tips rasa", "rasa")) else listOf(Triple(Ikon.Dapur, "Tips rasa", "rasa"))).forEachIndexed { i, (ikon, nama, ke) -> if (i > 0) Garis(); Baris(ikon, nama) { arah.buka(ke) } } }
        Label("Tampilan", Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp)); Pilihan(listOf("otomatis" to "Ikut HP", "terang" to "Terang", "gelap" to "Gelap"), c.tema) { c.aturTema(it) }
        Label("Aplikasi", Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp)); Kartu(dalam = 16.dp) { Baris(Ikon.Lonceng, "Pengingat", kanan = Pengingat.pilihan.size.let { if (it == 0) "mati" else "$it nyala" }) { arah.buka("pengingat") }
        Garis(); Baris(Ikon.Segar, "Pembaruan aplikasi", kanan = if (!izin) "belum diizinkan" else when (p.keadaan) { Pembaruan.Keadaan.SIAP, Pembaruan.Keadaan.PERLU_IZIN, Pembaruan.Keadaan.PERLU_SETUJU -> "versi ${p.versiBaru} siap"; Pembaruan.Keadaan.MENGUNDUH -> "mengunduh"; else -> "versi ${BuildConfig.VERSION_NAME}" }, warna = if (izin) LokalWarna.current.tinta else LokalWarna.current.lampu) { arah.buka("pembaruan") }
        Garis(); Baris(Ikon.Awan, "Cadangan", kanan = if (Awan.aktif) Awan.keadaan else "") { arah.buka("cadangan") }; Garis(); Baris(Ikon.Info, "Tentang Rantang") { arah.buka("tentang") } }; Celah(28.dp)
    } }
@Composable
fun HalamanJadwal(m: Milik) = Isi { val w = LokalWarna.current; val hariKunci = m.hitung.kunciJadwal(hariIni()); var k by rememberSaveable { mutableStateOf(hariKunci) }
    Pilihan(listOf("A" to "Sen-Kam", "B" to "Jum", "S" to "Sab", "M" to "Min"), k, Modifier.padding(bottom = 12.dp)) { k = it }
    val baris = m.program.jadwal.getValue(k); val menit = jam().toLocalTime().let { it.hour * 60 + it.minute }; val kini = if (k == hariKunci) baris.indexOfLast { jamAngka(it.awal) * 60 <= menit } else -1
    baris.forEachIndexed { i, x -> Row(Modifier.fillMaxWidth().drawBehind { if (i == kini) drawRoundRect(w.lampu, Offset(0f, size.height * .28f), Size(3.dp.toPx(), size.height * .44f), CornerRadius(2.dp.toPx())) }) { Box(Modifier.weight(1f)) { BarisPoin(x, { Redup(x.awal, Modifier.width(lebar(62)).padding(start = 14.dp), 14) }, tebal = i == kini, warna = if (i < kini) w.redup else w.tinta) } } } }
@Composable
fun HalamanAturan(m: Milik) = Isi { val p = m.program; p.aturan.forEachIndexed { i, x -> if (i > 0) Garis(); BarisPoin(x) }; Garis(); BarisPoin(Poin("Yang nggak dipakai", p.teks.getValue("hindari"))); m.catatan.kondisi.forEach { Garis(); BarisPoin(Poin("Buat kondisimu", it)) } }
@Composable
fun HalamanFase(m: Milik) = Isi { val h = m.hitung; val w = LokalWarna.current; val ke = h.nomorFase; val asal = m.program.fase
    // Fase yang lagi jalan memakai angka dari profil, kalau profilnya pernah diubah.
    asal.mapIndexed { i, f -> if (i == ke) h.fase else f }.let { daftar -> daftar.forEachIndexed { i, f -> val ya = i == ke; Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(16.dp)) { Column(Modifier.width(20.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) { Celah(9.dp); Box(Modifier.size(16.dp).border(2.dp, if (ya) w.lampu else w.b5, CircleShape), Alignment.Center) { if (ya) Box(Modifier.size(6.dp).background(w.lampu, CircleShape)) }; if (i < m.program.fase.lastIndex) Box(Modifier.width(1.5.dp).weight(1f).background(w.b3)) }
        Column(Modifier.weight(1f).padding(bottom = 30.dp)) { Angka("${f.dari} → ${f.ke}", ukuran = 34, warna = if (ya) w.tinta else w.redup); Redup(if (ya) "sekarang" else f.nama, Modifier.padding(top = 2.dp, bottom = 12.dp), 14, miring = true); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { AngkaKecil(ribuan(f.kkal), "kkal", Modifier.weight(1f), 22); AngkaKecil("${f.protein} g", "protein", Modifier.weight(1f), 22); AngkaKecil("${f.minggu}", "minggu", Modifier.weight(1f), 22); AngkaKecil(koma(f.laju), "kg/mgg", Modifier.weight(1f), 22) } } } } }
    Garis(); BarisPoin(Poin("Kenapa secepat ini", m.program.teks.getValue("fase"))) }
@Composable
fun HalamanAcara(m: Milik) = Isi { m.program.acara.forEachIndexed { i, (a, b) -> if (i > 0) Garis(); BarisPoin(Poin(a, b.joinToString("\n\n"))) } }
@Composable
fun HalamanKebiasaan(m: Milik) = Isi { m.program.kebiasaan.forEachIndexed { i, (a, b) -> KepalaBagian(a, modifier = Modifier.padding(top = if (i == 0) 0.dp else 28.dp, bottom = 2.dp)); b.forEachIndexed { k, x -> if (k > 0) Garis(); BarisPoin(x) } } }
@Composable
fun HalamanTeks(daftar: List<String>) = Isi { daftar.forEachIndexed { i, x -> if (i > 0) Garis(); Teks(x, Modifier.padding(vertical = 14.dp)) } }
@Composable
fun HalamanAman(m: Milik) = Isi { m.program.persiapan.aman.forEachIndexed { i, x -> if (i > 0) Garis(); BarisPoin(x) } }
@Composable
fun HalamanTentang(m: Milik) = Isi { val c = m.catatan; val h = m.hitung; var yakin by remember { mutableStateOf(false) }
    listOfNotNull("Versi" to BuildConfig.VERSION_NAME, "Berat awal" to "${koma(c.beratAwal)} kg", if (c.target > 0) "Target" to "${koma(c.target)} kg" else null, "Mulai" to h.mulai.tulis()).forEachIndexed { i, (a, b) -> if (i > 0) Garis(); Row(Modifier.fillMaxWidth().padding(vertical = 14.dp)) { Redup(a, Modifier.weight(1f), 16); Teks(b) } }
    Garis(); Redup("Angka kalori dan harga adalah perkiraan. Kalau punya penyakit (gula, darah tinggi, jantung, sendi) atau ragu, tanya dulu ke dokter atau puskesmas. Catatanmu tersimpan di HP ini, dan di berkas cadangan kalau kamu menyalakannya.", Modifier.padding(vertical = 20.dp))
    Tombol(if (yakin) "Yakin? Ketuk sekali lagi" else "Hapus semua catatan", Modifier.fillMaxWidth()) { if (yakin) c.hapusCatatan(); yakin = !yakin } }
@Composable
fun HalamanCadangan(m: Milik) = Isi { val c = m.catatan; val ctx = LocalContext.current; var t by rememberSaveable { mutableStateOf("") }; var ket by rememberSaveable { mutableStateOf("") }; var siap by rememberSaveable { mutableStateOf("") }
    val buat = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u -> if (u != null) Awan.pilih(ctx, u, c.cadangan()) }
    val buka = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) Awan.baca(ctx, u).let { if (it == null) ket = "Berkasnya nggak bisa dibuka." else siap = it } }
    fun pulih(s: String) { if (c.pulihkan(s)) { t = ""; m.penghitung.segarkan(); ket = "Catatan sudah dipulihkan." } else ket = "Isinya bukan cadangan Rantang yang utuh." }
    KepalaBagian("Otomatis ke cloud", if (Awan.aktif) Awan.keadaan else ""); Redup(if (Awan.aktif) "Tiap ada catatan baru, berkasnya ikut diperbarui." else "Pilih tempat menyimpan, misalnya Google Drive. Setelah itu tiap catatan tersimpan sendiri di sana.", Modifier.padding(top = 4.dp, bottom = 14.dp))
    if (Awan.aktif) Tombol("Matikan", Modifier.fillMaxWidth()) { Awan.matikan(ctx) } else Tombol("Pilih tempat menyimpan", Modifier.fillMaxWidth(), utama = true) { buat.launch("Rantang.json") }
    KepalaBagian("Pulihkan", modifier = Modifier.padding(top = 32.dp, bottom = 12.dp)); Tombol("Buka berkas cadangan", Modifier.fillMaxWidth()) { ket = ""; buka.launch(arrayOf("application/json", "text/*", "application/octet-stream")) }
    AnimatedVisibility(siap.isNotEmpty()) { Column(Modifier.padding(top = 12.dp)) { Redup("Catatan di HP ini akan diganti dengan isi berkas itu."); Tombol("Ganti sekarang", Modifier.fillMaxWidth().padding(top = 10.dp), utama = true) { pulih(siap); siap = "" } } }
    KepalaBagian("Lewat teks", modifier = Modifier.padding(top = 32.dp, bottom = 12.dp)); Tombol("Salin cadangan", Modifier.fillMaxWidth(), ikon = Ikon.Salin) { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Cadangan Teman Diet", c.cadangan())); ket = "Sudah disalin." }
    Isian("Teks cadangan, dari versi web juga bisa", t, { t = it }, Modifier.padding(top = 16.dp), "Tempel di sini", baris = 2); Tombol("Pulihkan dari teks", Modifier.fillMaxWidth().padding(top = 12.dp), aktif = t.isNotBlank()) { siap = t }
    if (ket.isNotEmpty()) Teks(ket, Modifier.padding(top = 14.dp).semantics { liveRegion = LiveRegionMode.Polite }) }
/** Izinnya diminta waktu pengingat pertama dinyalakan, bukan waktu aplikasi dibuka. */
@Composable
fun nyalakanPengingat(): (String, Boolean) -> Unit { val ctx = LocalContext.current; var tunggu by remember { mutableStateOf("") }
    val izin = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ya -> if (ya && tunggu.isNotEmpty()) Pengingat.atur(ctx, tunggu, true); tunggu = "" }
    return { id, ya -> if (ya && !Pengingat.boleh(ctx)) { tunggu = id; izin.launch(android.Manifest.permission.POST_NOTIFICATIONS) } else Pengingat.atur(ctx, id, ya) } }
@Composable
fun HalamanPengingat(m: Milik) = Isi { val atur = nyalakanPengingat(); Redup("Yang sudah dicentang nggak diingatkan lagi.", Modifier.padding(bottom = 6.dp))
    Pengingat.MACAM.filter { it.first != "latihan" || m.program.adaLatihan }.forEachIndexed { i, (id, nama, _) -> val ya = id in Pengingat.pilihan; if (i > 0) Garis()
        Row(Modifier.fillMaxWidth().ketuk(peran = androidx.compose.ui.semantics.Role.Switch) { atur(id, !ya) }.semantics(mergeDescendants = true) { toggleableState = if (ya) androidx.compose.ui.state.ToggleableState.On else androidx.compose.ui.state.ToggleableState.Off }.heightIn(min = 60.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Teks(nama, Modifier.weight(1f), tebal = ya); Redup(if (ya) "nyala" else "mati", ukuran = 15); Centangan(ya) } } }
@Composable
fun HalamanPembaruan() = Isi { val ctx = LocalContext.current; val p = Pembaruan; val baru = if (p.versiBaru.isEmpty()) "Versi baru" else "Versi ${p.versiBaru}"; val lebar = Modifier.fillMaxWidth().padding(top = 18.dp)
    Angka(BuildConfig.VERSION_NAME, ukuran = 64); Redup("versi terpasang", Modifier.padding(bottom = 22.dp), miring = true)
    if (!p.bolehMemasang(ctx)) { Teks("Izinkan sekali, lalu versi baru terpasang sendiri saat aplikasi nggak dipakai."); Tombol("Izinkan pembaruan otomatis", lebar, utama = true) { p.mintaIzin(ctx) } }
    else when (p.keadaan) {
        Pembaruan.Keadaan.TERBARU -> { Teks("Sudah yang terbaru. Versi berikutnya terpasang sendiri."); Tombol("Periksa sekarang", lebar) { p.periksa(ctx) } }
        Pembaruan.Keadaan.MEMERIKSA -> Teks("Memeriksa..."); Pembaruan.Keadaan.MENGUNDUH -> Teks("$baru sedang diunduh.")
        Pembaruan.Keadaan.SIAP, Pembaruan.Keadaan.PERLU_IZIN -> { Teks("$baru siap dipasang."); Tombol("Pasang sekarang", lebar, utama = true) { p.pasangSekarang(ctx) } }
        Pembaruan.Keadaan.PERLU_SETUJU -> { Teks("$baru menunggu persetujuanmu."); Tombol("Setujui", lebar, utama = true) { p.setuju?.let { ctx.startActivity(it) } } }
        Pembaruan.Keadaan.GAGAL -> { Teks("Belum berhasil. Periksa internet, lalu coba lagi."); Tombol("Coba lagi", lebar) { p.periksa(ctx) } }
    } }
