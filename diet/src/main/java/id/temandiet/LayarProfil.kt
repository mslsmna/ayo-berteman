package id.temandiet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Isian yang belum disimpan ikut bertahan waktu layarnya diputar atau aplikasinya ditinggal sebentar. */
val SimpananFormulir = listSaver<Formulir, String>({ it.simpan() }) { Formulir.buka(it) ?: Formulir() }
@Composable
private fun hurufBesar() = LocalDensity.current.fontScale > 1.1f

/* ---- profil ---- */
/** Kenapa jatahnya tanpa target turun. */
fun kataTahan(t: Tahan) = when (t) {
    Tahan.HAMIL -> "Tanpa target turun, karena lagi hamil atau menyusui. Kebutuhan tambahannya tanyakan ke bidan atau dokter."
    Tahan.ANAK -> "Tanpa target turun, karena umurnya di bawah 18 tahun."
    Tahan.KURUS -> "Tanpa target turun, karena beratnya sudah di bawah batas sehat buat tinggi ini."
    Tahan.SAMPAI -> "Beratnya sudah sampai target, jadi jatahnya buat menjaga berat."
}

/** Tinggi, berat, umur, gender, dan yang nggak dimakan. Dipakai waktu pertama buka dan di halaman Profil. */
@Composable
fun IsianProfil(f: Formulir, ubah: (Formulir) -> Unit) { val w = LokalWarna.current; val v = LocalView.current
    Kartu { val sela = Arrangement.spacedBy(12.dp); val salah = f.kolomSalah
        Row(horizontalArrangement = sela, verticalAlignment = Alignment.Bottom) { Isian("Tinggi (cm)", f.tinggi, { ubah(f.copy(tinggi = it.take(6))) }, Modifier.weight(1f), jenis = KeyboardType.Decimal, salah = salah == "tinggi"); Isian("Berat (kg)", f.berat, { ubah(f.copy(berat = it.take(6))) }, Modifier.weight(1f), jenis = KeyboardType.Decimal, salah = salah == "berat") }
        Row(Modifier.padding(top = 14.dp), sela, Alignment.Bottom) { Isian("Umur", f.umur, { ubah(f.copy(umur = it.take(3))) }, Modifier.weight(1f), jenis = KeyboardType.Number, salah = salah == "umur"); Isian("Target (kg)", f.target, { ubah(f.copy(target = it.take(6))) }, Modifier.weight(1f), contoh = "boleh kosong", jenis = KeyboardType.Decimal, salah = salah == "target") }
        AnimatedVisibility(f.salah != null) { Teks(f.salah.orEmpty(), Modifier.padding(top = 10.dp).semantics { liveRegion = LiveRegionMode.Polite }, 15, warna = w.lampu) }
        Pilihan(listOf<Pair<Boolean?, String>>(false to "Perempuan", true to "Laki-laki"), f.laki, Modifier.padding(top = 16.dp)) { ubah(f.copy(laki = it)) }
        AnimatedVisibility(f.laki == false) { Row(Modifier.fillMaxWidth().padding(top = 8.dp).ketuk(peran = Role.Checkbox) { v.getar(!f.hamil); ubah(f.copy(hamil = !f.hamil)) }.semantics(mergeDescendants = true) { toggleableState = if (f.hamil) ToggleableState.On else ToggleableState.Off }.heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) { Teks("Lagi hamil atau menyusui", Modifier.weight(1f)); Centangan(f.hamil) } } }
    Label("Nggak dimakan", Modifier.padding(start = 4.dp, top = 22.dp, bottom = 8.dp)); PilihNggak(f, ubah) }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PilihNggak(f: Formulir, ubah: (Formulir) -> Unit) { var tulis by rememberSaveable { mutableStateOf(false) }; var teks by rememberSaveable { mutableStateOf("") }; fun tambah() { ubah(f.tulis(teks)); teks = ""; tulis = false }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { (Formulir.PILIHAN + f.nggak.filter { it !in Formulir.PILIHAN }).forEach { t -> Keping(t, t in f.nggak) { ubah(f.pilih(t)) } }; Keping("Tulis lain", false, Ikon.Tambah) { tulis = !tulis } }
    AnimatedVisibility(tulis) { Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(10.dp), Alignment.Bottom) { Isian("Bahan lain", teks, { teks = it.replace("|", "").take(30) }, Modifier.weight(1f), "misalnya kol", selesai = ::tambah); Tombol("Tambah", aktif = teks.isNotBlank()) { tambah() } } } }
