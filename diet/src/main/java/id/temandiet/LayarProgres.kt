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
import androidx.compose.ui.unit.em
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.focus.onFocusChanged
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LayarProgres(m: Milik) { val w = LokalWarna.current; val c = m.catatan; val h = m.hitung; val arah = LokalArah.current; val kini = c.beratKini; val beda = h.beratAwal - kini; val berat = h.berat
    Column { Isi { Row(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Judul("Progres", Modifier.weight(1f), 20); TombolAtur() }
        Kartu(Modifier.padding(top = 14.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Teks(if (berat.isEmpty()) "Berat awal" else "Berat terakhir", Modifier.weight(1f), 13, tebal = true, warna = w.redup); if (berat.isNotEmpty() && abs(beda) > .04) Pil((if (beda > 0) "Turun " else "Naik ") + "${koma(abs(beda))} kg", latar = if (beda > 0) w.isiLembut else w.lampuLembut, warna = if (beda > 0) w.isi else w.lampu) }
            AngkaBerat(kini, 64)
            Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(12.dp)) { AngkaLabel(h.rencanaBerat(hariIni())?.let { koma(it) } ?: "–", "rencana", Modifier.weight(1f)); AngkaLabel(if (c.target > 0) "${koma(c.target)} kg" else "–", "target", Modifier.weight(1f)); AngkaLabel(if (h.adaTarget) h.tanggalTarget.let { "${it.dayOfMonth} ${it.bulan.take(3)}" } else "–", "perkiraan", Modifier.weight(1.2f)) }
            Tombol("Timbang", Modifier.fillMaxWidth().padding(top = 16.dp), utama = true) { arah.lembar = "catat:bb" } } }
        Isi { Kartu(Modifier.padding(top = 18.dp), 6.dp) { Label("Rencana dan catatan", Modifier.padding(start = 12.dp, top = 10.dp)); PetaHaluan(m, Modifier.fillMaxWidth().padding(top = 4.dp).height(268.dp)) } }
        Isi { Kartu(Modifier.padding(top = 12.dp)) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { AngkaLabel(h.rata7?.let { koma(it) } ?: "–", "rata-rata 7 hari", Modifier.weight(1f)); AngkaLabel(c.pinggang.lastOrNull()?.let { koma(it.nilai) } ?: "–", "cm pinggang", Modifier.weight(1f).ketuk("Catat pinggang") { arah.lembar = "catat:lp" }) } }
            TujuhHari(m); Garis(); Baris(Ikon.Jam, "Riwayat timbangan") { arah.buka("riwayat") }; LaporanPdf(m); Celah(28.dp) } } }

