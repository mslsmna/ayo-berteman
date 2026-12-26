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

@Composable
fun LayarLatihan(m: Milik) {
    val p = m.penghitung; val c = m.catatan; val h = m.hitung; val w = LokalWarna.current; val arah = LokalArah.current
    LaunchedEffect(h.kunciLatihan) { p.segarkan() }
    val sudah = c.log(hariIni()).gerak
    Papan {
        Row(Modifier.padding(top = 10.dp).fillMaxWidth().height(14.dp).clearAndSetSemantics { contentDescription = "Langkah ${minOf(p.ke + 1, p.daftar.size)} dari ${p.daftar.size}" }, Arrangement.spacedBy(2.dp), Alignment.Bottom) {
            p.daftar.forEachIndexed { i, x -> Box(Modifier.weight(x.detik.toFloat()).height(if (x.istirahat) 6.dp else 14.dp).background(if (i < p.ke) w.diPapan else if (i == p.ke) w.cabai else w.papan2, RoundedCornerShape(2.dp))) }
        }
        Judul(waktu(p.tampil), Modifier.padding(top = 12.dp), 128, baris = 1)
        Judul(if (p.selesai) "Selesai" else p.kini.judul.replace(" · ", ", "), Modifier.padding(top = 8.dp))
        Teks(if (!p.selesai) p.kini.ket.replace(" · ", ", ") else if (sudah) "Sudah dicentang." else "Ada yang dilewati, jadi belum dicentang.", Modifier.heightIn(min = 58.dp).padding(top = 2.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Tombol("Mundur", Modifier.weight(1f), aktif = p.ke > 0) { p.pindah(-1) }
            Tombol(if (p.jalan) "Jeda" else if (p.selesai) "Ulangi" else if (p.sudahMulai) "Lanjut" else "Mulai", Modifier.weight(1.5f), utama = true) { p.mulaiJeda() }
            Tombol("Lewati", Modifier.weight(1f), aktif = !p.selesai) { p.pindah(1) }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).heightIn(min = 6.dp), Arrangement.SpaceBetween) { if (p.sudahMulai) TombolPolos("Dari awal") { p.ulang() }; if (p.selesai && !sudah) TombolPolos("Tetap centang") { c.aturGerak(true) } }
    }
    Isi {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 16.dp), Arrangement.spacedBy(6.dp)) { val senin = hariIni().minusDays(hariIni().dayOfWeek.value - 1L)
            for (i in 0..6) { val t = senin.plusDays(i.toLong()); val nama = h.namaLatihan(i); val kini = t == hariIni(); val beres = c.log(t).gerak; val b = RoundedCornerShape(10.dp); val warna = if (beres) w.diAksi else w.tinta
                Column(Modifier.weight(1f).clip(b).background(if (beres) w.aksi else w.tipis).border(2.5.dp, if (kini) w.aksi else Color.Transparent, b).padding(vertical = 8.dp).clearAndSetSemantics { contentDescription = "${t.hari}: $nama" + (if (kini) ", hari ini" else "") + if (beres) ", selesai" else "" }, Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                    Teks(t.hari.take(3), ukuran = 13, warna = warna, baris = 1); val huruf = Regex("([A-Z])$").find(nama)?.value
                    if (huruf != null) Judul(huruf, ukuran = 24, warna = warna, kepala = false) else Box(Modifier.height(26.dp), Alignment.Center) { Icon(Gambar.Tangga, null, Modifier.size(22.dp), tint = warna) } } } }
        p.daftar.ringkas().forEach { (nama, takar) -> Garis(); Row(Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Teks(nama, Modifier.weight(1f)); Teks(takar, tebal = true) } }
        Garis(); Row(Modifier.padding(vertical = 16.dp), Arrangement.spacedBy(14.dp)) { Icon(Gambar.Awas, null, Modifier.size(24.dp), tint = w.cabai); Teks("Berhenti kalau dada sakit, sesak, atau pusing.", tebal = true, warna = w.cabai) }
        Garis(); Baris(Gambar.Buku, "Semua latihan dan caranya") { arah.buka("latihan") }; Garis()
    }
}
@Composable
fun HalamanLatihan(m: Milik) = Isi { val p = m.program; val f = m.hitung.fase; val x = p.latihan.getValue(f.nama); var paket by rememberSaveable { mutableStateOf("A") }
    Pilihan(listOf("A" to "Kekuatan A", "B" to "Kekuatan B", "lain" to "Lainnya"), paket, Modifier.padding(vertical = 14.dp)) { paket = it }
    if (paket == "lain") { (listOf("Stepper" to x.stepper, "Naik level" to x.progres) + p.gerak).forEachIndexed { i, (a, b) -> if (i > 0) Garis(); BarisPoin(Poin(a, b)) }; Garis(); BarisPoin(Poin("Kapan harus berhenti", p.berhenti.joinToString("\n\n")), warna = LokalWarna.current.cabai) }
    else (if (paket == "A") x.a else x.b).forEachIndexed { i, g -> if (i > 0) Garis(); Row(Modifier.padding(vertical = 11.dp), Arrangement.spacedBy(12.dp)) { Column(Modifier.weight(1f)) { Teks(g.nama, tebal = true); Redup(listOf(g.alat, if (g.tempo == "-") "" else "tempo ${g.tempo}", "istirahat ${g.istirahat}").filter { it.isNotEmpty() }.joinToString(", ")) }; Teks(g.set.replace(Regex("\\s*\\(.*\\)"), "").replace(" x ", " × "), tebal = true) } } }