/** Pilihan kecil yang bisa nyala dan mati, bentuknya sama dengan pilihan jenis di Resep. */
@Composable
private fun Keping(t: String, ya: Boolean, ikon: ImageVector? = null, tunggal: Boolean = false, tekan: () -> Unit) { val w = LokalWarna.current; val v = LocalView.current
    Row(Modifier.ketuk(peran = if (tunggal) Role.Tab else if (ikon == null) Role.Checkbox else Role.Button) { v.getar(); tekan() }.semantics { if (tunggal) selected = ya else if (ikon == null) toggleableState = if (ya) ToggleableState.On else ToggleableState.Off }.clip(RoundedCornerShape(24.dp)).background(if (ya) w.isi else w.kartu).heightIn(min = 48.dp).padding(horizontal = 17.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        if (ikon != null) Icon(ikon, null, Modifier.size(18.dp), tint = w.tinta); TeksTetap(t, 15, ya, if (ya) w.diAtasIsi else w.tinta) } }

@Composable
private fun AngkaKet(angka: String, ket: String, m: Modifier, lama: String = "", ukuran: Int = 26) = Column(m.semantics(mergeDescendants = true) { }) { Angka(angka, ukuran = ukuran); Redup(ket, Modifier.padding(top = 2.dp), 13); if (lama.isNotEmpty()) Teks("tadinya $lama", Modifier.padding(top = 2.dp), 13, warna = LokalWarna.current.lampu) }
/** Kalori, protein, dan laju turunnya. `lama` ditulis di bawah angka yang berubah. */
@Composable
fun KartuJatah(j: Jatah?, badan: Badan?, lama: Jatah? = null, modifier: Modifier = Modifier, bawah: @Composable ColumnScope.() -> Unit = {}) = Kartu(modifier) { Label("Jatah sehari")
    if (j == null) Redup("Isi tinggi, berat, umur, dan gender dulu.", Modifier.padding(top = 8.dp)) else {
        Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(10.dp)) { AngkaKet(ribuan(j.kkal), "kkal", Modifier.weight(1.1f), lama?.takeIf { it.kkal != j.kkal }?.let { ribuan(it.kkal) }.orEmpty()); AngkaKet("${j.protein} g", "protein", Modifier.weight(1f), lama?.takeIf { it.protein != j.protein }?.let { "${it.protein} g" }.orEmpty())
            if (j.tahan == null && j.turun >= .05) AngkaKet("±${koma(j.turun)} kg", "turun seminggu", Modifier.weight(1.25f)) else AngkaKet("tetap", "beratnya", Modifier.weight(1.25f)) }
        if (j.tahan != null) Teks(kataTahan(j.tahan), Modifier.padding(top = 12.dp), 14); if (badan != null) Redup("IMT ${koma(badan.imt)}, ${artiImt(badan.imt)}.", Modifier.padding(top = if (j.tahan != null) 6.dp else 12.dp), 14) }
    bawah() }

