package id.temandiet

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
@Composable
fun LayarLatihan(m: Milik) {
    val p = m.penghitung; val c = m.catatan; val h = m.hitung; val w = LokalWarna.current; val arah = LokalArah.current; val v = LocalView.current; LaunchedEffect(h.kunciLatihan) { p.segarkan() }
    val sudah = c.log(hariIni()).gerak; val langkah = p.kini; val depan = p.daftar.drop(p.ke).firstOrNull { !it.istirahat } ?: langkah; val nama = depan.judul.substringBefore(" · ").replace(Regex(" \\d+/\\d+$"), "")
    val peraga = remember(nama) { Peragawan.cari(nama) }; val tempo = remember(depan.ket) { bacaTempo(depan.ket) }; val waktu = jamPeraga(nama)
    // Di HP kecil atau dengan huruf besar, angka timer harus tetap kelihatan tanpa menggulir.
    val layar = androidx.compose.ui.platform.LocalConfiguration.current; val tinggiPeraga = (layar.screenHeightDp * (if (layar.fontScale > 1.15f) .26f else .29f)).coerceIn(150f, 286f).dp
    Column {
        Isi { Row(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Judul(h.namaLatihan(hariIni().dayOfWeek.value - 1), Modifier.weight(1f), 20); Redup(if (p.sudahMulai && !p.selesai) "${p.ke + 1} dari ${p.daftar.size}" else "${p.menit} menit"); TombolAtur() }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp).height(4.dp).clearAndSetSemantics { contentDescription = "Langkah ${minOf(p.ke + 1, p.daftar.size)} dari ${p.daftar.size}" }, Arrangement.spacedBy(2.dp), Alignment.CenterVertically) { p.daftar.forEachIndexed { i, x -> Box(Modifier.weight(maxOf(x.detik, 20).toFloat()).height(if (x.istirahat) 2.dp else 4.dp).background(if (i < p.ke) w.isi else if (i == p.ke) w.tinta else w.b2, CircleShape)) } } }
        AnimatedContent(peraga.firstOrNull(), Modifier.padding(top = 14.dp), transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(200)) }, label = "peraga") { g -> if (g != null) Peraga(g, waktu, Modifier.fillMaxWidth().height(tinggiPeraga).ketuk("Lihat caranya") { arah.buka("gerak:$nama") }, tempo) }
        Isi {
            Judul(if (p.selesai) "Selesai" else if (langkah.istirahat) "Istirahat" else nama.replace(Regex("\\s*\\(.*\\)"), ""), Modifier.padding(top = 16.dp), 26, 1)
            Redup(if (p.selesai) (if (sudah) "sudah dicentang" else "ada yang dilewati, jadi belum dicentang") else if (langkah.istirahat) langkah.ket.replaceFirstChar { it.lowercase() } else listOf(Regex("set (\\d+)/(\\d+)").find(langkah.judul)?.let { "set ${it.groupValues[1]} dari ${it.groupValues[2]}" } ?: Regex("(\\d+)/(\\d+)$").find(langkah.judul)?.let { "${it.groupValues[1]} dari ${it.groupValues[2]}" } ?: "", langkah.ket.substringBefore(" · tempo").replace(Regex("^(\\d+( sampai \\d+)?)(?= · )"), "$1 kali").replace(" · ", ", ").replace(Regex("\\s*\\(.*?\\)"), "")).filter { it.isNotEmpty() }.joinToString(", "), Modifier.padding(top = 3.dp), miring = true, baris = 2)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween, Alignment.Bottom) { Angka(waktu(p.tampil), ukuran = 84); val g = peraga.firstOrNull(); if (g != null && tempo != null && !langkah.istirahat && !p.selesai) Tempo(g, tempo, waktu, Modifier.width(136.dp).padding(bottom = 15.dp)) }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                TombolBulat(Ikon.Mundur, "Mundur", aktif = p.ke > 0) { v.getar(); p.pindah(-1) }; TombolBulat(if (p.jalan) Ikon.Jeda else if (p.selesai) Ikon.Segar else Ikon.Main, if (p.jalan) "Jeda" else if (p.selesai) "Ulangi" else if (p.sudahMulai) "Lanjut" else "Mulai", ukuran = 78.dp, utama = true) { v.getar(true); p.mulaiJeda() }; TombolBulat(Ikon.Maju, "Lewati", aktif = !p.selesai) { v.getar(); p.pindah(1) } }
            Row(Modifier.fillMaxWidth().heightIn(min = 20.dp), Arrangement.SpaceBetween) { if (p.sudahMulai) TombolTeks("Dari awal") { p.ulang() }; if (p.selesai && !sudah) TombolTeks("Tetap centang", warna = w.tinta) { v.getar(true); c.aturGerak(true) } }
            Minggu(m); p.daftar.ringkas().forEachIndexed { i, (n, takar) -> if (i > 0) Garis(); BarisGerakan(n, takar) }
            Garis(); Row(Modifier.padding(vertical = 18.dp), Arrangement.spacedBy(14.dp)) { Icon(Ikon.Awas, null, Modifier.size(22.dp), tint = w.lampu); Teks("Berhenti kalau dada sakit, sesak, atau pusing.", warna = w.lampu) }; Garis(); Baris(Ikon.Buku, "Semua latihan ${h.fase.nama.lowercase()}") { arah.buka("latihan") }; Celah(28.dp)
        }
    }
}
/** "tempo 3-1-1" menjadi tiga angka detik. */
fun bacaTempo(t: String): List<Float>? = Regex("(\\d)-(\\d)-(\\d)").find(t)?.groupValues?.drop(1)?.map { it.toFloat() }
@Composable
fun BarisGerakan(nama: String, takar: String, ket: String = "") { val arah = LokalArah.current; val g = remember(nama) { Peragawan.cari(nama).firstOrNull() }
    Row(Modifier.fillMaxWidth().ketuk("Lihat caranya") { arah.buka("gerak:$nama") }.heightIn(min = 74.dp).padding(vertical = 9.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Box(Modifier.size(64.dp, 54.dp).clip(RoundedCornerShape(12.dp)).background(LokalWarna.current.b1)) { if (g != null) PeragaKecil(g, Modifier.fillMaxSize()) }
        Column(Modifier.weight(1f)) { Teks(nama.replace(Regex("\\s*\\(.*\\)"), "").removePrefix("Superset: ").replaceFirstChar { it.uppercase() }, baris = 2); if (ket.isNotEmpty()) Redup(ket, ukuran = 14, miring = true) }; Teks(takar, tebal = true) } }
/** Petunjuk tempo yang berjalan serempak dengan peraganya. */
@Composable
private fun Tempo(g: Peragaan, tempo: List<Float>, waktu: LongState, modifier: Modifier) { val w = LokalWarna.current
    Column(modifier.clearAndSetSemantics { contentDescription = "Tempo " + g.fasa.zip(tempo).joinToString(", ") { "${it.first} ${it.second.toInt()} detik" } }) { Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { g.fasa.filter { it.isNotEmpty() }.forEach { TeksTetap(it, 13, false, w.redup) } }
        Canvas(Modifier.fillMaxWidth().padding(top = 7.dp).height(6.dp)) { val (_, ke, u) = g.pada(waktu.longValue / 1e9f, tempo); val sela = 3.dp.toPx(); val jumlah = tempo.sum(); val l = size.width - sela * 2; var x = 0f; val r = CornerRadius(3.dp.toPx())
            tempo.take(3).forEachIndexed { i, t -> val b = l * t / jumlah; drawRoundRect(w.b2, Offset(x, 0f), Size(b, size.height), r); val isi = if (i < ke) 1f else if (i == ke) u else 0f; if (isi > .02f) drawRoundRect(w.kuning, Offset(x, 0f), Size(b * isi, size.height), r); x += b + sela } } } }
@Composable
private fun Minggu(m: Milik) { val h = m.hitung; val c = m.catatan; val w = LokalWarna.current; val senin = hariIni().minusDays(hariIni().dayOfWeek.value - 1L)
    Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 14.dp), Arrangement.spacedBy(6.dp)) { for (i in 0..6) { val t = senin.plusDays(i.toLong()); val nama = h.namaLatihan(i); val kini = t == hariIni(); val beres = c.log(t).gerak
        Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (beres) w.isi else if (kini) w.b2 else Color.Transparent).padding(vertical = 9.dp).clearAndSetSemantics { contentDescription = "${t.hari}: $nama" + (if (kini) ", hari ini" else "") + if (beres) ", selesai" else "" }, Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally) { val warna = if (beres) w.latar else if (kini) w.tinta else w.redup; Teks(t.hari.take(3), ukuran = 12, warna = warna)
            val huruf = Regex("([A-Z])$").find(nama)?.value; if (huruf != null) Angka(huruf, ukuran = 22, warna = warna) else Box(Modifier.height(22.dp), Alignment.Center) { Icon(Ikon.Tangga, null, Modifier.size(20.dp), tint = warna) } } } } }

