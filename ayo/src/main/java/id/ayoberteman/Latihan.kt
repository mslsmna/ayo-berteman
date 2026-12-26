package id.ayoberteman

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.ScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay

private const val PUJIAN = "Bagus sekali! Itu cara yang ramah."
private const val UCAPKAN = "Sekarang coba ucapkan keras-keras."
private const val SERU = "Haha, seru! Coba kasih ke orang di rumah."
private const val BERANI = "Hebat, kamu berani!"

@Composable
fun LayarLatihan(l: Layar.Latihan, terjeda: Boolean, lagi: (String, List<Babak>) -> Unit, keluar: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; val k = LokalKemajuan.current
    val bintang = { if (!l.bebas) k.tambahBintang() }
    var ke by remember(l) { mutableIntStateOf(0) }
    fun lanjut() { s.nada(Suara.KETUK); s.diam(); if (ke + 1 >= l.babak.size) keluar() else ke++ }
    Column(Modifier.fillMaxSize()) {
        Bilah(l.judul, keluar) {
            if (LokalUkuran.current != Ukuran.HP && l.babak.size > 1) Canvas(Modifier.width(430.dp).height(30.dp)) {
                val r = 9.dp.toPx(); val jarak = (size.width - 4 * r) / (l.babak.size - 1); val y = size.height / 2
                drawLine(w.garis, Offset(2 * r, y), Offset(size.width - 2 * r, y), 6.dp.toPx())
                drawLine(Warna.Kuning, Offset(2 * r, y), Offset(2 * r + jarak * ke, y), 6.dp.toPx())
                l.babak.indices.forEach { i -> drawCircle(if (i < ke) Warna.Kuning else if (i == ke) Warna.Merah else w.garis, if (i == ke) 15.dp.toPx() else r, Offset(2 * r + jarak * i, y)) }
            }
            Bintang()
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            key(l, ke) {
                when (val b = l.babak[ke]) {
                    is Babak.TanyaMisi -> TanyaMisi(b.hari, bintang, ::lanjut)
                    Babak.Pembuka -> Pembuka(l.hari, ::lanjut)
                    is Babak.Bercerita -> Bercerita(b.adegan, bintang, ::lanjut)
                    is Babak.Ulang -> DenganPembuka(b.adegan[0].cerita.tempat, "Ingat lagi, yuk", "Ada ${b.adegan.size} cerita dari latihan sebelumnya.", "Mulai", "Ingat lagi, yuk.") { Bercerita(b.adegan, bintang, ::lanjut) }
                    is Babak.Tantangan -> DenganPembuka(Isi.minggu[l.hari / 5].tempat, "Tantangan minggu ini", "Tiga cerita dari minggu ini. Kamu pasti bisa!", "Mulai tantangan", "Tantangan minggu ini. Tiga cerita dari minggu ini. Kamu pasti bisa!") { Bercerita(b.adegan, bintang, ::lanjut) }
                    is Babak.Tebak -> Tebak(b.n, bintang, ::lanjut)
                    is Babak.Ramah -> Ramah(b.ucapan, bintang, ::lanjut)
                    is Babak.Susun -> Susun(b.kalimat, bintang, ::lanjut)
                    is Babak.Napas -> Napas(b.n, terjeda, ::lanjut)
                    Babak.Bareng -> Bareng(Isi.minggu[l.hari / 5].peran, bintang, ::lanjut)
                    is Babak.Gerak -> MainGerak(b.gerakan, bintang, ::lanjut)
                    is Babak.Balon -> MainBalon(b.rasa, bintang, ::lanjut)
                    is Babak.Kartu -> MainKartu(b.pasang, bintang, ::lanjut)
                    is Babak.Bayangan -> MainBayangan(b.orang, bintang, ::lanjut)
                    is Babak.Giliran -> MainGiliran(b.teman, bintang, ::lanjut)
                    is Babak.Bantu -> MainBantu(b.isi, bintang, ::lanjut)
                    is Babak.Tebakan -> MainTebakan(b.hewan, bintang, ::lanjut)
                    is Babak.Faktakah -> MainFakta(b.isi, bintang, ::lanjut)
                    is Babak.Berhitung -> MainHitung(b.banyak, bintang, ::lanjut)
                    is Babak.Video -> MainVideo(b.klip, terjeda, bintang, ::lanjut)
                    Babak.Balapan -> MainBalapan(bintang, ::lanjut)
                    is Babak.Kejutan -> BukaKejutan(b.hari, ::lanjut)
                    Babak.Hadiah -> Hadiah(l.hari / 5, ::lanjut)
                    Babak.Menggambar -> Menggambar(::lanjut)
                    is Babak.Pamit -> Pamit(b.tamu, keluar)
                    is Babak.Mukbang -> MainMukbang(b.gambar, terjeda, ::lanjut)
                    Babak.Konser -> MainKonser(terjeda, ::lanjut)
                    Babak.Jualan -> MainJualan(terjeda, ::lanjut)
                    is Babak.Lari -> MainLari(b.berdua, terjeda, ::lanjut)
                    is Babak.Tamat -> Tamat(l.hari, l.babak, lagi, keluar)
                }
            }
        }
    }
}

