package id.ayoberteman

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import id.bersama.Pembaruan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Tombol ke menu orang tua: harus ditahan supaya anak tidak masuk tanpa sengaja. */
@Composable
fun TahanOrangTua(buka: () -> Unit, tulisan: Boolean, putih: Boolean = false, teks: String = "Orang tua") {
    val w = LokalWarna.current; var tahan by remember { mutableStateOf(false) }
    val warna = if (putih) Color.White else w.tipis; val tinta = if (putih) Warna.Gelap else w.tinta
    Row(Modifier.height(61.dp).padding(bottom = 5.dp).background(if (tahan) Warna.Kuning else warna, RoundedCornerShape(14.dp))
        .semantics { contentDescription = "Untuk orang tua, tahan dua detik"; onClick { buka(); true } }
        .pointerInput(Unit) { coroutineScope { val cakupan: CoroutineScope = this
            detectTapGestures(onPress = { tahan = true; val t = cakupan.launch { delay(1600); tahan = false; buka() }; tryAwaitRelease(); t.cancel(); tahan = false }) } }
        .padding(horizontal = 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Ikon("people", 28.dp, tinta); if (tulisan) Teks(teks, 20, tebal = true, warna = tinta) }
}

@Composable
fun LayarAlbum(kembali: () -> Unit) {
    val k = LokalKemajuan.current; val w = LokalWarna.current; val u = LokalUkuran.current; val dapat = Isi.minggu.indices.map { k.selesai.containsKey(it * 5 + 4) }; val n = dapat.count { it }; val pinggir = if (u == Ukuran.HP) 16.dp else 24.dp
    Column(Modifier.fillMaxSize()) { Bilah("Album", kembali) { Bintang() }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(Modifier.padding(pinggir, 20.dp), Arrangement.spacedBy(14.dp)) { KoleksiHewan() }
            Column(Modifier.padding(pinggir, 20.dp), Arrangement.spacedBy(22.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Teks("Stiker", 28, tebal = true); Teks("$n dari ${dapat.size}", 20, warna = w.tinta2) }
                Isi.minggu.indices.chunked(if (u == Ukuran.HP) 2 else 4).forEach { b -> Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) { b.forEach { i -> val m = Isi.minggu[i]
                    Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
                        if (dapat[i]) { Lukisan("stiker_${m.stiker}", Modifier.widthIn(max = 190.dp).fillMaxWidth().aspectRatio(1f)); Teks(m.namaStiker, 22, tebal = true, rata = TextAlign.Center) }
                        else Box(Modifier.padding(12.dp).widthIn(max = 156.dp).fillMaxWidth().aspectRatio(1f).drawBehind { drawCircle(w.tinta2, size.minDimension / 2 - 2.dp.toPx(), style = Stroke(4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(), 9.dp.toPx())))) }, Alignment.Center) { Teks("${i + 1}", 44, tebal = true, warna = w.tinta2) }
                    } } } }
            }
            Column(Modifier.fillMaxWidth().background(w.laut)) {
                Row(Modifier.fillMaxWidth().padding(pinggir, 24.dp), Arrangement.SpaceBetween) { Teks("Foto bareng teman", 28, tebal = true, warna = Color.White); Teks("$n dari ${dapat.size}", 20, warna = Color.White) }
                Isi.minggu.indices.chunked(if (u == Ukuran.HP) 4 else 8).forEach { b ->
                    Box(Modifier.fillMaxWidth().height(if (u == Ukuran.HP) 170.dp else 260.dp)) { Tempat("taman", Modifier.fillMaxSize())
                        Row(Modifier.align(Alignment.BottomCenter).widthIn(max = 1280.dp).fillMaxWidth()) { b.forEach { i -> Lukisan(Gambar.anak(Isi.minggu[i].teman), Modifier.weight(1f), saring = if (dapat[i]) null else ColorFilter.tint(Color(0xFF5E7F4C))) } } }
                    Row(Modifier.fillMaxWidth().background(w.halaman).padding(vertical = 14.dp)) { b.forEach { i -> Teks(if (dapat[i]) Isi.teman.getValue(Isi.minggu[i].teman) else "?", 20, Modifier.weight(1f), tebal = true, rata = TextAlign.Center) } }
                }
            }
            Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars))
        } }
}
@Composable
fun LayarPustaka(kembali: () -> Unit, pilih: (Cerita) -> Unit) {
    val k = LokalKemajuan.current; val s = LokalSuara.current; val u = LokalUkuran.current
    val daftar = Isi.minggu.flatMapIndexed { mi, m -> m.cerita.filterIndexed { i, _ -> k.selesai.containsKey(mi * 5 + i) } }.map { Isi.cerita.getValue(it) }
    Column(Modifier.fillMaxSize()) { Bilah("Perpustakaan cerita", kembali) { Bintang() }
        LazyColumn(Modifier.weight(1f).padding(horizontal = if (u == Ukuran.HP) 16.dp else 24.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            item { Teks(if (daftar.isEmpty()) "Selesaikan latihan hari pertama dulu, nanti ceritanya muncul di sini." else "Cerita yang sudah kamu mainkan bisa diulang di sini.", 22, Modifier.padding(top = 12.dp)) }
            val kolom = when (u) { Ukuran.LEBAR -> 3; Ukuran.TEGAK -> 2; Ukuran.HP -> 1 }
            items(daftar.chunked(kolom)) { b -> Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                b.forEach { c -> Timbul({ s.nada(Suara.KETUK); pilih(c) }, Modifier.weight(1f), sudut = 18.dp) { Column(Modifier.clip(RoundedCornerShape(18.dp))) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1.6f)) { Tempat(c.tempat, Modifier.fillMaxSize()); Lukisan(Gambar.anak(c.teman), Modifier.align(Alignment.BottomCenter).fillMaxHeight(.84f)) }
                    Teks(c.judul, 24, Modifier.padding(18.dp, 12.dp), tebal = true) } } }
                repeat(kolom - b.size) { Spacer(Modifier.weight(1f)) } } }
            item { Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars).height(20.dp)) }
        } }
}