/** Perjalanan berat sebagai peta haluan. Tiap fase satu lapisan kedalaman; geser di peta untuk membaca catatan. */
@Composable
private fun PetaHaluan(m: Milik, modifier: Modifier) { val w = LokalWarna.current; val h = m.hitung; val c = m.catatan; val v = LocalView.current; val tulis = rememberTextMeasurer(); val rencana = h.perkiraan; val awal = h.mulaiBerat; val timbang = h.berat.filter { selisih(awal, it.tanggal) >= 0 }; val tanda = h.tandaBerat; val gambar = remember { Animatable(0f) }; LaunchedEffect(Unit) { gambar.animateTo(1f, tween(1200, easing = FastOutSlowInEasing)) }; var sentuh by remember { mutableStateOf<Float?>(null) }
    val maks = rencana.last().minggu.toFloat().coerceAtLeast(1f); val atasKg = maxOf(rencana.first().kg, timbang.maxOfOrNull { it.nilai } ?: 0.0) + .8; val bawahKg = minOf(rencana.last().kg, timbang.minOfOrNull { it.nilai } ?: 999.0).let { it - maxOf(1.6, (atasKg - it) * .13) }; val kecil = gaya(12, FontWeight.Normal, w.redup); val besar = gaya(15, FontWeight.SemiBold, w.tinta)
    Canvas(modifier.semantics { contentDescription = "Rencana dari ${koma(rencana.first().kg)} ke ${koma(rencana.last().kg)} kg pada ${h.tanggalTarget.tulis()}, ${timbang.size} timbangan tercatat" }.pointerInput(timbang.size) { detectHorizontalDragGestures(onDragEnd = { sentuh = null }, onDragCancel = { sentuh = null }) { p, _ -> p.consume(); sentuh = p.position.x } }.pointerInput(timbang.size) { detectTapGestures(onPress = { sentuh = it.x; tryAwaitRelease(); sentuh = null }) }) {
        val tepi = 22.dp.toPx(); val dasar = size.height - 30.dp.toPx(); val atas = 20.dp.toPx(); fun x(mg: Float) = tepi + (size.width - 2 * tepi) * mg / maks
        fun y(kg: Double) = (atas + (dasar - atas) * (atasKg - kg) / (atasKg - bawahKg)).toFloat()
        // Garis bantu tipis di tiap batas fase, tanpa bidang warna.
        tanda.dropLast(1).forEach { f -> val yy = y(f); drawLine(w.garis, Offset(tepi, yy), Offset(size.width - tepi, yy), 1.dp.toPx()) }; drawLine(w.b3, Offset(tepi, dasar), Offset(size.width - tepi, dasar), 1.dp.toPx())
        clipRect(right = size.width * gambar.value) { drawPath(Path().apply { rencana.forEachIndexed { i, t -> if (i == 0) moveTo(x(0f), y(t.kg)) else lineTo(x(t.minggu.toFloat()), y(t.kg)) } }, w.tinta.copy(alpha = .55f), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()))))
            tanda.forEachIndexed { i, f -> rencana.firstOrNull { it.kg <= f + .01 }?.let { t -> val o = Offset(x(t.minggu.toFloat()), y(t.kg)); drawCircle(w.tinta, 5.dp.toPx(), o, style = Stroke(1.6.dp.toPx())); drawCircle(w.tinta, 1.6.dp.toPx(), o); val s = tulis.measure(koma(f), besar); drawText(s, topLeft = if (i == tanda.lastIndex) Offset(o.x - s.size.width - 8.dp.toPx(), o.y + 1.dp.toPx()) else Offset(o.x + 11.dp.toPx(), o.y - s.size.height)) } }
            if (timbang.isNotEmpty()) { val p = Path().apply { moveTo(x(0f), y(h.beratAwal)); timbang.forEach { u -> lineTo(x(selisih(awal, u.tanggal) / 7f), y(u.nilai)) } }; drawPath(p, w.isi, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) }; val ujung = timbang.lastOrNull(); val o = Offset(x((ujung?.let { selisih(awal, it.tanggal) } ?: 0) / 7f), y(ujung?.nilai ?: h.beratAwal)); drawCircle(w.isi.copy(alpha = .22f), 10.dp.toPx(), o); drawCircle(w.isi, 4.5.dp.toPx(), o) }
        var lalu = ""; var ujungTeks = -99f; for (mg in 0..maks.toInt()) { val t = awal.plusWeeks(mg.toLong()); if (t.bulan != lalu) { lalu = t.bulan; val s = tulis.measure(t.bulan, kecil); val px = x(mg.toFloat()) - if (mg == 0) 0 else s.size.width / 2; if (px > ujungTeks + 14.dp.toPx() && px + s.size.width < size.width) { drawText(s, topLeft = Offset(px, size.height - 22.dp.toPx())); ujungTeks = px + s.size.width } } }
        sentuh?.let { sx -> val mg = ((sx - tepi) / (size.width - 2 * tepi) * maks).coerceIn(0f, maks); val dekat = timbang.minByOrNull { abs(selisih(awal, it.tanggal) / 7f - mg) }?.takeIf { abs(selisih(awal, it.tanggal) / 7f - mg) < 1.2f }; val tgl = dekat?.tanggal ?: awal.plusDays((mg * 7).toLong()); val kg = dekat?.nilai ?: h.rencanaBerat(tgl) ?: return@let; val o = Offset(x(selisih(awal, tgl) / 7f), y(kg)); drawLine(w.lampu, Offset(o.x, 0f), Offset(o.x, dasar), 1.5.dp.toPx()); drawCircle(w.lampu, 5.dp.toPx(), o)
            val s = tulis.measure("${koma(kg)} kg, ${tgl.dayOfMonth} ${tgl.bulan}" + if (dekat == null) " (rencana)" else "", besar.copy(color = w.latar)); val l = s.size.width + 22.dp.toPx(); val bx = (o.x - l / 2).coerceIn(8f, size.width - l - 8); drawRoundRect(w.tinta, Offset(bx, 8.dp.toPx()), Size(l, s.size.height + 12.dp.toPx()), CornerRadius(12.dp.toPx())); drawText(s, topLeft = Offset(bx + 11.dp.toPx(), 14.dp.toPx())) }
    } }
