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
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import id.bersama.Pembaruan

@Composable
fun LayarLainnya(m: Milik) {
    val c = m.catatan; val arah = LokalArah.current; val p = Pembaruan; val izin = p.bolehMemasang(LocalContext.current)
    Isi {
        listOf(Triple(Gambar.Jam, "Jadwal harian", "jadwal"), Triple(Gambar.Tanda, "Aturan", "aturan"), Triple(Gambar.Tangga, "Fase", "fase"), Triple(Gambar.Orang, "Kalau ada acara", "acara"), Triple(Gambar.Hati, "Kebiasaan", "kebiasaan"), Triple(Gambar.Panci, "Tips rasa", "rasa")).forEachIndexed { i, (ikon, nama, ke) -> if (i > 0) Garis(); Baris(ikon, nama) { arah.buka(ke) } }
        Garis(); Spacer(Modifier.height(18.dp)); Pilihan(listOf("otomatis" to "Ikut HP", "terang" to "Terang", "gelap" to "Gelap"), c.tema, Modifier.padding(bottom = 18.dp)) { c.aturTema(it) }
        Garis(); Baris(Gambar.Segar, "Pembaruan aplikasi", kanan = if (!izin) "belum diizinkan" else if (p.keadaan == Pembaruan.Keadaan.TERBARU) "versi ${BuildConfig.VERSION_NAME}" else if (p.versiBaru.isEmpty()) "" else "versi ${p.versiBaru} siap", warna = if (izin) LokalWarna.current.tinta else LokalWarna.current.cabai) { arah.buka("pembaruan") }
        Garis(); Baris(Gambar.Salin, "Cadangan") { arah.buka("cadangan") }; Garis(); Baris(Gambar.Info, "Profil dan tentang") { arah.buka("profil") }; Garis()
    }
}
@Composable
fun HalamanJadwal(m: Milik) = Isi { val w = LokalWarna.current; var k by rememberSaveable { mutableStateOf(m.hitung.kunciJadwal(hariIni())) }; val hariKunci = m.hitung.kunciJadwal(hariIni())
    Pilihan(listOf("A" to "Sen-Kam", "B" to "Jum", "S" to "Sab", "M" to "Min"), k, Modifier.padding(vertical = 14.dp)) { k = it }
    val baris = m.program.jadwal.getValue(k); val menit = jam().toLocalTime().let { it.hour * 60 + it.minute }; val kini = if (k == hariKunci) baris.indexOfLast { menitJam(it.awal) <= menit } else -1
    baris.forEachIndexed { i, x -> Box(Modifier.background(if (i == kini) w.tipis else Color.Transparent, RoundedCornerShape(8.dp))) { BarisPoin(x, { Teks(x.awal, Modifier.width(62.dp).padding(start = 8.dp), tebal = i == kini, warna = if (i == kini) w.tinta else w.redup) }, tebal = i == kini) } }
}
private fun menitJam(t: String) = t.split('.').let { it[0].toInt() * 60 + it[1].toInt() }
@Composable
fun HalamanAturan(m: Milik) = Isi { val p = m.program; Spacer(Modifier.height(8.dp)); p.aturan.forEachIndexed { i, x -> if (i > 0) Garis(); BarisPoin(x, { Judul("${i + 1}", Modifier.width(34.dp), 24, LokalWarna.current.aksi, kepala = false) }) }; Garis(); BarisPoin(Poin("Yang nggak dipakai", p.teks.getValue("hindari"))); m.catatan.kondisi.forEach { Garis(); BarisPoin(Poin("Buat kondisimu", it)) } }
@Composable
fun HalamanFase(m: Milik) { val h = m.hitung; val w = LokalWarna.current
    Isi { Spacer(Modifier.height(14.dp)); m.program.fase.forEach { f -> val kini = f === h.fase
        Column(Modifier.padding(bottom = 12.dp).fillMaxWidth().background(if (kini) w.papan else w.tipis, RoundedCornerShape(14.dp)).padding(16.dp), Arrangement.spacedBy(10.dp)) { val warna = if (kini) w.diPapan else w.tinta
            Row { Judul("${f.dari} → ${f.ke} kg", Modifier.weight(1f).alignByBaseline(), 30, warna); Teks(if (kini) "sekarang" else f.nama, Modifier.alignByBaseline(), 15, tebal = kini, warna = warna) }
            CompositionLocalProvider(LokalPapan provides kini) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { AngkaKecil(ribuan(f.kkal), "kkal", Modifier.weight(1f)); AngkaKecil("${f.protein} g", "protein", Modifier.weight(1f)); AngkaKecil("${f.minggu}", "minggu", Modifier.weight(1f)); AngkaKecil(koma(f.laju), "kg/minggu", Modifier.weight(1f)) } } } }
        BarisPoin(Poin("Kenapa secepat ini", m.program.teks.getValue("fase"))) } }