/* ---------- istirahat dan batas waktu ---------- */
@Composable
fun LayarIstirahat(sisa: Int, lanjut: () -> Unit) = Box(Modifier.fillMaxSize().background(LokalWarna.current.halaman).pointerInput(Unit) { detectTapGestures { } }.windowInsetsPadding(WindowInsets.statusBars)) {
    Buku("taman", Gambar.anak("lia")) { Teks("Istirahat sebentar, yuk", 40, tebal = true); Teks("Matamu juga perlu istirahat. Coba lihat ke luar jendela, minum air, atau regangkan badan.", 22)
        Teks("%d:%02d".format(sisa / 60, sisa % 60), 80, tebal = true); Tombol(if (sisa > 0) "Tunggu sebentar" else "Lanjut main", lanjut, utama = true, aktif = sisa <= 0) } }
@Composable
fun LayarHabis(orangTua: () -> Unit) = Box(Modifier.fillMaxSize().background(LokalWarna.current.halaman).pointerInput(Unit) { detectTapGestures { } }.windowInsetsPadding(WindowInsets.statusBars)) {
    Buku("lapangan", Gambar.anak("lia")) { Teks("Selesai untuk hari ini", 40, tebal = true); Teks("Sekarang waktunya main di luar atau ngobrol sama keluarga. Sampai besok!", 22); TahanOrangTua(orangTua, true, teks = "Orang tua: tahan 2 detik") } }

/* ---------- menu orang tua ---------- */
/** Tiap bagian menu orang tua di kartunya sendiri, supaya mudah dipindai. */
@Composable
private fun Panel(judul: String, isi: @Composable () -> Unit) = Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).background(if (LokalWarna.current.halaman == Color(0xFFFFFBF5)) Color.White else LokalWarna.current.tipis, RoundedCornerShape(24.dp)).border(1.dp, LokalWarna.current.garis, RoundedCornerShape(24.dp)).padding(22.dp, 18.dp), Arrangement.spacedBy(12.dp)) { Teks(judul, 24, tebal = true); isi() }
@Composable
private fun Baris(teks: String, isi: @Composable () -> Unit) = if (LokalUkuran.current == Ukuran.HP) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Teks(teks, 18); isi() } else Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Teks(teks, 18, Modifier.weight(1f)); isi() }
@Composable
private fun Kecil(teks: String, utama: Boolean = false, tekan: () -> Unit) = Tombol(teks, tekan, utama = utama, ukuran = 18, tinggi = 52.dp)
@Composable
private fun Pilihan3(nilai: List<Pair<Int, String>>, kini: Int, atur: (Int) -> Unit) { val w = LokalWarna.current
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { nilai.forEach { (v, t) -> Timbul({ atur(v) }, Modifier.heightIn(min = 53.dp), if (v == kini) w.tinta else w.tipis, if (v == kini) w.tinta else w.tepi, 10.dp) { Teks(t, 17, Modifier.padding(horizontal = 14.dp), warna = if (v == kini) w.halaman else w.tinta) } } } }