/** Tiga batang per hari: menu, air, latihan. */
@Composable
private fun TujuhHari(m: Milik) { val c = m.catatan; val h = m.hitung; val w = LokalWarna.current; val hari = (6L downTo 0L).map { hariIni().minusDays(it) }; if (hari.none { c.log(it).aktif || c.log(it).air > 0 }) { Celah(26.dp); return }
    KepalaBagian("7 hari terakhir", h.beruntun.let { if (it > 1) "$it hari beruntun" else "" }, Modifier.padding(top = 30.dp)); Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(16.dp)) { listOfNotNull("menu" to w.isi, "air" to w.b4, ("latihan" to w.kuning).takeIf { m.program.adaLatihan }).forEach { (t, k) -> Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(8.dp).background(k, CircleShape)); Redup(t, Modifier.padding(start = 6.dp), 13) } } }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 22.dp), Arrangement.spacedBy(10.dp)) { hari.forEach { t -> val l = c.log(t); val n = h.hariKe(t); val porsi = if (n < 0) 5 else h.adaptif.menu(t).makan.size
        Column(Modifier.weight(1f).clearAndSetSemantics { contentDescription = "${t.hari}: menu ${l.makan.size} dari $porsi, air ${l.air} gelas" + if (!m.program.adaLatihan) "" else ", latihan ${if (l.gerak) "sudah" else "belum"}" }, horizontalAlignment = Alignment.CenterHorizontally) { Row(Modifier.fillMaxWidth().height(64.dp), Arrangement.spacedBy(3.dp), Alignment.Bottom) { listOfNotNull(l.makan.size / porsi.toFloat() to w.isi, l.air / Catatan.AIR_TARGET.toFloat() to w.b4, ((if (l.gerak) 1f else 0f) to w.kuning).takeIf { m.program.adaLatihan }).forEach { (nilai, k) -> val s by animateFloatAsState(nilai.coerceIn(0f, 1f), tween(700, easing = FastOutSlowInEasing), label = "hari"); Box(Modifier.weight(1f).fillMaxHeight(maxOf(.04f, s)).background(if (nilai > 0) k else w.b2, RoundedCornerShape(3.dp))) } }; Teks(t.hari.take(1), Modifier.padding(top = 8.dp), 12, tebal = t == hariIni(), warna = if (t == hariIni()) w.tinta else w.redup) } } } }
@Composable
fun HalamanRiwayat(m: Milik) = Isi { val c = m.catatan; var apa by rememberSaveable { mutableStateOf("bb") }; Pilihan(listOf("bb" to "Berat", "lp" to "Pinggang"), apa, Modifier.padding(bottom = 10.dp)) { apa = it }
    val d = if (apa == "bb") c.berat else c.pinggang; val satuan = if (apa == "bb") "kg" else "cm"; if (d.isEmpty()) Redup("Belum ada catatan.", Modifier.padding(vertical = 14.dp))
    d.mapIndexed { i, x -> Triple(x.tanggal, x.nilai, if (i == 0) null else x.nilai - d[i - 1].nilai) }.takeLast(120).reversed().forEachIndexed { i, (t, n, s) -> if (i > 0) Garis(); Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), Arrangement.spacedBy(10.dp)) { Redup("${t.hari.take(3)} ${t.dayOfMonth} ${t.bulan}", Modifier.weight(1.2f)); Teks("${koma(n)} $satuan", Modifier.weight(1f), tebal = true); Teks(if (s == null) "" else if (abs(s) < .05) "0" else (if (s > 0) "+" else "−") + koma(abs(s)), Modifier.width(lebar(52)), 15, warna = if (s != null && s > .05) LokalWarna.current.lampu else LokalWarna.current.redup, rata = TextAlign.End) } } }

/** Mencatat berat, pinggang, atau air dengan menggeser penggaris. Angkanya juga bisa diketik. */
@Composable
fun LembarCatat(m: Milik, awal: String, tutup: () -> Unit) { val c = m.catatan; val w = LokalWarna.current; val v = LocalView.current; var apa by rememberSaveable { mutableStateOf(awal) }
    Pilihan(listOf("bb" to "Berat", "lp" to "Pinggang"), apa) { apa = it }
    key(apa) { val bb = apa == "bb"; val batas = if (bb) 200..4000 else 400..2500; val mula = ((if (bb) c.beratKini else c.pinggang.lastOrNull()?.nilai ?: 90.0) * 10).roundToInt().coerceIn(batas); var nilai by rememberSaveable { mutableIntStateOf(mula) }; var teks by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(koma(mula / 10.0))) }; var fokus by remember { mutableStateOf(false) }; var salah by remember { mutableStateOf(false) }
        fun simpan() { if (if (bb) c.catatBerat(teks.text) else c.catatPinggang(teks.text)) { v.getar(true); tutup() } else salah = true }
        val u = with(androidx.compose.ui.platform.LocalDensity.current) { 76.dp.toSp() }
        // Angka lama langsung terpilih, jadi tinggal mengetik yang baru.
        LaunchedEffect(fokus) { if (fokus) { delay(80); teks = teks.copy(selection = TextRange(0, teks.text.length)) } }
        BasicTextField(teks, { t -> if (t.text.length <= 6) { if (t.text != teks.text) { salah = false; val n = (angka(t.text) * 10).roundToInt(); if (n in batas) nilai = n }; teks = t } }, Modifier.fillMaxWidth().padding(top = 22.dp).onFocusChanged { fokus = it.isFocused }.semantics { contentDescription = if (bb) "Berat dalam kg" else "Pinggang dalam cm" }, textStyle = gaya(16, FontWeight.Medium, w.tinta).copy(fontSize = u, lineHeight = u * 1.1f, textAlign = TextAlign.Center, letterSpacing = (-.03).em), singleLine = true, cursorBrush = SolidColor(w.lampu), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { simpan() }))
        Teks(if (salah) "Cek lagi angkanya." else if (bb) "kg pagi ini" else "cm, sejajar pusar", Modifier.fillMaxWidth(), 15, warna = if (salah) w.lampu else w.redup, miring = true, rata = TextAlign.Center); Penggaris(nilai, batas) { nilai = it; teks = TextFieldValue(koma(it / 10.0)); salah = false }
        Tombol("Simpan", Modifier.fillMaxWidth().padding(top = 22.dp), utama = true) { simpan() } } }