@Composable
fun HalamanAcara(m: Milik) = Isi { Spacer(Modifier.height(4.dp)); m.program.acara.forEachIndexed { i, (a, b) -> Lipat("acara$a", garis = i > 0, judul = { Teks(a, tebal = true) }) { b.forEach { x -> val k = x.substringBefore(": ", ""); if (k.length in 1..12) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Teks(k, Modifier.width(78.dp), tebal = true); Teks(x.substringAfter(": ").replaceFirstChar { it.uppercase() }, Modifier.weight(1f)) } else Teks(x) } } } }
@Composable
fun HalamanKebiasaan(m: Milik) = Isi { m.program.kebiasaan.forEachIndexed { i, (a, b) -> Judul(a, Modifier.padding(top = if (i == 0) 12.dp else 26.dp, bottom = 2.dp)); b.forEachIndexed { k, x -> if (k > 0) Garis(); BarisPoin(x, tebal = false) } } }
@Composable
fun HalamanTeks(daftar: List<String>) = Isi { Spacer(Modifier.height(16.dp)); Butir(daftar) }
@Composable
fun HalamanAman(m: Milik) = Isi { Spacer(Modifier.height(6.dp)); m.program.persiapan.aman.forEachIndexed { i, x -> if (i > 0) Garis(); BarisPoin(x) } }
@Composable
fun HalamanStok(m: Milik) = Isi { Spacer(Modifier.height(6.dp)); m.program.stok.forEachIndexed { i, (a, b, x) -> if (i > 0) Garis(); BarisPoin(Poin(a + if (b == "ada") "" else ", ${b.substringBefore(" (")}", x)) } }

@Composable
fun HalamanProfil(m: Milik) = Isi { val c = m.catatan; val h = m.hitung; val w = LokalWarna.current; var yakin by remember { mutableStateOf(false) }; Spacer(Modifier.height(8.dp))
    listOf("Umur" to "${c.profil("umur")} tahun", "Tinggi" to "${koma(angka(c.profil("tb")))} cm", "Berat awal" to "${koma(c.beratAwal)} kg", "Target" to "${koma(c.target)} kg", "Mulai" to h.mulai.tulis(), "Budget" to "${rupiah(m.program.budget)} sebulan").forEachIndexed { i, (a, b) -> if (i > 0) Garis(); Row(Modifier.fillMaxWidth().padding(vertical = 11.dp)) { Teks(a, Modifier.weight(1f), warna = w.redup); Teks(b, tebal = true) } }
    Garis(); Teks("Angka kalori dan harga adalah perkiraan. Kalau punya penyakit (gula, darah tinggi, jantung, sendi) atau ragu, tanya dulu ke dokter atau puskesmas. Catatanmu cuma tersimpan di HP ini.", Modifier.padding(vertical = 18.dp))
    Tombol(if (yakin) "Yakin? Ketuk lagi, nggak bisa dikembalikan" else "Hapus semua catatan", Modifier.fillMaxWidth()) { if (yakin) c.hapusCatatan(); yakin = !yakin } }
@Composable
fun HalamanCadangan(m: Milik) = Isi { val c = m.catatan; val ctx = LocalContext.current; var t by rememberSaveable { mutableStateOf("") }; var ket by rememberSaveable { mutableStateOf("") }; var yakin by remember { mutableStateOf(false) }
    Column(Modifier.padding(top = 18.dp), Arrangement.spacedBy(12.dp)) {
        Tombol("Salin cadangan", Modifier.fillMaxWidth(), utama = true) { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Cadangan Teman Diet", c.cadangan())); ket = "Sudah disalin. Tempel di catatan atau kirim ke dirimu sendiri." }
        Spacer(Modifier.height(4.dp)); Isian("Pulihkan", t, { t = it; yakin = false }, contoh = "Tempel teks cadangan, dari versi web juga bisa", baris = 3)
        Tombol(if (yakin) "Yakin? Catatan sekarang diganti" else "Pulihkan", Modifier.fillMaxWidth(), aktif = t.isNotBlank()) { if (!yakin) yakin = true else { yakin = false; if (c.pulihkan(t)) { t = ""; m.penghitung.segarkan(); ket = "Catatan sudah dipulihkan." } else ket = "Teksnya nggak utuh. Salin lagi dari awal sampai akhir." } }
        if (ket.isNotEmpty()) Teks(ket, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } }
@Composable
fun HalamanPembaruan() = Isi { val ctx = LocalContext.current; val p = Pembaruan; val baru = if (p.versiBaru.isEmpty()) "Versi baru" else "Versi ${p.versiBaru}"
    Column(Modifier.padding(top = 18.dp), Arrangement.spacedBy(12.dp)) {
        Judul("Versi ${BuildConfig.VERSION_NAME}"); val lebar = Modifier.fillMaxWidth()
        if (!p.bolehMemasang(ctx)) { Teks("Izinkan sekali, lalu versi baru terpasang sendiri saat aplikasi nggak dipakai."); Tombol("Izinkan pembaruan otomatis", lebar, utama = true) { p.mintaIzin(ctx) } }
        else when (p.keadaan) {
            Pembaruan.Keadaan.TERBARU -> { Teks("Sudah yang terbaru. Versi baru terpasang sendiri."); Tombol("Periksa sekarang", lebar) { p.periksa(ctx) } }
            Pembaruan.Keadaan.MEMERIKSA -> Teks("Memeriksa...")
            Pembaruan.Keadaan.MENGUNDUH -> Teks("$baru sedang diunduh.")
            Pembaruan.Keadaan.SIAP, Pembaruan.Keadaan.PERLU_IZIN -> { Teks("$baru siap dipasang."); Tombol("Pasang sekarang", lebar, utama = true) { p.pasangSekarang(ctx) } }
            Pembaruan.Keadaan.PERLU_SETUJU -> { Teks("$baru menunggu persetujuanmu."); Tombol("Setujui", lebar, utama = true) { p.setuju?.let { ctx.startActivity(it) } } }
            Pembaruan.Keadaan.GAGAL -> { Teks("Belum berhasil. Periksa internet, lalu coba lagi."); Tombol("Coba lagi", lebar) { p.periksa(ctx) } }
        } } }