/* ---------- kerangka: temannya berdiri di tempatnya, isinya di papan putih ---------- */
/** [tokoh] berisi nama gambar "anak_nama" atau "anak_nama_suasana". Tempatnya memenuhi layar, papannya menumpang di atasnya. */
@Composable
fun Buku(tempat: String?, tokoh: String, wajah: Boolean = false, ucapan: Pair<String, String>? = null, naik: Boolean = false, siluet: Boolean = false, tokohGerak: Modifier = Modifier, depan: (@Composable BoxScope.() -> Unit)? = null, halaman: @Composable () -> Unit) {
    val u = LokalUkuran.current; val w = LokalWarna.current; val s = LokalSuara.current; val (_, id, suasana) = "${tokoh}__".split('_', limit = 3).let { Triple(it[0], it[1], it[2].trim('_')) }
    // Kak Lia yang bercerita, jadi mulutnya bergerak tiap ada suara. Teman lain hanya bergerak waktu kalimatnya sendiri.
    val bicara = !siluet && (s.kalimat?.let { x -> if (ucapan == null) id == "lia" else x.startsWith(ucapan.second) } ?: false)
    val panggung: @Composable (Modifier) -> Unit = { m -> Box(m) {
        val skala by animateFloatAsState(if (naik) 1.03f else 1f, label = "tokoh")
        Tokoh(id, suasana, Modifier.align(Alignment.BottomCenter).fillMaxHeight(if (wajah) .9f else if (ucapan != null) (if (u == Ukuran.HP) .6f else .7f) else .82f).scale(skala).then(tokohGerak), bicara, siluet)
        depan?.invoke(this); if (ucapan != null) BalonTeman(ucapan, Modifier.align(Alignment.TopCenter)) } }
    if (u == Ukuran.LEBAR) Box(Modifier.fillMaxSize().background(w.kuningLuas)) {
        if (tempat != null) Tempat(tempat, Modifier.fillMaxSize())
        panggung(Modifier.fillMaxHeight().fillMaxWidth(.44f).clipToBounds())
        Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(.57f).windowInsetsPadding(WindowInsets.navigationBars).padding(end = 28.dp, top = 18.dp, bottom = 18.dp), Alignment.Center) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(w.halaman).verticalScroll(gulirOtomatis()).padding(34.dp, 28.dp), Arrangement.spacedBy(16.dp)) { halaman() } }
    } else Tumpuk(if (u == Ukuran.HP) .43f else .46f, w.kuningLuas, { if (tempat != null) Tempat(tempat, Modifier.fillMaxSize()); panggung(Modifier.fillMaxSize().clipToBounds().padding(bottom = 26.dp)) }) { halaman() }
}
/** Layar tegak: gambarnya di atas, isinya di lembar yang sedikit menumpang di bawahnya. */
@Composable
fun Tumpuk(bagian: Float, latar: Color, gambar: @Composable BoxScope.() -> Unit, isi: @Composable () -> Unit) = BoxWithConstraints(Modifier.fillMaxSize().background(latar)) { val hp = LokalUkuran.current == Ukuran.HP; val atas = maxHeight * bagian
    Box(Modifier.fillMaxWidth().height(atas).clipToBounds(), content = gambar)
    Column(Modifier.padding(top = atas - 26.dp).fillMaxSize().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(LokalWarna.current.halaman).verticalScroll(gulirOtomatis()).windowInsetsPadding(WindowInsets.navigationBars).padding(if (hp) 18.dp else 38.dp, 22.dp), Arrangement.spacedBy(16.dp)) { isi() } }
/** Balon ucapan teman, ekornya menunjuk ke temannya. */
@Composable
fun BalonTeman(ucapan: Pair<String, String>, modifier: Modifier = Modifier) { val hp = LokalUkuran.current == Ukuran.HP; val muncul = remember(ucapan.second) { Animatable(.7f) }; LaunchedEffect(ucapan.second) { muncul.animateTo(1f, spring(dampingRatio = .55f, stiffness = 320f)) }
    Column(modifier.padding(if (hp) 12.dp else 20.dp).widthIn(max = 540.dp).fillMaxWidth().graphicsLayer { transformOrigin = TransformOrigin(.5f, 1.2f); scaleX = muncul.value; scaleY = muncul.value }.drawBehind {
        val x = size.width * .5f; drawPath(Path().apply { moveTo(x - 18.dp.toPx(), size.height - 2f); lineTo(x + 18.dp.toPx(), size.height - 2f); lineTo(x + 4.dp.toPx(), size.height + 24.dp.toPx()); close() }, Color.White)
    }.background(Color.White, RoundedCornerShape(26.dp)).padding(26.dp, if (hp) 8.dp else 12.dp, 26.dp, if (hp) 12.dp else 18.dp)) { Teks(ucapan.first, 18, warna = Color(0xFF46616A)); Teks(ucapan.second, if (hp) 23 else 28, tebal = true, warna = Warna.Gelap) } }
/** Kalau isinya bertambah (hasil jawaban dan tombol lanjut), gulir ke bawah supaya tidak tersembunyi. */
@Composable
fun gulirOtomatis(): ScrollState {
    val g = rememberScrollState(); var awal by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(g.maxValue) { val m = g.maxValue; if (m == Int.MAX_VALUE) return@LaunchedEffect; val a = awal; if (a == null) awal = m else if (m > a) g.animateScrollTo(m) }
    return g
}
@Composable
fun Penuh(warna: Color, bingkai: Boolean = false, isi: @Composable () -> Unit) =
    Box(Modifier.fillMaxSize().background(warna).then(if (bingkai) Modifier.border(if (LokalUkuran.current == Ukuran.HP) 8.dp else 16.dp, Warna.Kayu) else Modifier), Alignment.Center) {
        Column(Modifier.widthIn(max = 960.dp).verticalScroll(gulirOtomatis()).windowInsetsPadding(WindowInsets.navigationBars).padding(28.dp, 24.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) { isi() }
    }
@Composable
fun Hasil(teks: String, tombol: String?, tinta: Color = LokalWarna.current.tinta, tekan: () -> Unit = {}) {
    if (LokalUkuran.current == Ukuran.HP) Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) { Teks(teks, 22, warna = tinta); if (tombol != null) Tombol(tombol, tekan, Modifier.fillMaxWidth(), utama = true) }
    else Row(Modifier.fillMaxWidth().heightIn(min = 76.dp), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) { Teks(teks, 22, Modifier.weight(1f), warna = tinta); if (tombol != null) Tombol(tombol, tekan, utama = true) }
}
/** Ucapkan sekali waktu layarnya muncul. */
@Composable
fun UcapSaatMuncul(kunci: Any?, vararg teks: String) { val s = LokalSuara.current; LaunchedEffect(kunci) { s.ucap(*teks) } }