/** Profil yang bisa diubah. Tidak ada yang tersimpan sebelum ringkasannya dilihat. */
@Composable
fun HalamanProfil(m: Milik) = Isi { val c = m.catatan; val h = m.hitung; val arah = LokalArah.current; val kini = c.profilKini
    var f by rememberSaveable(m.batal, stateSaver = SimpananFormulir) { mutableStateOf(Formulir.dari(kini)) }; val sama = f.sama(kini); val besok = hariIni().plusDays(1); val calon = f.setelan(hariIni())
    val berlaku = remember(c.versi) { h.selaras.jatah(besok) ?: h.fase.let { Jatah(it.kkal, it.protein, it.laju, null) } }; val baru = remember(f, c.versi) { if (sama) berlaku else calon?.let { h.coba(c.keadaan.dengan(it)).jatah(besok) } }
    IsianProfil(f) { f = it }
    KartuJatah(baru, calon?.badan, berlaku, Modifier.padding(top = 22.dp)) {
        if (!sama) Tombol("Lihat yang berubah", Modifier.fillMaxWidth().padding(top = 18.dp), utama = true, aktif = calon != null) { arah.buka("berubah:" + f.simpan().joinToString("|")) }
        else Redup(if (c.setelan.lastOrNull()?.tanggal == hariIni()) "Sudah tersimpan. Takaran barunya mulai besok." else "Ubah isiannya buat melihat jatah barunya.", Modifier.padding(top = 12.dp), 14) }
    Kartu(Modifier.padding(top = 12.dp), 16.dp) { BarisKet(Ikon.Keranjang, "Budget belanja", tulisBudget(h)) { arah.buka("budget") } }
    Redup("Angka kalorinya perkiraan. Kalau punya penyakit atau ragu, tanya dulu ke dokter atau puskesmas.", Modifier.padding(start = 4.dp, top = 14.dp, end = 4.dp), 14) }
/** Budget yang berlaku buat belanja berikutnya. */
fun tulisBudget(h: Hitung) = h.budget(h.selaras.pilihanBulan().first()).let { if (it > 0) "${rupiah(it)} sebulan" else "belum diisi" }
@Composable
fun BarisKet(ikon: ImageVector, teks: String, ket: String, tekan: () -> Unit) { val w = LokalWarna.current
    Row(Modifier.fillMaxWidth().ketuk(tekan = tekan).heightIn(min = 58.dp).padding(vertical = 8.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Icon(ikon, null, Modifier.size(23.dp), tint = w.redup); Column(Modifier.weight(1f)) { Teks(teks); if (ket.isNotEmpty()) Redup(ket, ukuran = 14) }; Icon(Ikon.Kanan, null, Modifier.size(18.dp), tint = w.redup) } }

/** Angka sekarang dan sesudahnya, lalu kapan tiap bagian mulai. Baru tersimpan sesudah tombolnya ditekan. */
@Composable
fun HalamanBerubah(m: Milik, isi: String) = Isi { val c = m.catatan; val h = m.hitung; val arah = LokalArah.current; val v = LocalView.current; val w = LokalWarna.current; val calon = remember(isi) { Formulir.buka(isi.split("|"))?.setelan(hariIni()) } ?: return@Isi
    val beda by produceState<List<Beda>?>(null, isi) { val lama = h.coba(c.keadaan); val baru = h.coba(c.keadaan.dengan(calon)); value = withContext(Dispatchers.Default) { bandingkan(lama, baru) } }
    Kartu { BarisBeda("", "Sekarang", "Jadi", kepala = true); beda?.forEach { Garis(); BarisBeda(it.nama, it.lama, it.baru, it.ket) } ?: Redup("Menghitung...", Modifier.padding(vertical = 14.dp)) }
    Label("Mulai kapan", Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp)); val b = remember { berlaku(hariIni(), h.selaras.mulai(0)) }; fun hari(t: LocalDate) = "${t.hari} ${t.dayOfMonth} ${t.bulan}"
    Kartu(dalam = 14.dp) { listOf("Besok, ${hari(b.karbo)}" to "Karbo dan snack pakai takaran baru, supaya kalorinya langsung ikut.", (if (b.belanja == hariIni()) "Hari ini" else hari(b.belanja)) to "Daftar belanja ikut angka baru. Yang sudah dibeli bulan ini tetap dipakai.", hari(b.lauk) to "Lauk pakai porsi baru. Sebelum itu lauknya masih yang ada di plastik.").forEachIndexed { i, (t, k) ->
        Row(Modifier.fillMaxWidth().drawBehind { val x = 12.dp.toPx(); if (i < 2) drawLine(w.b3, Offset(x, 36.dp.toPx()), Offset(x, size.height + 14.dp.toPx()), 1.5.dp.toPx()) }.padding(vertical = 12.dp), Arrangement.spacedBy(16.dp)) { Box(Modifier.padding(top = 1.dp).size(24.dp).background(w.kartu, CircleShape), Alignment.Center) { Box(Modifier.size(17.dp).background(w.b1, CircleShape).border(1.8.dp, if (i == 0) w.lampu else w.b5, CircleShape)) }
            Column(Modifier.weight(1f)) { Teks(t, tebal = true); Redup(k, Modifier.padding(top = 2.dp), 14) } } } }
    Tombol("Simpan", Modifier.fillMaxWidth().padding(top = 18.dp), utama = true) { v.getar(true); c.simpanProfil(calon); m.lepasIsian(); arah.kembali() }
    Box(Modifier.fillMaxWidth(), Alignment.Center) { TombolTeks("Batal") { m.lepasIsian(); arah.kembali() } } }