@Composable
fun HalamanGerakan(m: Milik, nama: String) { val semua = remember(nama) { Peragawan.cari(nama) }; val w = LokalWarna.current; var ke by rememberSaveable { mutableIntStateOf(0) }; val g = semua.getOrNull(ke); val x = m.program.latihan.getValue(m.hitung.fase.nama).let { it.a + it.b }.find { it.nama == nama || it.nama.startsWith(nama) }; val tempo = x?.let { bacaTempo(it.tempo) }
    if (g == null) { Isi { Judul(nama, ukuran = 31); Redup("Belum ada peragaan untuk gerakan ini.", Modifier.padding(top = 10.dp)) }; return }
    val waktu = jamPeraga(g.id)
    Isi { Judul(if (semua.size > 1) g.nama else nama.replace(Regex("\\s*\\(.*\\)"), ""), ukuran = 31); Redup("melatih " + g.otot.joinToString(" dan "), Modifier.padding(top = 4.dp), miring = true); if (semua.size > 1) Pilihan(semua.mapIndexed { i, s -> i to s.nama }, ke, Modifier.padding(top = 14.dp)) { ke = it } }
    Peraga(g, waktu, Modifier.fillMaxWidth().padding(top = 16.dp).height(300.dp), tempo)
    Isi {
        if (x != null) Row(Modifier.fillMaxWidth().padding(top = 20.dp), Arrangement.spacedBy(8.dp), Alignment.Bottom) { AngkaKecil(x.set.replace(Regex("\\s*\\(.*\\)"), "").replace(" x ", " × ").substringBefore(" / "), if (" / " in x.set) "per " + x.set.substringAfter(" / ").substringBefore(" (") else "takaran", Modifier.weight(1f)); AngkaKecil(x.istirahat.replace(" dtk", ""), "detik istirahat", Modifier.weight(1f)); if (tempo != null) Tempo(g, tempo, waktu, Modifier.weight(1.25f).padding(bottom = 5.dp)) }
        KepalaBagian("Caranya", modifier = Modifier.padding(top = 26.dp, bottom = 6.dp)); g.cara.forEachIndexed { i, t -> if (i > 0) Garis(); Row(Modifier.padding(vertical = 13.dp), Arrangement.spacedBy(16.dp)) { Angka("${i + 1}", Modifier.width(20.dp).padding(top = 1.dp), 21, w.isi); Teks(t, Modifier.weight(1f)) } }
        Garis(); Row(Modifier.padding(vertical = 16.dp), Arrangement.spacedBy(14.dp)) { Icon(Ikon.Awas, null, Modifier.size(22.dp), tint = w.kuning); Teks(g.jaga, Modifier.weight(1f)) }; if (x != null) { Garis(); Redup("Alat: ${x.alat.lowercase()}", Modifier.padding(vertical = 14.dp)) }
    } }