@Composable
private fun DenganPembuka(tempat: String, judul: String, ket: String, tombol: String, suara: String, sesudah: @Composable () -> Unit) {
    var mulai by remember { mutableStateOf(false) }; val s = LokalSuara.current
    if (mulai) sesudah() else { UcapSaatMuncul(Unit, suara)
        Buku(tempat, Gambar.anak("lia")) { Teks(judul, 40, tebal = true); Teks(ket, 22); Tombol(tombol, { s.nada(Suara.KETUK); mulai = true }, utama = true) } }
}
@Composable
private fun Pembuka(hari: Int, lanjut: () -> Unit) {
    val m = Isi.minggu[hari / 5]; val n = hari / 5 + 1
    UcapSaatMuncul(Unit, "Minggu $n. Minggu ini kita belajar: ${m.skill}.", "Dengar ceritanya baik-baik. Pilih kata yang paling ramah. Ucapkan kalimatnya keras-keras.")
    Buku(m.tempat, Gambar.anak("lia")) {
        Teks("Minggu $n, bareng ${Isi.teman[m.teman]}", 22); Teks(m.skill, 42, tebal = true)
        listOf("speak" to "Dengar ceritanya baik-baik.", "chat" to "Pilih kata yang paling ramah.", "mic" to "Ucapkan kalimatnya keras-keras.").forEach { (i, t) ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(52.dp).background(Warna.Kuning, CircleShape), Alignment.Center) { Ikon(i, 30.dp, Warna.Gelap) }; Teks(t, 24) } }
        Tombol("Ayo mulai", lanjut, utama = true)
    }
}
@Composable
private fun TanyaMisi(hari: Int, bintang: () -> Unit, lanjut: () -> Unit) {
    val k = LokalKemajuan.current; val s = LokalSuara.current; val w = LokalWarna.current; val misi = remember { k.misiKini }; val dirumah = remember { k.anak == 0 }; var pilih by remember { mutableStateOf<String?>(null) }
    UcapSaatMuncul(Unit, if (dirumah) "Kemarin ada misi di rumah." else "Kemarin ada misi di sekolah.", misi, "Gimana, sudah dicoba?")
    val balas = mapOf("tried" to "Hebat! Mencoba itu berani, apa pun hasilnya.", "later" to "Nggak apa-apa. Nanti kita coba lagi, ya.", "hard" to "Wajar kok kalau masih susah. Coba latihan dulu sama orang di rumah.")
    Buku("kelas", Gambar.anak("lia")) {
        Teks(if (dirumah) "Kemarin ada misi di rumah:" else "Kemarin ada misi di sekolah:", 22); Teks(misi, 34, tebal = true); Teks("Gimana, sudah dicoba?", 22)
        listOf("tried" to "Aku sudah coba!", "later" to "Belum sempat", "hard" to "Masih susah").filter { pilih == null || pilih == it.first }.forEach { (v, t) ->
            Timbul({ if (pilih == null) { pilih = v; k.catatMisi(hari, v); if (v == "tried") { bintang(); s.nada(Suara.BENAR) } else s.nada(Suara.KETUK); s.ucap(balas.getValue(v)) } },
                Modifier.fillMaxWidth().heightIn(min = 81.dp), if (pilih == v) w.daunTipis else w.tipis, sudut = 18.dp, rata = pilih == v, letak = Alignment.CenterStart) { Teks(t, 24, Modifier.padding(22.dp, 10.dp), tebal = true, warna = if (pilih == v) w.daun else w.tinta) } }
        pilih?.let { Hasil(balas.getValue(it), "Lanjut", tekan = lanjut) }
    }
}

/** Tamunya pulang, dan besok yang datang teman lain. */
@Composable
private fun Pamit(t: Tamu, keluar: () -> Unit) { val k = LokalKemajuan.current; val s = LokalSuara.current; val misi = if (t.jenis == "cerita") Isi.cerita.getValue(t.isi).misi else ""; val tempat = if (t.isi.startsWith("t_")) "Misi di rumah" else "Misi di sekolah"
    LaunchedEffect(Unit) { k.tamuPulang(); s.nada(Suara.MENANG); if (misi.isEmpty()) s.ucap(PAMIT) else s.ucap("$tempat: $misi", PAMIT) }
    Buku("taman", Gambar.anak(t.teman, "happy"), naik = true) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(3) { Ikon("star", 60.dp, null) } }
        if (misi.isNotEmpty()) { Teks("$tempat:", 20); Teks(misi, 30, tebal = true) }; Teks(PAMIT, if (misi.isEmpty()) 34 else 22, tebal = misi.isEmpty())
        Tombol("Selesai", { s.nada(Suara.KETUK); keluar() }, utama = true) } }
private const val PAMIT = "Makasih sudah main! Besok ada tamu baru."