@Composable
private fun BarisBeda(nama: String, lama: String, baru: String, ket: String = "", kepala: Boolean = false) = Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }) { val besar = hurufBesar(); val tumpuk = !kepala && besar; val w = LokalWarna.current
    if (tumpuk) Column(Modifier.padding(top = 10.dp)) { Teks(nama, ukuran = 15); if (ket.isNotEmpty()) Redup(ket, ukuran = 13) }
    Row(Modifier.fillMaxWidth().heightIn(min = if (tumpuk) 28.dp else if (kepala) 32.dp else 48.dp).padding(vertical = 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { val l = if (besar) 92.dp else 84.dp; val u = if (kepala || besar) 13 else 15
        Column(Modifier.weight(1f)) { if (!tumpuk) { Teks(nama, ukuran = 15); if (ket.isNotEmpty()) Redup(ket, ukuran = 13) } }
        Teks(lama, Modifier.width(l), u, tebal = kepala, warna = w.redup, rata = TextAlign.End, baris = 1); Teks(baru, Modifier.width(l), u, tebal = true, warna = if (kepala) w.redup else w.tinta, rata = TextAlign.End, baris = 1) } }

/* ---- budget ---- */
private const val BUDGET_MIN = 100_000
/** Budget sebulan belanja dan yang kebeli darinya. Angkanya tersimpan sendiri sesudah berhenti mengetik. */
@Composable
fun HalamanBudget(m: Milik) = Isi { val c = m.catatan; val h = m.hitung; val w = LokalWarna.current; val pilihan = h.selaras.pilihanBulan(); var b by rememberSaveable { mutableIntStateOf(pilihan.first()) }; if (b !in pilihan) b = pilihan.first(); val awal = h.selaras.mulai(b); fun tgl(t: LocalDate) = "${t.dayOfMonth} ${t.bulan}"
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { pilihan.forEach { i -> Keping(tgl(h.selaras.mulai(i)), i == b, tunggal = true) { b = i } } }
    Redup("Buat belanja ${tgl(awal)} sampai ${tgl(awal.plusDays(27))}, dan bulan sesudahnya sampai kamu ganti." + if (b == pilihan.first() && h.selaras.mulai(0) < hariIni()) " Bulan yang lagi jalan nggak ikut berubah." else "", Modifier.padding(top = 10.dp, bottom = 14.dp), 14)
    key(b) { IsiBudget(m, b, awal) } }
@Composable
private fun IsiBudget(m: Milik, b: Int, awal: LocalDate) { val c = m.catatan; val h = m.hitung; val w = LokalWarna.current; val v = LocalView.current; val pengatur = androidx.compose.ui.platform.LocalFocusManager.current; val tersimpan = h.selaras.budget(b); var teks by rememberSaveable { mutableStateOf(h.budget(b).takeIf { it > 0 }?.let { ribuan(it) }.orEmpty()) }; var diketik by rememberSaveable { mutableStateOf(false) }
    val angka = bulat(teks) ?: 0; val bisa = diketik && (angka >= BUDGET_MIN || teks.isBlank()); fun simpan(x: Int) { c.aturBudget(awal, x); diketik = false }
    LaunchedEffect(teks, diketik) { if (bisa) { delay(900); simpan(angka) } }; val tunda = rememberUpdatedState { if (bisa) c.aturBudget(awal, angka) }; DisposableEffect(Unit) { onDispose { tunda.value() } }
    // Yang dihitung angka yang lagi diketik, jadi hasilnya kelihatan sebelum tersimpan.
    val dipakai = if (diketik) angka.takeIf { it >= BUDGET_MIN } ?: 0 else tersimpan
    val hasil by produceState<Pair<Int, Bulan>?>(null, dipakai, c.versi) { if (diketik) delay(300); val s = h.coba(c.keadaan.dengan(awal, dipakai)); value = withContext(Dispatchers.Default) { dipakai to s.bulan(b) } }
    val x = hasil?.second; val y = x?.hasil; val kurang = y != null && !y.cukup; val belanja = if (kurang) y!!.terendah else x?.nilai?.biaya; val batas = if (dipakai > 0) dipakai else angka; val lewat = belanja != null && !kurang && batas in 1 until belanja
    Kartu { Isian("Budget sebulan (Rp)", teks, { t -> val n = t.filter { it.isDigit() }.take(8); teks = n; diketik = true }, Modifier.fillMaxWidth(), "misalnya 1.500.000", KeyboardType.Number, selesai = { bulat(teks)?.let { teks = ribuan(it) }; pengatur.clearFocus() }, salah = kurang)
        if (belanja != null) Row(Modifier.padding(top = 16.dp), Arrangement.spacedBy(12.dp)) { listOfNotNull(Triple(rupiah(belanja), if (kurang) "terendah yang aman" else "perkiraan belanja", w.tinta), if (batas <= 0) null else if (batas < belanja) Triple(rupiah(belanja - batas), "kurangnya", w.lampu) else Triple(rupiah(batas - belanja), "sisa", w.tinta)).forEach { (a, k, warna) -> Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }) { Angka(a, ukuran = 21, warna = warna); Redup(k, Modifier.padding(top = 2.dp), 13) } } }
        if (belanja != null && batas > 0) Batang(belanja / batas.toFloat(), Modifier.padding(top = 14.dp, bottom = 4.dp), if (batas < belanja) w.lampu else w.isi) }
    if (x == null) { Redup("Menghitung...", Modifier.padding(start = 4.dp, top = 16.dp)); return }
    if (kurang) Kabar("${rupiah(batas)} belum cukup", "Lauknya sudah diganti yang murah${if (x.rencana.murah > 0) " dan karbonya jadi singkong" else ""}. Kalau dipotong lagi, makannya kurang dari batas aman.", Ikon.Awas, "Pakai ${rupiah(y!!.terendah)}") { v.getar(true); pengatur.clearFocus(); simpan(y.terendah); teks = ribuan(y.terendah) }
    else if (lewat) Kabar("Lewat ${rupiah(belanja!! - batas)} dari budget", "Lauknya bisa diganti yang lebih murah. Protein dan kalorinya tetap dijaga.", Ikon.Awas, "Sesuaikan lauknya") { v.getar(true); simpan(batas) }
    else if (y != null && (y.ringkas.isNotEmpty() || x.rencana.murah > 0)) { val n = y.ringkas.size; Kabar(if (n > 0) "$n masakan diganti supaya muat" else "Karbonya diganti supaya muat", (if (x.rencana.murah > 0) "Sebagian karbonya juga jadi singkong. " else "") + "Tanpa diganti, belanjanya ${rupiah(x.nilaiAwal.biaya)}.", Ikon.Tukar); KartuGanti(m.program, y.ringkas) }
    KartuKebeli(m, b, x, if (kurang) "Kalau pakai ${rupiah(y!!.terendah)}" else if (lewat) "Menu yang sekarang" else "Yang kebeli")
    Redup("Harganya masih perkiraan. Kalau kamu ubah harganya di daftar belanja, angka di sini ikut.", Modifier.padding(start = 4.dp, top = 14.dp, end = 4.dp), 14) }

