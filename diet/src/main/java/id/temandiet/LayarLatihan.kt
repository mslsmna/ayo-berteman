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

@Composable
fun LayarLatihan(m: Milik) {
    val p = m.penghitung; val c = m.catatan; val h = m.hitung; val w = LokalWarna.current
    LaunchedEffect(h.kunciLatihan) { p.segarkan() }
    val sudah = c.log(hariIni()).gerak
    Papan {
        Teks("${h.latihanHariIni}. Sekitar ${p.menit} menit." + if (h.mingguRingan) " Minggu ini dibuat ringan." else "", Modifier.padding(top = 8.dp, bottom = 12.dp))
        Row(Modifier.fillMaxWidth().height(14.dp).clearAndSetSemantics { contentDescription = "Langkah ${minOf(p.ke + 1, p.daftar.size)} dari ${p.daftar.size}" }, Arrangement.spacedBy(2.dp), Alignment.Bottom) {
            p.daftar.forEachIndexed { i, x -> Box(Modifier.weight(x.detik.toFloat()).height(if (x.istirahat) 6.dp else 14.dp).background(if (i < p.ke) w.diPapan else if (i == p.ke) w.cabai else w.papan2, RoundedCornerShape(2.dp))) }
        }
        Judul(waktu(p.tampil), Modifier.padding(top = 14.dp), 128, baris = 1)
        Judul(if (p.selesai) "Latihan hari ini selesai" else p.kini.judul, Modifier.padding(top = 10.dp))
        Teks(if (!p.selesai) p.kini.ket else if (sudah) "Sudah dicentang di Hari ini." else "Ada bagian yang dilewati, jadi belum dicentang.", Modifier.heightIn(min = 74.dp).padding(top = 4.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Tombol("Mundur", Modifier.weight(1f), aktif = p.ke > 0) { p.pindah(-1) }
            Tombol(if (p.jalan) "Jeda" else if (p.selesai) "Ulangi" else if (p.sudahMulai) "Lanjut" else "Mulai", Modifier.weight(1.5f), utama = true) { p.mulaiJeda() }
            Tombol("Lewati", Modifier.weight(1f), aktif = !p.selesai) { p.pindah(1) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp).heightIn(min = 8.dp), Arrangement.SpaceBetween) { if (p.sudahMulai) TombolPolos("Ulang dari awal") { p.ulang() }; if (p.selesai && !sudah) TombolPolos("Tetap centang selesai") { c.aturGerak(true) } }
    }
    Isi {
        Bagian(true) { Judul("Urutan hari ini"); p.daftar.ringkas().forEachIndexed { i, (a, b) -> if (i > 0) Garis(); Column(Modifier.padding(vertical = 3.dp)) { Teks(a, tebal = true); Redup(b) } } }
        Perhatian("Berhenti kalau") { Teks("Dada sakit, sesak berat, atau pusing. Kalau lutut sakit, kecilkan gerakannya atau ganti jalan kaki.") }
        Bagian(true) { Judul("Jadwal seminggu"); Tabel(m.program.jadwalLatihan.map { listOf(it.first, it.second) }, listOf(.32f, 1f), tebalBaris = hariIni().dayOfWeek.value - 1) }
        val punya = ALAT.count { c.alat(it.id) } + c.alatLain.size
        Lipat("alat", judul = { Judul("Alat di rumah", ukuran = 21); Redup("$punya alat, dengan cara pakainya") }) {
            ALAT.forEach { a -> Centang(a.nama, c.alat(a.id), coret = false) { c.aturAlat(a.id, it) }; Column(Modifier.padding(start = 38.dp)) { a.cara.forEach { (x, y) -> Redup("$x: ${y.replaceFirstChar { it.lowercase() }}") } } }
            c.alatLain.forEachIndexed { i, x -> Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Teks(x, Modifier.weight(1f)); TombolPolos("Hapus") { c.aturAlatLain(c.alatLain.filterIndexed { k, _ -> k != i }) } } }
            var baru by rememberSaveable { mutableStateOf("") }; val fokus = LocalFocusManager.current
            fun tambah() { if (baru.isNotBlank()) { c.aturAlatLain(c.alatLain + baru.trim()); baru = ""; fokus.clearFocus() } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) { Isian("Alat lain", baru, { baru = it }, Modifier.weight(1f), "Contoh: barbel", selesai = ::tambah); Tombol("Tambah") { tambah() } }
        }
        Kaki()
    }
}

class Alat(val id: String, val nama: String, vararg val cara: Pair<String, String>)
val ALAT = listOf(
    Alat("stepper", "Stepper (V-stepper atau mini stepper)", "Stepper" to "Injak bergantian dengan tempo stabil, badan tegak, pegang sesuatu kalau perlu."),
    Alat("dumbbell", "Dumbbell (sepasang, misal 5 kg)", "Bicep curl" to "Siku nempel badan, angkat dumbbell ke bahu, turunkan pelan.", "Goblet squat" to "Pegang 1 dumbbell di depan dada, jongkok pelan, berdiri lagi.", "Dumbbell row" to "Badan condong, tarik dumbbell ke pinggang, turunkan pelan. Ganti tangan.", "Shoulder press" to "Dorong dumbbell dari bahu ke atas kepala, turunkan pelan."),
    Alat("band", "Resistance band", "Band row" to "Injak atau ikat band, tarik ke arah perut, siku dekat badan.", "Band pull-apart" to "Pegang band selebar bahu, tarik ke samping sampai dada."),
    Alat("skipping", "Tali skipping", "Lompat tali" to "Lompatan kecil dan ringan. Kalau lutut sakit, ganti jalan di tempat."),
    Alat("pullup", "Palang pull-up", "Gantung di palang" to "Gantung dengan tangan lurus, bahu ditarik sedikit ke bawah.", "Pull-up negatif" to "Mulai dari atas (pakai kursi), turun sepelan mungkin."),
    Alat("kettlebell", "Kettlebell", "Kettlebell swing" to "Ayun pakai dorongan pinggul, bukan tangan. Punggung lurus."),
    Alat("bangku", "Bangku atau kursi kokoh", "Step-up" to "Naik ke bangku satu kaki, turun pelan, ganti kaki.", "Push-up miring" to "Tangan di bangku, badan lurus, turun-naik."),
    Alat("pushupbar", "Push-up bar", "Push-up" to "Pegang bar, turun pelan sampai dada dekat lantai. Mulai dari lutut kalau berat."),
    Alat("plankbar", "Plank bar", "Plank" to "Siku atau tangan di plank bar, badan lurus dari kepala sampai tumit, perut dikencangkan."),
    Alat("abroller", "Ab roller", "Dari lutut" to "Berlutut di matras, dorong roller sedikit ke depan, tarik balik pakai perut. Jarak pendek dulu, punggung jangan melengkung."),
    Alat("handgrip", "Hand grip yang bisa diatur beratnya", "Remas" to "Remas kuat 2 detik, lepas pelan. Ganti tangan di tengah waktu. Kalau 15 kali terasa ringan, naikkan beratnya satu tingkat."),
    Alat("fingergrip", "Penguat jari (finger grip)", "Tekan per jari" to "Tekan tiap jari bergantian, tahan 2 detik, lepas pelan. Ganti tangan di tengah waktu."),
    Alat("matras", "Matras"),
)