/* ---------- cerita ---------- */
@Composable
private fun Bercerita(daftar: List<AdeganCerita>, bintang: () -> Unit, selesai: () -> Unit) {
    var ke by remember { mutableIntStateOf(0) }; val s = LokalSuara.current
    key(ke) { Adegan1(daftar[ke], bintang) { if (ke + 1 < daftar.size) { s.nada(Suara.KETUK); ke++ } else selesai() } }
}
@Composable
private fun Adegan1(x: AdeganCerita, bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; val a = x.adegan; val lucu = x.cerita.id.startsWith("t_"); val puji = if (lucu) SERU else PUJIAN; val bicara = !lucu && (LokalKemajuan.current.kelasPakai == 1 || !a.tanya.startsWith("Apa yang kamu lakukan")); val urut = remember { a.pilihan.shuffled() }
    val salah = remember { mutableStateListOf<Pilihan>() }; var terakhir by remember { mutableStateOf<Pilihan?>(null) }; var benar by remember { mutableStateOf(false) }; var sudahBilang by remember { mutableStateOf(false) }
    val suasana = if (benar || lucu) "happy" else if (terakhir != null) "sad" else a.suasana
    val goyang = remember { Animatable(0f) }
    UcapSaatMuncul(Unit, a.narasi, a.ucapan, a.tanya)
    LaunchedEffect(salah.size, terakhir) { if (terakhir != null && !benar) { for (g in listOf(-7f, 6f, -4f, 0f)) goyang.animateTo(g, tween(80)) } }
    val balon = (if (benar) a.benar.balasan else a.ucapan).takeIf { it.isNotEmpty() }?.let { Isi.teman.getValue(x.cerita.teman) to it }
    val u = LokalUkuran.current; val lebarLayar = u == Ukuran.LEBAR
    val panggung: @Composable (Modifier) -> Unit = { m -> Box(m.clipToBounds()) { Tokoh(x.cerita.teman, suasana, Modifier.align(Alignment.BottomCenter).fillMaxHeight(if (balon != null) (if (u == Ukuran.HP) .6f else .7f) else .84f), bicara = balon != null && s.kalimat == balon.second); if (balon != null) BalonTeman(balon, Modifier.align(Alignment.TopCenter)) } }
    val isi: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().background(Warna.Gelap, RoundedCornerShape(24.dp)).padding(18.dp, 14.dp), Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { TombolSuara("Dengar cerita") { s.ucap(a.narasi, a.ucapan, a.tanya) }; Teks(a.narasi, 22, Modifier.weight(1f), warna = Color.White) }
            Teks(a.tanya, 30, tebal = true, warna = Color(0xFFFFD257)) }
        urut.forEachIndexed { i, p -> if (!benar || p.ramah) Muncul(i) { val betul = benar && p.ramah
            BalonKu(p.teks, betul, p in salah, Modifier.offset(x = if (p === terakhir && !benar) goyang.value.dp else 0.dp), { s.ucap(p.teks) }) {
                if (!benar) { terakhir = p
                    if (p.ramah) { benar = true; bintang(); s.nada(Suara.BENAR); if (bicara) s.ucap(p.balasan, puji, UCAPKAN, p.teks) else s.ucap(p.balasan, puji) } else { if (p !in salah) salah += p; s.nada(Suara.LEMBUT); s.ucap(p.balasan) } } } } }
        if (benar) Column(Modifier.fillMaxWidth().background(w.halaman, RoundedCornerShape(24.dp)).padding(20.dp, 16.dp), Arrangement.spacedBy(12.dp)) {
            Teks(puji, 26, tebal = true, warna = w.daun)
            if (bicara) { Teks(UCAPKAN, 21); Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) { TombolSuara("Dengar") { s.ucap(a.benar.teks) }; Teks(a.benar.teks, 30, Modifier.weight(1f), tebal = true) } }
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (bicara) Tombol(if (sudahBilang) BERANI else "Aku udah bilang!", { if (!sudahBilang) { sudahBilang = true; bintang(); s.nada(Suara.BENAR); s.ucap(BERANI) } }, ikon = "star")
                Tombol("Lanjut", lanjut, utama = true)
            }
        } else terakhir?.let { Teks(it.balasan, 22, Modifier.fillMaxWidth().background(w.kuningLuas, RoundedCornerShape(20.dp)).padding(20.dp, 12.dp)) }
    }
    if (lebarLayar) Box(Modifier.fillMaxSize()) { Tempat(x.cerita.tempat, Modifier.fillMaxSize()); panggung(Modifier.fillMaxHeight().fillMaxWidth(.44f))
        Column(Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(.58f).verticalScroll(gulirOtomatis()).windowInsetsPadding(WindowInsets.navigationBars).padding(end = 40.dp, top = 18.dp, bottom = 18.dp), Arrangement.spacedBy(14.dp, Alignment.CenterVertically)) { isi() }
    } else Column(Modifier.fillMaxSize().background(w.tipis)) { Box(Modifier.fillMaxWidth().weight(if (u == Ukuran.HP) .56f else .8f)) { Tempat(x.cerita.tempat, Modifier.fillMaxSize()); panggung(Modifier.fillMaxSize()) }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(gulirOtomatis()).windowInsetsPadding(WindowInsets.navigationBars).padding(start = 16.dp, end = 26.dp, top = 14.dp, bottom = 14.dp), Arrangement.spacedBy(12.dp)) { isi() } }
}
/** Muncul satu per satu dari arah anaknya. */
@Composable
private fun Muncul(ke: Int, isi: @Composable () -> Unit) { val t = remember { Animatable(0f) }; LaunchedEffect(Unit) { delay(140L * ke); t.animateTo(1f, spring(dampingRatio = .7f, stiffness = 260f)) }
    Box(Modifier.fillMaxWidth().graphicsLayer { translationX = (1 - t.value) * 90.dp.toPx(); alpha = t.value.coerceIn(0f, 1f) }) { isi() } }