@Composable
fun HalamanLatihan(m: Milik) = Isi { val p = m.program; val x = p.latihan.getValue(m.hitung.fase.nama); var paket by rememberSaveable { mutableStateOf("A") }
    Pilihan(listOf("A" to "Kekuatan A", "B" to "Kekuatan B", "lain" to "Lainnya"), paket, Modifier.padding(bottom = 10.dp)) { paket = it }
    AnimatedContent(paket, transitionSpec = { fadeIn(tween(200, 60)) togetherWith fadeOut(tween(90)) }, label = "paket") { k -> Column { if (k == "lain") { BarisGerakan("Stepper", ""); Garis(); BarisGerakan("Skipping", ""); (listOf("Aturan stepper" to x.stepper, "Naik level" to x.progres) + p.gerak).forEach { (a, b) -> Garis(); BarisPoin(Poin(a, b)) }; Garis(); BarisPoin(Poin("Kapan harus berhenti", p.berhenti.joinToString("\n\n")), warna = LokalWarna.current.lampu) }
        else (if (k == "A") x.a else x.b).forEachIndexed { i, g -> if (i > 0) Garis(); BarisGerakan(g.nama, g.set.replace(Regex("\\s*\\(.*\\)"), "").replace(" x ", " × ").replace(" sampai ", "–"), "istirahat ${g.istirahat}") } } } }