@Composable
private fun Penggaris(nilai: Int, batas: IntRange, ubah: (Int) -> Unit) { val w = LokalWarna.current; val v = LocalView.current; val tulis = rememberTextMeasurer(); val lingkup = rememberCoroutineScope(); val letak = remember { Animatable(nilai.toFloat()) }; val gayaAngka = gaya(13, FontWeight.Normal, w.redup); val kini = rememberUpdatedState(nilai); var digeser by remember { mutableStateOf(false) }
    LaunchedEffect(nilai) { if (!digeser && letak.value.roundToInt() != nilai) letak.animateTo(nilai.toFloat(), spring(stiffness = 300f)) }
    LaunchedEffect(Unit) { snapshotFlow { letak.value.roundToInt().coerceIn(batas) }.collect { if (digeser && it != kini.value) { v.getar(); ubah(it) } } }
    val sela = with(androidx.compose.ui.platform.LocalDensity.current) { 11.dp.toPx() }; val hanyut = rememberSplineBasedDecay<Float>()
    Canvas(Modifier.fillMaxWidth().padding(top = 16.dp).height(78.dp).clearAndSetSemantics { }.draggable(rememberDraggableState { d -> lingkup.launch { letak.snapTo((letak.value - d / sela).coerceIn(batas.first.toFloat(), batas.last.toFloat())) } }, Orientation.Horizontal, onDragStarted = { digeser = true }, onDragStopped = { laju -> lingkup.launch { letak.updateBounds(batas.first.toFloat(), batas.last.toFloat()); letak.animateDecay(-laju / sela, hanyut); letak.animateTo(letak.value.roundToInt().toFloat(), spring(stiffness = 500f)); digeser = false } })) {
        val tengah = size.width / 2; val n0 = letak.value; val jangkau = (tengah / sela).toInt() + 2; for (n in (n0.toInt() - jangkau)..(n0.toInt() + jangkau)) if (n in batas) { val x = tengah + (n - n0) * sela; val pudar = (1 - abs(x - tengah) / tengah).coerceIn(0f, 1f); val t = if (n % 10 == 0) 32 else if (n % 5 == 0) 23 else 14; drawLine(w.tinta.copy(alpha = pudar * if (n % 10 == 0) .95f else .5f), Offset(x, 0f), Offset(x, t.dp.toPx()), 1.6.dp.toPx(), StrokeCap.Round); if (n % 10 == 0) { val s = tulis.measure("${n / 10}", gayaAngka); drawText(s, topLeft = Offset(x - s.size.width / 2, 42.dp.toPx()), alpha = pudar) } }
        drawLine(w.lampu, Offset(tengah, -4.dp.toPx()), Offset(tengah, 40.dp.toPx()), 2.6.dp.toPx(), StrokeCap.Round) } }

@Composable
private fun LaporanPdf(m: Milik) { val ctx = LocalContext.current; val lingkup = rememberCoroutineScope(); var ket by rememberSaveable { mutableStateOf("") }
    val simpan = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri -> if (uri != null) lingkup.launch { ket = withContext(Dispatchers.IO) { try { ctx.contentResolver.openOutputStream(uri, "wt")!!.use { Laporan(ctx, m).tulis(it) }; "tersimpan" } catch (e: Exception) { "gagal, coba lagi" } } } }
    Garis(); Baris(Ikon.Unduh, "Laporan PDF", kanan = ket) { ket = ""; simpan.launch("Laporan Rantang ${hariIni()}.pdf") } }