@Composable
private fun KartuKebeli(m: Milik, b: Int, x: Bulan, judul: String) = Kartu(Modifier.padding(top = 12.dp)) { val p = m.program; val macam = x.rencana.lauk.distinct(); val j = m.hitung.selaras.jatahBelanja(b); val f = m.hitung.fase; Label(judul); Judul("${macam.size} macam lauk", Modifier.padding(top = 6.dp), 20)
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(8.dp)) { macam.map { p.lauk[it].judul }.distinctBy { kunciGambar(it).let { g -> if (g == "tuna" || g == "cakalang") "ikan" else g } }.take(if (hurufBesar()) 4 else 5).forEach { Hidangan(it, 48.dp) } }
    Row(Modifier.padding(top = 16.dp), Arrangement.spacedBy(12.dp)) { listOf("${Math.round(x.nilai.protein)} g" to "protein sehari, target ${j?.protein ?: f.protein}\u00a0g", ribuan(Math.round(x.nilai.kkal / 10).toInt() * 10) to "kkal sehari, target ${ribuan(j?.kkal ?: f.kkal)}").forEach { (a, k) -> AngkaKet(a, k, Modifier.weight(1f), ukuran = 21) } } }
/** Masakan yang ditukar supaya budgetnya muat, dengan hematnya. */
@Composable
private fun KartuGanti(p: Program, isi: List<Gantian>) { val w = LokalWarna.current; val besar = hurufBesar(); var semua by rememberSaveable { mutableStateOf(false) }; val urut = isi.sortedByDescending { it.hemat }
    Row(Modifier.padding(start = 4.dp, end = 4.dp, top = 24.dp, bottom = 8.dp)) { Label("Lauk pengganti", Modifier.weight(1f)); Redup("hemat", ukuran = 13) }
    Kartu(dalam = 14.dp) { (if (semua) urut else urut.take(5)).forEachIndexed { i, g -> val jadi = kalimat(p.lauk[g.jadi].judul); if (i > 0) Garis()
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Hidangan(jadi, 48.dp); Column(Modifier.weight(1f)) { Teks(jadi, ukuran = 15, tebal = true, baris = 3); Redup("menggantikan ${kalimat(p.lauk[g.dari].judul).lowercase()}", ukuran = 14, baris = 3); if (besar) Teks(rupiah(g.hemat), Modifier.padding(top = 2.dp), 15, tebal = true, warna = w.isi) }; if (!besar) Teks(rupiah(g.hemat), ukuran = 15, tebal = true, warna = w.isi) } }
        if (!semua && urut.size > 5) { Garis(); TombolTeks("Lihat ${urut.size - 5} lagi", warna = w.tinta) { semua = true } } } }
/** Pemberitahuan berwarna, sama dengan "menu menyesuaikan" di Belanja. */
@Composable
fun Kabar(judul: String, isi: String, ikon: ImageVector, tombol: String = "", tekan: () -> Unit = {}) { val w = LokalWarna.current
    Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(w.lampuLembut).padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Icon(ikon, null, Modifier.padding(top = 1.dp).size(21.dp), tint = w.lampu); Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) { Teks(judul, tebal = true, warna = w.lampu); Teks(isi, Modifier.padding(top = 4.dp), 15) } }
        if (tombol.isNotEmpty()) Tombol(tombol, Modifier.fillMaxWidth().padding(top = 14.dp), utama = true, tekan = tekan) } }