@Composable
fun LayarOrangTua(kembali: () -> Unit) {
    val k = LokalKemajuan.current; val s = LokalSuara.current; val w = LokalWarna.current; val ctx = LocalContext.current; val n = k.hariBerikut; val m = Isi.minggu[minOf(n / 5, Isi.minggu.size - 1)]
    var cadangan by remember { mutableStateOf("") }; var ketCadangan by remember { mutableStateOf("") }; var yakinPulih by remember { mutableStateOf(false) }; var yakinHapus by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) { Bilah("Untuk orang tua", kembali)
        val kiri: @Composable ColumnScope.() -> Unit = {
            Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
                listOf(Triple("${k.selesai.size}/${Isi.jumlahHari}", "hari selesai", Color(0xFFFFE9C2)), Triple("${k.misi.values.count { it.startsWith("tried") }}/${k.misi.size}", "misi dicoba", Color(0xFFDDF0E2)), Triple("${k.bintang}", "bintang", Color(0xFFFFF4C9))).forEach { (a, b, c) -> Column(Modifier.weight(1f).background(c, RoundedCornerShape(24.dp)).padding(18.dp, 14.dp)) { Teks(a, 36, tebal = true, warna = Warna.Gelap); Teks(b, 16, warna = Color(0xFF5A666E)) } } }
            Panel("Minggu ini: ${m.skill}") { Teks(m.saran, 18) }
            Panel("Tangga misi") { listOf("Di rumah", "Di sekolah, belum perlu ngobrol", "Satu kalimat ke satu anak", "Main bareng satu anak").forEachIndexed { i, t -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Box(Modifier.size(34.dp).background(if (i <= k.anak) Warna.Kuning else w.garis, CircleShape), Alignment.Center) { Teks("${i + 1}", 18, tebal = true, warna = Warna.Gelap) }; Teks(t, 19, tebal = i == k.anak, warna = if (i <= k.anak) w.tinta else w.tinta2) } }
                Teks("Misi sekarang: ${k.misiKini}", 18); Teks("Dia naik sesudah tiga misi dicoba, dan turun lagi kalau dua kali terasa susah. Nggak perlu ditagih. Yang paling membantu: minta wali kelas mendudukkan dia dengan satu anak yang ramah, lalu sesekali undang anak itu menggambar atau jajan bareng di rumah. Kalau ada yang mengejek atau menjauhi dia, itu urusan guru dan orang tua, bukan dia yang disuruh lebih berani.", 18, warna = w.tinta2) }
            Panel("Kemajuan per minggu") { Isi.minggu.forEachIndexed { i, x -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Teks("Minggu ${i + 1}: ${x.skill}", 18, Modifier.weight(1f)); Row(Modifier.width(130.dp), Arrangement.spacedBy(5.dp)) { for (h in 0..4) Box(Modifier.weight(1f).height(14.dp).background(if (k.selesai.containsKey(i * 5 + h)) Warna.Kuning else w.garis, RoundedCornerShape(3.dp))) } } } }
            Panel("Cerita misi sekolah") { if (k.misi.isEmpty()) Teks("Belum ada. Setelah hari pertama, aplikasi akan menanyakan misinya keesokan hari.", 18, warna = w.tinta2)
                k.misi.toSortedMap(compareByDescending { it }).entries.take(6).forEach { (h, v) -> Column { Teks(Rencana.label(h), 18, tebal = true); Teks("${v.substringAfter('|', Rencana.misi(h))} (${when (v.substringBefore('|')) { "tried" -> "sudah dicoba"; "later" -> "belum sempat"; else -> "masih susah" }})", 18) } } }
            Panel("Cara pakai yang paling membantu") { Teks("Main hariannya sekitar 7 menit: permainan dulu, satu cerita pendek, lalu permainan lagi. Sesudah itu dia bebas main sampai batas waktu yang kamu atur di bawah. Waktu hewannya bertanya, biarkan dia menjawab dengan caranya sendiri, menunjuk gambar juga sudah cukup. Kalau dia mengucapkan kalimatnya, jawab seperti obrolan biasa, nggak perlu dipuji berlebihan.", 18); Teks("Aplikasi ini cuma alat bantu. Kalau dia sudah lama susah ngobrol, termasuk dengan keluarga, tanyakan ke dokter anak atau psikolog anak.", 18, warna = w.tinta2) }
        }
        val kanan: @Composable ColumnScope.() -> Unit = {
            Panel("Pembaruan aplikasi") { PanelPembaruan() }
            Panel("Kelas") { Teks("Cerita, soal berhitung, dan kemajuannya terpisah tiap kelas. Kalau terlalu gampang atau terlalu susah, ganti saja.", 18, warna = w.tinta2); Pilihan3(listOf(1 to "Kelas 1", 2 to "Kelas 2", 3 to "Kelas 3"), k.kelasPakai, k::pilihKelas) }
            Panel("Pengaturan") {
                OutlinedTextField(k.nama, { k.aturNama(it) }, Modifier.fillMaxWidth(), textStyle = TextStyle(fontFamily = Andika, fontSize = 20.sp, color = w.tinta), label = { Teks("Nama panggilan anak (boleh dikosongkan)", 16, warna = w.tinta2) }, singleLine = true)
                Baris("Kecepatan suara") { Slider(k.tempo, { k.aturTempo((it * 10).roundToInt() / 10f) }, Modifier.width(220.dp), onValueChangeFinished = { s.ucap("Halo, apa kabar?") }, valueRange = .6f..1.2f, steps = 5, colors = SliderDefaults.colors(thumbColor = Warna.Merah, activeTrackColor = Warna.Merah, inactiveTrackColor = w.garis, activeTickColor = Color.White, inactiveTickColor = w.tinta2)) }
                Baris("Musik") { Switch(k.musik, { k.aturMusik(it) }, colors = SwitchDefaults.colors(checkedTrackColor = Warna.DaunTua)) }
                Baris("Bunyi kecil waktu menjawab") { Switch(k.bunyi, { k.aturBunyi(it); s.nada(Suara.BENAR) }, colors = SwitchDefaults.colors(checkedTrackColor = Warna.DaunTua)) }
                Kecil("Coba suara") { s.ucap("Halo, apa kabar?") }
                if (n < Isi.jumlahHari && !k.terbuka(n)) Kecil("Buka ${Rencana.label(n)} sekarang") { k.bukaSekarang(n) }
            }
            Panel("Waktu main") { Teks("Untuk anak SD, sekitar 1 jam layar sehari sudah cukup, dengan istirahat tiap 20 menit. Waktu dihitung hanya saat aplikasi dibuka.", 18, warna = w.tinta2)
                Baris("Batas sehari") { Pilihan3(listOf(30, 45, 60, 90, 0).map { it to if (it > 0) "$it mnt" else "Tanpa batas" }, k.batas, k::aturBatas) }
                Baris("Istirahat setiap") { Pilihan3(listOf(15, 20, 30, 0).map { it to if (it > 0) "$it mnt" else "Mati" }, k.jeda, k::aturJeda) }
                Baris("Hari ini sudah main ${k.detik / 60} menit" + if (k.batas > 0) " dari ${k.batas + k.bonus}" else "") { if (k.batas > 0) Kecil("Tambah 15 menit hari ini") { k.tambahWaktu() } } }
            Panel("Hewan yang mendengar") { PanelDengar() }
            Panel("Rekam suara keluarga") { PanelRekam() }
            Panel("Cadangan") { Teks("Kemajuan cuma ada di perangkat ini. Teks cadangannya sama dengan versi web, jadi bisa dipindahkan ke sini atau ke sana.", 18, warna = w.tinta2)
                OutlinedTextField(cadangan, { cadangan = it; yakinPulih = false }, Modifier.fillMaxWidth(), textStyle = TextStyle(fontFamily = Andika, fontSize = 16.sp, color = w.tinta), label = { Teks("Teks cadangan", 16, warna = w.tinta2) }, minLines = 3, maxLines = 5)
                Kecil("Salin cadangan") { cadangan = k.cadangan(); (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Cadangan Ayo Berteman", cadangan)); ketCadangan = "Sudah disalin. Tempel di catatan atau kirim ke diri sendiri." }
                Kecil(if (yakinPulih) "Yakin? Kemajuan sekarang akan diganti" else "Pulihkan dari teks") { if (!yakinPulih) yakinPulih = true else { yakinPulih = false; ketCadangan = if (k.pulihkan(cadangan)) "Kemajuan sudah dipulihkan." else "Teksnya bukan cadangan Ayo Berteman yang utuh. Salin lagi dari awal sampai akhir." } }
                if (ketCadangan.isNotEmpty()) Teks(ketCadangan, 18) }
            Panel("Data") { Teks("Aplikasi ini tidak mengirim data ke mana pun. Internet hanya dipakai untuk mencari versi baru. Kemajuan, nama panggilan, dan rekaman cuma tersimpan di perangkat ini. Waktu hewan mendengar, mikrofon hanya mengukur keras suara anak. Suaranya tidak direkam dan tidak disimpan.", 18, warna = w.tinta2); Teks("Suara dibuat komputer dengan Supertonic 3 dari Supertone, lisensi OpenRAIL-M. Huruf Andika dari SIL International, lisensi OFL.", 18, warna = w.tinta2)
                Kecil(if (yakinHapus) "Ketuk lagi untuk mengulang kelas ${k.kelasPakai} dari hari pertama" else "Ulang kelas ${k.kelasPakai} dari awal") { if (!yakinHapus) yakinHapus = true else { yakinHapus = false; k.ulangKelas() } } }
        }
        // Di tablet, ringkasan anak di kiri dan pengaturan di kanan, supaya tidak perlu menggulir satu kolom panjang.
        if (LokalUkuran.current == Ukuran.HP) Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars).padding(20.dp, 8.dp)) { kiri(); kanan() }
        else Row(Modifier.weight(1f).fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(12.dp, 16.dp)) { Teks("Kemajuan anak", 28, Modifier.padding(bottom = 14.dp), tebal = true); kiri() }
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(12.dp, 16.dp)) { Teks("Atur aplikasi", 28, Modifier.padding(bottom = 14.dp), tebal = true); kanan() }
        } }
}
@Composable
private fun PanelPembaruan() {
    val ctx = LocalContext.current; val w = LokalWarna.current; val p = Pembaruan; val baru = if (p.versiBaru.isEmpty()) "Versi baru" else "Versi ${p.versiBaru}"
    Teks("Terpasang: versi ${BuildConfig.VERSION_NAME}. Aplikasi mencari versi baru sendiri dan memasangnya waktu tidak sedang dipakai.", 18, warna = w.tinta2)
    if (!p.bolehMemasang(ctx)) { Teks("Supaya bisa memperbarui sendiri, izinkan sekali saja: ketuk tombol ini, lalu nyalakan izin untuk Ayo Berteman.", 18); Kecil("Izinkan pembaruan otomatis", utama = true) { p.mintaIzin(ctx) } }
    else when (p.keadaan) {
        Pembaruan.Keadaan.TERBARU -> { Teks("Tidak ada versi baru.", 18); Kecil("Periksa sekarang") { p.periksa(ctx) } }
        Pembaruan.Keadaan.MEMERIKSA -> Teks("Memeriksa...", 18)
        Pembaruan.Keadaan.MENGUNDUH -> Teks("$baru sedang diunduh.", 18)
        Pembaruan.Keadaan.SIAP, Pembaruan.Keadaan.PERLU_IZIN -> { Teks("$baru siap dipasang. Aplikasi akan tertutup sebentar.", 18); Kecil("Pasang sekarang", utama = true) { p.pasangSekarang(ctx) } }
        Pembaruan.Keadaan.PERLU_SETUJU -> { Teks("$baru menunggu persetujuanmu.", 18); Kecil("Setujui", utama = true) { p.setuju?.let { ctx.startActivity(it) } } }
        Pembaruan.Keadaan.GAGAL -> { Teks("Belum berhasil. Periksa internet, lalu coba lagi.", 18); Kecil("Coba lagi") { p.periksa(ctx) } }
    }
}
@Composable
private fun PanelDengar() {
    val ctx = LocalContext.current; val w = LokalWarna.current; var nyala by remember { mutableStateOf(Dengar.nyala(ctx)) }; var boleh by remember { mutableStateOf(Dengar.boleh(ctx)) }; var ditolak by remember { mutableStateOf(false) }
    val izin = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { boleh = it; ditolak = !it }
    Teks("Di Mukbang dan Jaga warung, hewannya langsung menjawab begitu anak bicara, apa pun ucapannya. Mikrofon hanya mengukur keras suaranya, tidak merekam dan tidak menyimpan apa pun. Tombol \"Sudah kubilang\" tetap ada.", 18, warna = w.tinta2)
    Baris("Hewan mendengar suara anak") { Switch(nyala, { nyala = it; Dengar.aturNyala(ctx, it); if (it && !boleh) izin.launch(Manifest.permission.RECORD_AUDIO) }, colors = SwitchDefaults.colors(checkedTrackColor = Warna.DaunTua)) }
    if (nyala && !boleh) { Kecil("Izinkan mikrofon") { izin.launch(Manifest.permission.RECORD_AUDIO) }
        if (ditolak) Teks("Android tidak menampilkan pertanyaan izinnya lagi. Buka Setelan Android, Aplikasi, Ayo Berteman, Izin, lalu nyalakan Mikrofon.", 18, warna = w.tinta2) }
}
@Composable
private fun PanelRekam() {
    val s = LokalSuara.current; val w = LokalWarna.current; val ctx = LocalContext.current; var buka by remember { mutableStateOf<Int?>(null) }; var ket by remember { mutableStateOf("") }; var menunggu by remember { mutableStateOf<String?>(null) }
    val izin = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { boleh -> val t = menunggu; menunggu = null; if (boleh && t != null) s.mulaiRekam(t) else if (!boleh) ket = "Izinkan mikrofon dulu di pengaturan aplikasi, lalu ketuk Rekam lagi." }
    val kelompok = remember { listOf("Umum" to listOf("Bagus sekali! Itu cara yang ramah.", "Sekarang coba ucapkan keras-keras.", "Hebat, kamu berani!", "Gimana, sudah dicoba?", "Coba lihat lagi mukanya.", "Latihan hari ini selesai!")) + Isi.minggu.mapIndexed { i, m ->
        "Minggu ${i + 1}: ${m.skill}" to (m.cerita.flatMap { id -> val c = Isi.cerita.getValue(id); c.adegan.flatMap { a -> listOf(a.narasi, a.ucapan, a.tanya) + a.pilihan.flatMap { listOf(it.teks, it.balasan) } } + "Misi di sekolah: ${c.misi}" } + m.ucapan.map { it.teks } + m.susun.map { it.joinToString(" ") } + "Misi di sekolah: ${m.misi}").filter { it.isNotEmpty() }.distinct() } }
    Teks("Ketuk Rekam, ucapkan kalimatnya, lalu ketuk Stop. Kalimat yang belum direkam memakai suara bawaan aplikasi. Untuk kalimat teman, boleh pakai suara anak lain di keluarga.", 18, warna = w.tinta2)
    if (ket.isNotEmpty()) Teks(ket, 18, tebal = true)
    kelompok.forEachIndexed { i, (judul, isi) -> key(s.versiRekaman, i) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { s.berhentiRekam(); buka = if (buka == i) null else i }, Arrangement.SpaceBetween, Alignment.CenterVertically) { Teks(judul, 18, Modifier.weight(1f), tebal = buka == i); Teks("${isi.count { s.adaRekaman(it) }} / ${isi.size}", 16, warna = w.tinta2) }
        if (buka == i) isi.forEach { t -> val rekam = s.sedangMerekam == t; val ada = s.adaRekaman(t)
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                if (ada) Ikon("check", 22.dp, w.daun); Teks(t, 18, Modifier.weight(1f))
                Tombol(if (rekam) "Stop" else "Rekam", { if (rekam) s.berhentiRekam() else if (ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) { ket = ""; if (!s.mulaiRekam(t)) ket = "Mikrofonnya sedang dipakai aplikasi lain. Coba lagi sebentar." } else { menunggu = t; izin.launch(Manifest.permission.RECORD_AUDIO) } }, utama = rekam, ikon = "mic", ukuran = 18, tinggi = 52.dp)
                if (ada && !rekam) { Timbul({ s.ucap(t) }, Modifier.size(52.dp, 57.dp), sudut = 10.dp, ket = "Putar") { Ikon("play", 22.dp) }; Timbul({ s.hapusRekaman(t) }, Modifier.size(52.dp, 57.dp), sudut = 10.dp, ket = "Hapus") { Ikon("trash", 22.dp) } }
            } }
    } }
}