/** Pilihan kalimat, bentuknya balon ucapan dengan ekor ke arah anaknya. */
@Composable
private fun BalonKu(teks: String, betul: Boolean, dicoba: Boolean, modifier: Modifier, dengar: () -> Unit, pilih: () -> Unit) { val w = LokalWarna.current; val s = LokalSuara.current; val latar = if (betul) w.daunTipis else w.halaman; val rata = betul || dicoba
    Timbul(pilih, modifier.fillMaxWidth().heightIn(min = 79.dp).alpha(if (dicoba && !betul) .55f else 1f).drawBehind { val y = size.height * .52f; drawPath(Path().apply { moveTo(size.width - 3.dp.toPx(), y - 13.dp.toPx()); lineTo(size.width + 17.dp.toPx(), y + 9.dp.toPx()); lineTo(size.width - 3.dp.toPx(), y + 13.dp.toPx()); close() }, latar) },
        latar, if (w.halaman == Color.White) Color(0xFF9DB9C0) else w.tepi, 24.dp, rata = rata, letak = Alignment.CenterStart) {
        Row(Modifier.padding(start = 24.dp, end = 12.dp, top = 10.dp, bottom = 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Teks(teks, 25, Modifier.weight(1f), tebal = true, warna = if (betul) w.daun else w.tinta)
            if (betul) Box(Modifier.size(52.dp).background(w.daun, RoundedCornerShape(14.dp)), Alignment.Center) { Ikon("check", 28.dp, w.halaman) } else if (s.ada(teks)) TombolSuara("Dengar pilihan", ukuran = 52.dp, berdenyut = false, putar = dengar) } } }

/* ---------- permainan ---------- */
@Composable
private fun Tebak(n: Int, bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; var r by remember { mutableIntStateOf(0) }
    val orang = remember { val t = Isi.teman.keys.toList(); (t.shuffled() + t.shuffled()).take(n) }; val rasa = remember { (Isi.perasaan.shuffled() + Isi.perasaan.shuffled()).take(n) }
    key(r) {
        val nama = Isi.teman.getValue(orang[r]); val m = rasa[r]; val salah = remember { mutableStateListOf<String>() }; var benar by remember { mutableStateOf(false) }
        val saran = when (m.first) { "sad" -> "Kalau teman sedih, kita bisa tanya: \"Kamu kenapa?\""; "angry" -> "Kalau teman marah, kasih dia waktu tenang dulu."; "scared" -> "Kalau teman takut, kita bisa bilang: \"Aku temani, ya.\""; else -> "Kalau teman senang, kita bisa ikut senang bareng." }
        val betul = "Betul! $nama lagi ${m.second.lowercase()}."
        UcapSaatMuncul(Unit, "Gimana perasaan $nama?")
        Buku(null, Gambar.anak(orang[r], m.first), wajah = true) {
            Teks("${r + 1} dari $n", 20); Teks("Gimana perasaan $nama?", 38, tebal = true)
            Isi.perasaan.chunked(2).forEach { b -> Row(horizontalArrangement = Arrangement.spacedBy(15.dp)) { b.forEach { (id, t) ->
                val ok = benar && id == m.first
                Timbul({ if (!benar) { if (id == m.first) { benar = true; bintang(); s.nada(Suara.BENAR); s.ucap(betul, saran) } else { if (id !in salah) salah += id; s.nada(Suara.LEMBUT); s.ucap("Coba lihat lagi mukanya.") } } },
                    Modifier.weight(1f).height(89.dp).alpha(if (id in salah) .45f else 1f), if (ok) w.daunTipis else w.tipis, sudut = 18.dp, rata = ok || id in salah) { Teks(t, 28, tebal = true, warna = if (ok) w.daun else w.tinta) } } } }
            if (benar) Hasil("$betul $saran", if (r < n - 1) "Berikutnya" else "Lanjut") { if (r < n - 1) { s.nada(Suara.KETUK); r++ } else lanjut() }
        }
    }
}
@Composable
private fun Ramah(daftar: List<Ucapan>, bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; val teman = remember { Isi.teman.keys.random() }; var r by remember { mutableIntStateOf(0) }
    key(r) {
        val u = daftar[r]; var benar by remember { mutableStateOf(false) }; var pesan by remember { mutableStateOf<String?>(null) }
        UcapSaatMuncul(Unit, u.teks)
        Penuh(w.langit) {
            Teks("${r + 1} dari ${daftar.size}", 20)
            Row(Modifier.padding(bottom = 26.dp).drawBehind { val x = size.width / 2; drawPath(Path().apply { moveTo(x - 16.dp.toPx(), size.height - 2f); lineTo(x + 16.dp.toPx(), size.height - 2f); lineTo(x, size.height + 24.dp.toPx()); close() }, Color.White) }
                .background(Color.White, RoundedCornerShape(28.dp)).padding(30.dp, 22.dp), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) { TombolSuara("Dengar") { s.ucap(u.teks) }; Teks(u.teks, 42, Modifier.weight(1f, false), tebal = true, warna = Warna.Gelap) }
            Row(Modifier.widthIn(max = 700.dp), Arrangement.spacedBy(22.dp)) {
                listOf(true to "Ramah", false to "Kurang ramah").forEach { (v, t) -> val ok = benar && v == u.ramah
                    Timbul({ if (!benar) { if (v == u.ramah) { benar = true; bintang(); s.nada(Suara.BENAR); pesan = if (v) "Betul, itu ramah. Teman jadi senang." else "Betul, itu kurang ramah. Teman bisa sedih." } else { s.nada(Suara.LEMBUT); pesan = "Hmm, coba pikir lagi. Kalau teman dengar itu, dia senang atau sedih?" }; s.ucap(pesan!!) } },
                        Modifier.weight(1f), Color.White, Color(0xFF7FA9B3), 24.dp) {
                        Column(Modifier.then(if (ok) Modifier.border(6.dp, Warna.DaunTua, RoundedCornerShape(24.dp)) else Modifier).padding(12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                            Lukisan("wajah_${teman}_" + if (v) "happy" else "sad", Modifier.fillMaxWidth().height(if (LokalUkuran.current == Ukuran.HP) 130.dp else 200.dp).background(Color(0xFFCFE8EE), RoundedCornerShape(14.dp)), letak = Alignment.BottomCenter)
                            Teks(t, 28, tebal = true, warna = Warna.Gelap, rata = TextAlign.Center)
                        }
                    } }
            }
            pesan?.let { Hasil(it, if (!benar) null else if (r < daftar.size - 1) "Berikutnya" else "Lanjut") { if (r < daftar.size - 1) { s.nada(Suara.KETUK); r++ } else lanjut() } }
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Susun(daftar: List<List<String>>, bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; var r by remember { mutableIntStateOf(0) }
    key(r) {
        val kata = daftar[r]; val penuh = kata.joinToString(" "); val acak = remember { kata.indices.shuffled().let { if (it == kata.indices.toList()) it.reversed() else it } }
        val terpilih = remember { mutableStateListOf<Int>() }; val jadi = terpilih.size == kata.size
        UcapSaatMuncul(Unit, penuh)
        Penuh(w.papan, bingkai = true) {
            if (daftar.size > 1) Teks("${r + 1} dari ${daftar.size}", 20, warna = Color.White)
            Teks("Susun kalimatnya", 42, tebal = true, warna = Color.White, rata = TextAlign.Center)
            Tombol("Dengar", { s.ucap(penuh) }, ikon = "speak", warna = Color.White, tepi = Color(0xFF8FB3A8), tinta = Warna.Gelap)
            FlowRow(Modifier.fillMaxWidth().heightIn(min = 110.dp).drawBehind { val y = size.height - 3.dp.toPx(); drawLine(if (jadi) Warna.Kuning else Color.White.copy(alpha = .65f), Offset(0f, y), Offset(size.width, y), 5.dp.toPx(), pathEffect = if (jadi) null else PathEffect.dashPathEffect(floatArrayOf(18.dp.toPx(), 12.dp.toPx()))) }.padding(vertical = 14.dp),
                Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(10.dp)) { terpilih.forEach { i -> Box(Modifier.background(Warna.Kuning, RoundedCornerShape(12.dp)).padding(26.dp, 14.dp)) { Teks(kata[i], 32, tebal = true, warna = Warna.Gelap) } } }
            FlowRow(Modifier.heightIn(min = 84.dp), Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(12.dp)) {
                acak.filter { it !in terpilih }.forEach { i -> key(i) {
                    var tolak by remember { mutableIntStateOf(0) }; val goyang = remember { Animatable(0f) }; LaunchedEffect(tolak) { if (tolak > 0) for (g in listOf(-7f, 6f, -4f, 0f)) goyang.animateTo(g, tween(80)) }
                    Timbul({ if (kata[terpilih.size] == kata[i]) { terpilih += i; if (terpilih.size == kata.size) { bintang(); s.nada(Suara.BENAR); s.ucap("Pintar! Sekarang ucapkan keras-keras.", penuh) } else s.nada(Suara.KETUK) } else { tolak++; s.nada(Suara.LEMBUT) } },
                        Modifier.offset(x = goyang.value.dp), Color.White, Color(0xFF8FB3A8), 12.dp) { Teks(kata[i], 32, Modifier.padding(26.dp, 14.dp), tebal = true, warna = Warna.Gelap) } } }
            }
            if (jadi) Hasil("Pintar! Sekarang ucapkan keras-keras.", if (r < daftar.size - 1) "Berikutnya" else "Lanjut", Color.White) { if (r < daftar.size - 1) { s.nada(Suara.KETUK); r++ } else lanjut() }
        }
    }
}
@Composable
private fun Bareng(peran: List<Pair<String, String>>, bintang: () -> Unit, lanjut: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; val sudah = remember { mutableStateListOf<Int>() }
    UcapSaatMuncul(Unit, "Latihan bareng. Ajak ayah, mama, atau nenek.")
    val kartu: @Composable (Int, Modifier) -> Unit = { i, m -> val p = peran[i]
        Column(m, Arrangement.spacedBy(14.dp)) { Teks(p.first, 20)
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { TombolSuara("Dengar") { s.ucap(p.first, p.second) }; Teks(p.second, 26, Modifier.weight(1f), tebal = true) }
            if (i in sudah) Row(Modifier.background(w.daunTipis, RoundedCornerShape(16.dp)).padding(24.dp, 16.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ikon("check", 28.dp, w.daun); Teks("Hebat!", 22, tebal = true, warna = w.daun) }
            else Tombol("Sudah kami coba", { sudah += i; bintang(); s.nada(Suara.BENAR) }, warna = w.halaman) } }
    Penuh(w.langit) {
        Teks("Latihan bareng", 42, tebal = true, rata = TextAlign.Center); Teks("Ajak ayah, mama, atau nenek. Orang dewasa jadi temannya, kamu bilang kalimatnya.", 22, rata = TextAlign.Center)
        if (LokalUkuran.current == Ukuran.HP) peran.indices.forEach { kartu(it, Modifier.fillMaxWidth()) } else Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) { peran.indices.forEach { kartu(it, Modifier.weight(1f)) } }
        Tombol("Lanjut", lanjut, utama = true)
    }
}
@Composable
private fun Napas(n: Int, terjeda: Boolean, lanjut: () -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; var ke by remember { mutableIntStateOf(0) }; var jalan by remember { mutableStateOf(false) }; var tarik by remember { mutableStateOf(false) }
    val besar by animateFloatAsState(if (tarik) 1.95f else 1f, tween(4000), label = "napas")
    UcapSaatMuncul(Unit, "Napas tenang. Kalau lagi malu, kesal, atau deg-degan, napas pelan bikin badan tenang.")
    LaunchedEffect(terjeda) { if (terjeda) { jalan = false; tarik = false } }
    LaunchedEffect(jalan) {
        if (!jalan) return@LaunchedEffect
        while (ke < n) { tarik = true; s.ucap("Tarik napas"); delay(4200); tarik = false; s.ucap("Buang pelan-pelan"); delay(4200); ke++ }
        jalan = false; s.nada(Suara.BENAR); s.ucap("Hebat. Badanmu sudah lebih tenang.")
    }
    val habis = ke >= n
    Penuh(w.laut) {
        Teks("Napas tenang", 42, tebal = true, warna = Color.White); Teks("Kalau lagi malu, kesal, atau deg-degan, napas pelan bikin badan tenang.", 20, warna = Color.White, rata = TextAlign.Center)
        val lebar = if (LokalUkuran.current == Ukuran.HP) 280.dp else 380.dp
        Box(Modifier.size(lebar).background(w.laut2, CircleShape), Alignment.Center) {
            Box(Modifier.size(lebar * .48f).scale(besar).background(Warna.Kuning, CircleShape)); Teks(if (habis) "Hebat" else if (!jalan) "Siap?" else if (tarik) "Tarik" else "Buang", 28, tebal = true, warna = Warna.Gelap)
        }
        Teks(if (habis) "Badanmu sudah lebih tenang." else if (ke == 0) "$n kali napas" else "${n - ke} kali lagi", 20, warna = Color.White)
        Box(Modifier.height(74.dp)) { if (habis) Tombol("Lanjut", lanjut, utama = true) else if (!jalan) Tombol(if (ke == 0) "Mulai" else "Lanjutkan", { jalan = true }, utama = true) }
    }
}
private class Goresan(val warna: Color, val tebal: Float, val titik: MutableList<Offset>)
private fun Goresan.jalur() = Path().also { p -> p.moveTo(titik[0].x, titik[0].y); for (i in 1 until titik.size) { val a = titik[i - 1]; val b = titik[i]; p.quadraticTo(a.x, a.y, (a.x + b.x) / 2, (a.y + b.y) / 2) } }
/** Gambarnya dipotong pas di pinggir, diberi tepi putih seperti stiker, dan latarnya bening. */
private fun List<Goresan>.jadiStiker(sisi: Int = 400): android.graphics.Bitmap? { val t = flatMap { g -> g.titik.map { it to g.tebal } }; if (t.isEmpty()) return null
    val x0 = t.minOf { it.first.x - it.second }; val x1 = t.maxOf { it.first.x + it.second }; val y0 = t.minOf { it.first.y - it.second }; val y1 = t.maxOf { it.first.y + it.second }; val skala = (sisi - 28f) / maxOf(x1 - x0, y1 - y0, 1f)
    val b = android.graphics.Bitmap.createBitmap(sisi, sisi, android.graphics.Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); c.translate((sisi - (x1 - x0) * skala) / 2, (sisi - (y1 - y0) * skala) / 2); c.scale(skala, skala); c.translate(-x0, -y0)
    val kuas = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.STROKE; strokeCap = android.graphics.Paint.Cap.ROUND; strokeJoin = android.graphics.Paint.Join.ROUND }
    for (lapis in 0..1) forEach { g -> kuas.color = if (lapis == 0) android.graphics.Color.WHITE else g.warna.toArgb(); kuas.strokeWidth = g.tebal + if (lapis == 0) 16 / skala else 0f; if (g.titik.size == 1) c.drawPoint(g.titik[0].x, g.titik[0].y, kuas) else c.drawPath(g.jalur().asAndroidPath(), kuas) }
    return b }
/** Kertas, warna, dan kuas. Dipakai untuk menggambar bebas dan menggambar makanan. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun PapanGambar(ajakan: String, tombol: String, lewati: (() -> Unit)? = null, selesai: (List<Goresan>) -> Unit) {
    val s = LokalSuara.current; val w = LokalWarna.current; val hp = LokalUkuran.current != Ukuran.LEBAR
    val cat = remember { listOf(0xFF22313F to "Hitam", 0xFFD9382C to "Merah", 0xFFF08A2C to "Oranye", 0xFFF6C433 to "Kuning", 0xFF3E8E5C to "Hijau", 0xFF2F6FD6 to "Biru", 0xFF8A4F9C to "Ungu", 0xFF7A4B28 to "Cokelat", 0xFFF08CA8 to "Merah muda", 0xFFFFFFFF to "Putih").map { Color(it.first) to it.second } }
    var warna by remember { mutableStateOf(cat[2].first) }; var besar by remember { mutableIntStateOf(1) }; val gores = remember { mutableStateListOf<Goresan>() }; var gambarUlang by remember { mutableIntStateOf(0) }
    val kanvas: @Composable (Modifier) -> Unit = { m ->
        Canvas(m.clip(RoundedCornerShape(20.dp)).background(Color(0xFFFDFBF4)).semantics { contentDescription = "Kertas gambar" }.pointerInput(Unit) {
            awaitEachGesture { val d = awaitFirstDown(); val g = Goresan(warna, floatArrayOf(8f, 18f, 40f)[besar].dp.toPx(), mutableListOf(d.position)); gores += g; d.consume()
                while (true) { val e = awaitPointerEvent(); val c = e.changes.firstOrNull { it.id == d.id } ?: break; if (!c.pressed) break; c.historical.forEach { g.titik += it.position }; g.titik += c.position; c.consume(); gambarUlang++ } }
        }) { gambarUlang; gores.forEach { g -> if (g.titik.size == 1) drawCircle(g.warna, g.tebal / 2, g.titik[0]) else drawPath(g.jalur(), g.warna, style = Stroke(g.tebal, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)) } }
    }
    val alat: @Composable (Modifier, Int) -> Unit = { m, kolom ->
        Column(m, Arrangement.spacedBy(9.dp)) {
            cat.chunked(kolom).forEach { b -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { b.forEach { (c, nama) -> Timbul({ warna = c; s.nada(Suara.KETUK) }, Modifier.weight(1f).height(if (hp) 50.dp else 54.dp).then(if (warna == c) Modifier.border(5.dp, Warna.Gelap, RoundedCornerShape(14.dp)) else Modifier), c, Color.Black.copy(alpha = .35f), 14.dp, ket = nama) {} } } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (i in 0..2) Timbul({ besar = i; s.nada(Suara.KETUK) }, Modifier.weight(1f).height(58.dp), if (besar == i) Warna.Kuning else w.tipis, sudut = 14.dp, ket = listOf("Kuas kecil", "Kuas sedang", "Kuas besar")[i]) { Box(Modifier.size(listOf(8, 18, 32)[i].dp).background(Warna.Gelap, CircleShape)) }
                if (hp) { Tombol("Mundur", { gores.removeLastOrNull() }, Modifier.weight(1.6f), ukuran = 18, tinggi = 53.dp) } }
            if (!hp) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Tombol("Mundur", { gores.removeLastOrNull() }, Modifier.weight(1f), ukuran = 17, tinggi = 52.dp); Timbul({ gores.clear() }, Modifier.width(62.dp).height(57.dp), sudut = 14.dp, ket = "Hapus semua") { Ikon("trash", 28.dp) } }
            Tombol(tombol, { if (gores.isNotEmpty()) selesai(gores.toList()) }, Modifier.fillMaxWidth(), utama = true, tinggi = 62.dp, ukuran = 22); if (lewati != null) Tombol("Kembali", lewati, Modifier.fillMaxWidth(), ukuran = 18, tinggi = 50.dp)
        }
    }
    Column(Modifier.fillMaxSize().background(w.meja).windowInsetsPadding(WindowInsets.navigationBars).padding(20.dp, 14.dp), Arrangement.spacedBy(12.dp)) {
        Teks(ajakan, 28, tebal = true, warna = Color.White)
        if (!hp) Row(Modifier.weight(1f), Arrangement.spacedBy(22.dp)) { kanvas(Modifier.weight(1f).fillMaxHeight()); alat(Modifier.width(230.dp).verticalScroll(rememberScrollState()), 2) }
        else { kanvas(Modifier.weight(1f).fillMaxWidth()); alat(Modifier.fillMaxWidth(), 5) }
    }
}
/** Makanan buatan sendiri, langsung masuk meja mukbang. */
@Composable
fun GambarMakanan(lewati: (() -> Unit)?, jadi: () -> Unit) { val s = LokalSuara.current; val ctx = LocalContext.current; UcapSaatMuncul(Unit, "Gambar makanan buat dia!")
    PapanGambar("Gambar makanan buat dia!", "Kasih makan!", lewati) { g -> g.jadiStiker()?.let { Gambarku.simpan(ctx, it) }; s.diam(); jadi() } }
@Composable
private fun Menggambar(lanjut: () -> Unit) { val s = LokalSuara.current; val w = LokalWarna.current; val ajakan = remember { listOf("Gambar kamu dan teman lagi main bareng.", "Gambar hadiah buat temanmu.", "Gambar muka teman yang lagi senang.").random() }; var selesai by remember { mutableStateOf(false) }
    UcapSaatMuncul(Unit, ajakan)
    if (selesai) Penuh(w.kuningLuas) { Teks("Gambarnya bagus!", 42, tebal = true); Teks("Kamu bisa ceritakan gambarmu ke teman atau keluarga.", 24, rata = TextAlign.Center); Tombol("Gambar lagi", { selesai = false; s.diam() }, warna = w.halaman); Tombol("Lanjut", lanjut, utama = true) }
    else PapanGambar(ajakan, "Selesai") { selesai = true; s.nada(Suara.BENAR); s.ucap("Gambarnya bagus! Kamu bisa ceritakan gambarmu ke teman atau keluarga.") }
}
@Composable
private fun Hadiah(minggu: Int, lanjut: () -> Unit) {
    val s = LokalSuara.current; val m = Isi.minggu[minggu]; val nama = Isi.teman.getValue(m.teman)
    LaunchedEffect(Unit) { s.diam(); s.nada(Suara.MENANG); s.ucap("Minggu ini selesai! Kamu dapat stiker ${m.namaStiker}, dan $nama jadi temanmu.") }
    Penuh(LokalWarna.current.kuningLuas) {
        Teks("Minggu ${minggu + 1} selesai!", 44, tebal = true, rata = TextAlign.Center)
        val t = if (LokalUkuran.current == Ukuran.HP) 150.dp else 300.dp
        Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
            listOf("stiker_${m.stiker}" to "Kamu dapat stiker ${m.namaStiker.lowercase()}", "wajah_${m.teman}_happy" to "$nama jadi temanmu").forEach { (g, x) -> Column(Modifier.weight(1f), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) { Lukisan(g, Modifier.height(t)); Teks(x, 26, tebal = true, rata = TextAlign.Center) } }
        }
        Tombol("Simpan ke album", lanjut, utama = true)
    }
}
@Composable
private fun Tamat(hari: Int, tadi: List<Babak>, lagi: (String, List<Babak>) -> Unit, keluar: () -> Unit) {
    val k = LokalKemajuan.current; val s = LokalSuara.current; val m = Isi.minggu[hari / 5]; val baru = remember { k.tandaiSelesai(hari) }; val judul = if (baru) "Latihan hari ini selesai!" else "Latihan selesai lagi!"
    val misi = k.misiKini; val tawaran = remember { Rencana.permainan.take(8).shuffled().filter { (id, _) -> tadi.none { Rencana.main(id, hari, k.kelasPakai)::class == it::class } }.take(2) }
    LaunchedEffect(Unit) { s.diam(); s.nada(Suara.MENANG); s.ucap(judul, "${k.tempatMisi}: $misi", "Mau main satu lagi?") }
    Buku(m.tempat, Gambar.anak(m.teman), naik = true) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { for (h in 0..4) Ikon("star", 46.dp, if (k.selesai.containsKey(hari / 5 * 5 + h)) null else LokalWarna.current.garis) }
        Teks(judul, 40, tebal = true); Teks("${k.tempatMisi}:", 20); Teks(misi, 30, tebal = true)
        Tombol("Selesai", { s.nada(Suara.KETUK); keluar() }, utama = true)
        Teks("Mau main satu lagi?", 22)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { tawaran.forEach { (id, nama) -> KartuMain(id, nama, Modifier.weight(1f).height(150.dp)) { s.nada(Suara.KETUK); lagi(nama, listOf(Rencana.main(id, hari, k.kelasPakai))) } } }
    }
}
