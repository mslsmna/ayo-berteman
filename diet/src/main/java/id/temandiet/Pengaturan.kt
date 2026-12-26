package id.temandiet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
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
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import id.bersama.Pembaruan

@Composable
fun LayarPengaturan(m: Milik) {
    val c = m.catatan; val h = m.hitung; val f = h.fase; val w = LokalWarna.current; val ctx = LocalContext.current
    Papan { Spacer(Modifier.height(8.dp)) }
    Isi {
        Bagian(true) { Judul("Tampilan"); val b = RoundedCornerShape(8.dp)
            Row(Modifier.fillMaxWidth().clip(b).border(1.5.dp, w.redup, b).selectableGroup()) { listOf("otomatis" to "Ikut HP", "terang" to "Terang", "gelap" to "Gelap").forEach { (k, t) -> val ya = c.tema == k; Box(Modifier.weight(1f).background(if (ya) w.aksi else Color.Transparent).selectable(ya, role = Role.RadioButton) { c.aturTema(k) }.heightIn(min = 48.dp), Alignment.Center) { Teks(t, tebal = true, warna = if (ya) w.diAksi else w.tinta) } } } }
        Bagian { Judul("Pembaruan aplikasi"); PanelPembaruan() }
        Bagian { Judul("Profil"); val tb = angka(c.profil("tb"))
            Tabel(listOf(listOf("Umur", "${c.profil("umur")} tahun, ${if (c.laki) "laki-laki" else "perempuan"}"), listOf("Tinggi", "${koma(tb)} cm"), listOf("Berat awal", "${koma(c.beratAwal)} kg" + if (tb > 0) ", IMT ${koma(c.beratAwal / (tb * tb / 10000))}" else ""), listOf("Berat sekarang", "${koma(c.beratKini)} kg"), listOf("Target", "${koma(c.target)} kg, sekitar ${h.tanggalTarget.tulis()}"), listOf("Fase", "${f.nama}, ${ribuan(f.kkal)} kkal sehari"), listOf("Mulai", "${h.mulai.hari}, ${h.mulai.tulis()}"), listOf("Budget belanja", "${rupiah(m.program.budget)} sebulan")), listOf(.6f, 1f), redupKolom = 0)
            Redup("Berat dan lingkar pinggang dicatat lewat tombol Catat.") }
        Bagian {
            var t by rememberSaveable { mutableStateOf("") }; var ket by rememberSaveable { mutableStateOf("") }; var yakin by remember { mutableStateOf(false) }
            Judul("Cadangan"); Redup("Catatan cuma ada di HP ini. Simpan salinannya sesekali. Teks cadangan dari versi web juga bisa dipulihkan di sini.")
            Tombol("Salin cadangan", Modifier.fillMaxWidth()) { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Cadangan Teman Diet", c.cadangan())); ket = "Sudah disalin. Tempel di catatan atau kirim ke dirimu sendiri." }
            Isian("Teks cadangan", t, { t = it; yakin = false }, contoh = "Tempel di sini untuk memulihkan", baris = 3)
            Tombol(if (yakin) "Yakin? Catatan sekarang akan diganti" else "Pulihkan dari teks", aktif = t.isNotBlank()) { if (!yakin) yakin = true else { yakin = false; if (c.pulihkan(t)) { t = ""; m.penghitung.segarkan(); ket = "Catatan sudah dipulihkan." } else ket = "Teksnya bukan cadangan Teman Diet yang utuh. Salin lagi dari awal sampai akhir." } }
            if (ket.isNotEmpty()) Teks(ket, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        Bagian { var yakin by remember { mutableStateOf(false) }
            Judul("Hapus catatan"); Redup("Menghapus semua berat, lingkar pinggang, centang makan, air, dan belanja di HP ini. Nggak bisa dikembalikan.")
            Tombol(if (yakin) "Yakin? Tekan lagi buat hapus" else "Hapus semua catatan") { if (yakin) c.hapusCatatan(); yakin = !yakin } }
        Kaki()
    }
}
@Composable
private fun PanelPembaruan() {
    val ctx = LocalContext.current; val p = Pembaruan; val baru = if (p.versiBaru.isEmpty()) "Versi baru" else "Versi ${p.versiBaru}"
    Redup("Terpasang: versi ${BuildConfig.VERSION_NAME}. Aplikasi mencari versi baru sendiri dan memasangnya waktu tidak sedang dipakai.")
    if (!p.bolehMemasang(ctx)) { Teks("Supaya bisa memperbarui sendiri, izinkan sekali saja: ketuk tombol ini, lalu nyalakan izin untuk Teman Diet."); Tombol("Izinkan pembaruan otomatis", utama = true) { p.mintaIzin(ctx) } }
    else when (p.keadaan) {
        Pembaruan.Keadaan.TERBARU -> { Teks("Tidak ada versi baru."); Tombol("Periksa sekarang") { p.periksa(ctx) } }
        Pembaruan.Keadaan.MEMERIKSA -> Teks("Memeriksa...")
        Pembaruan.Keadaan.MENGUNDUH -> Teks("$baru sedang diunduh.")
        Pembaruan.Keadaan.SIAP, Pembaruan.Keadaan.PERLU_IZIN -> { Teks("$baru siap dipasang. Aplikasi akan tertutup sebentar."); Tombol("Pasang sekarang", utama = true) { p.pasangSekarang(ctx) } }
        Pembaruan.Keadaan.PERLU_SETUJU -> { Teks("$baru menunggu persetujuanmu."); Tombol("Setujui", utama = true) { p.setuju?.let { ctx.startActivity(it) } } }
        Pembaruan.Keadaan.GAGAL -> { Teks("Belum berhasil. Periksa internet, lalu coba lagi."); Tombol("Coba lagi") { p.periksa(ctx) } }
    }
}
