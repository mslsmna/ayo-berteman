package id.temandiet

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * Rantang: kertas hangat, kartu putih, dan satu warna aksen hijau email seperti rantang lama.
 * Warna bata hanya untuk "sekarang" atau hal yang perlu tindakan. Kuning untuk data kedua (karbo, garis berat).
 */
class Warna(val gelap: Boolean) {
    private fun p(terang: Long, malam: Long) = Color(if (gelap) malam else terang)
    val latar = p(0xFFF6F4EF, 0xFF121412); val kartu = p(0xFFFFFFFF, 0xFF1C1E1B)
    val b1 = p(0xFFEEEBE4, 0xFF242723); val b2 = p(0xFFE2DED4, 0xFF2E322D); val b3 = p(0xFFD0CABC, 0xFF3C413B); val b4 = p(0xFFA29C8D, 0xFF5E645C); val b5 = p(0xFF6E695E, 0xFF878D84)
    val tinta = p(0xFF1C1B18, 0xFFECEBE6); val redup = p(0xFF67635A, 0xFFA4A49B); val garis = p(0x161C1B18, 0x1CECEBE6)
    val isi = p(0xFF2D6A4D, 0xFF8CCBA6); val diAtasIsi = p(0xFFFFFFFF, 0xFF0D2618); val isiLembut = p(0xFFE3EEE7, 0xFF1F3227)
    val lampu = p(0xFFC0502C, 0xFFF08B66); val kuning = p(0xFFAD7A12, 0xFFE4BA5C); val lampuLembut = p(0xFFF6E1D7, 0xFF3A2620)
    /** Alas gambar hidangan: pasir untuk lauk, hijau muda untuk minuman, oat, dan nasi. */
    val pasir = p(0xFFF0E5D2, 0xFF2C2A24); val sejuk = p(0xFFE1ECE4, 0xFF20302A)
    /** Manekin peraga: badan, sisi jauh, dan otot yang dilatih. */
    val badan = p(0xFF3A3D38, 0xFFD9D8D2); val jauh = p(0xFF9D9A91, 0xFF6F726B); val otot = p(0xFFD3962A, 0xFFE4BA5C); val besi = p(0xFF2D6A4D, 0xFF8CCBA6)
}
val LokalWarna = staticCompositionLocalOf { Warna(true) }
val Instrumen = FontFamily(Font(R.font.instrument_biasa, FontWeight.Normal), Font(R.font.instrument_sedang, FontWeight.Medium), Font(R.font.instrument_tebal, FontWeight.SemiBold), Font(R.font.instrument_miring, FontWeight.Normal, FontStyle.Italic), Font(R.font.instrument_miring_tebal, FontWeight.SemiBold, FontStyle.Italic))

@Composable
fun Tema(pilihan: String, isi: @Composable () -> Unit) {
    val gelap = when (pilihan) { "terang" -> false; "gelap" -> true; else -> isSystemInDarkTheme() }
    val w = remember(gelap) { Warna(gelap) }
    val skema = (if (gelap) darkColorScheme() else lightColorScheme()).copy(primary = w.tinta, onPrimary = w.latar, surface = w.kartu, onSurface = w.tinta, background = w.latar, onBackground = w.tinta, surfaceContainerLow = w.kartu, scrim = Color(0xFF0A0B0A))
    // Huruf HP yang sangat besar dibatasi, supaya jam dan angka tetap di satu baris.
    val d = LocalDensity.current; val padat = remember(d) { androidx.compose.ui.unit.Density(d.density, minOf(d.fontScale, 1.3f)) }
    MaterialTheme(skema) { CompositionLocalProvider(LokalWarna provides w, LocalDensity provides padat, content = isi) }
}
/** Lebar kolom yang ikut membesar bersama hurufnya. */
@Composable
fun lebar(dp: Int): Dp = (dp * maxOf(1f, LocalDensity.current.fontScale)).dp
/** Tulisan di bilah yang tempatnya terbatas: ukurannya tidak ikut huruf HP. */
@Composable
fun TeksTetap(t: String, ukuran: Int, tebal: Boolean, warna: Color, miring: Boolean = false) { val u = with(LocalDensity.current) { ukuran.dp.toSp() }; Text(t, style = gaya(ukuran, if (tebal) FontWeight.SemiBold else FontWeight.Normal, warna, miring).copy(fontSize = u, lineHeight = u * 1.4f), maxLines = 1, softWrap = false) }

/* ---- tulisan ---- */
private val Tengah = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
fun gaya(ukuran: Int, tebal: FontWeight = FontWeight.Normal, warna: Color, miring: Boolean = false, baris: Float = 1.4f) =
    TextStyle(warna, ukuran.sp, tebal, FontStyle.Normal, fontFamily = Instrumen, fontFeatureSettings = "tnum", lineHeight = (ukuran * baris).sp, lineHeightStyle = Tengah, letterSpacing = if (ukuran >= 19) (-.012).em else 0.em)
@Composable
fun Teks(t: String, modifier: Modifier = Modifier, ukuran: Int = 16, tebal: Boolean = false, warna: Color = LokalWarna.current.tinta, miring: Boolean = false, rata: TextAlign = TextAlign.Start, coret: Boolean = false, baris: Int = Int.MAX_VALUE) =
    Text(t, modifier, style = gaya(ukuran, if (tebal) FontWeight.SemiBold else FontWeight.Normal, warna, miring), textAlign = rata, textDecoration = if (coret) TextDecoration.LineThrough else null, maxLines = baris, overflow = TextOverflow.Ellipsis)
@Composable
fun Redup(t: String, modifier: Modifier = Modifier, ukuran: Int = 15, miring: Boolean = false, rata: TextAlign = TextAlign.Start, baris: Int = Int.MAX_VALUE) = Teks(t, modifier, ukuran, warna = LokalWarna.current.redup, miring = miring, rata = rata, baris = baris)
@Composable
fun Judul(t: String, modifier: Modifier = Modifier, ukuran: Int = 25, baris: Int = Int.MAX_VALUE) = Text(t, modifier.semantics { heading() }, style = gaya(ukuran, FontWeight.SemiBold, LokalWarna.current.tinta, baris = 1.18f), maxLines = baris)
/** Angka besar. Ukurannya dalam dp supaya tetap muat saat huruf HP diperbesar, dan mengecil sedikit kalau kolomnya sempit. Kerning dimatikan, karena titik di "1.703" jadi terjepit di antara angkanya. */
@Composable
fun Angka(t: String, modifier: Modifier = Modifier, ukuran: Int = 68, warna: Color = LokalWarna.current.tinta, rata: TextAlign = TextAlign.Start) {
    var muat by remember(t, ukuran) { mutableFloatStateOf(1f) }; val u = with(LocalDensity.current) { (ukuran * muat).dp.toSp() }
    Text(t, modifier, style = TextStyle(warna, u, FontWeight.Medium, fontFamily = Instrumen, letterSpacing = (-.02).em, lineHeight = u, lineHeightStyle = Tengah, fontFeatureSettings = if (ukuran < 40) "tnum" else "pnum, kern 0"), maxLines = 1, softWrap = false, textAlign = rata, onTextLayout = { if (it.didOverflowWidth && muat > .6f) muat -= .05f })
}
/** Angka yang berjalan ke nilai barunya. */
@Composable
fun angkaJalan(nilai: Int): Int { val v by animateIntAsState(nilai, tween(700, easing = FastOutSlowInEasing), label = "angka"); return v }
/** Berat ditulis seperti angka duga di peta laut: satuannya besar, persepuluhannya kecil di bawah. */
@Composable
fun AngkaBerat(kg: Double, ukuran: Int = 88) { val (a, b) = koma(kg).let { it.substringBefore(',') to it.substringAfter(',', "") }
    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = "${koma(kg)} kilogram" }) { Angka(a, Modifier.alignByBaseline(), ukuran); if (b.isNotEmpty()) Angka(",$b", Modifier.alignByBaseline(), (ukuran * .43f).toInt()); Redup("kg", Modifier.padding(start = 8.dp).alignByBaseline(), 17, miring = true) } }

/* ---- gerak dan sentuhan ---- */
fun View.getar(kuat: Boolean = false) { performHapticFeedback(if (!kuat) HapticFeedbackConstants.CLOCK_TICK else if (android.os.Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY) }
/** Bisa ditekan: mengecil sedikit di bawah jari, tanpa bercak. */
@Composable
fun Modifier.ketuk(ket: String? = null, aktif: Boolean = true, peran: Role = Role.Button, tekan: () -> Unit): Modifier {
    val sumber = remember { MutableInteractionSource() }; val turun by sumber.collectIsPressedAsState()
    val s by animateFloatAsState(if (turun) 1f else 0f, spring(stiffness = if (turun) 2200f else Spring.StiffnessMediumLow), label = "tekan")
    return this.graphicsLayer { scaleX = 1 - s * .03f; scaleY = 1 - s * .03f; alpha = 1 - s * .22f }.clickable(sumber, null, aktif, ket, peran, tekan)
}

/* ---- susunan ---- */
val TEPI = 22.dp
@Composable
fun Isi(modifier: Modifier = Modifier, isi: @Composable ColumnScope.() -> Unit) = Box(Modifier.fillMaxWidth(), Alignment.TopCenter) { Column(modifier.widthIn(max = 680.dp).fillMaxWidth().padding(horizontal = TEPI), content = isi) }
@Composable
fun Garis() = Box(Modifier.fillMaxWidth().height(1.dp).background(LokalWarna.current.garis))
/** Satu modul di layar: permukaan putih di atas kertas, sudut 22 dp. */
@Composable
fun Kartu(modifier: Modifier = Modifier, dalam: Dp = 18.dp, isi: @Composable ColumnScope.() -> Unit) = Column(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(LokalWarna.current.kartu).padding(horizontal = dalam, vertical = dalam - 2.dp), content = isi)
/** Label kecil di atas angka atau bagian. */
@Composable
fun Label(t: String, modifier: Modifier = Modifier, warna: Color = LokalWarna.current.redup) = Text(t, modifier.semantics { heading() }, style = gaya(13, FontWeight.SemiBold, warna).copy(letterSpacing = .02.em), maxLines = 1)
@Composable
fun KepalaBagian(judul: String, kanan: String = "", modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { Judul(judul, Modifier.weight(1f).alignByBaseline(), 20); if (kanan.isNotEmpty()) Redup(kanan, Modifier.alignByBaseline()) }
@Composable
fun Baris(ikon: ImageVector, teks: String, modifier: Modifier = Modifier, kanan: String = "", warna: Color = LokalWarna.current.tinta, panah: Boolean = true, tekan: () -> Unit) =
    Row(modifier.fillMaxWidth().ketuk(tekan = tekan).heightIn(min = 58.dp).padding(vertical = 8.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Icon(ikon, null, Modifier.size(23.dp), tint = if (warna == LokalWarna.current.tinta) LokalWarna.current.redup else warna)
        Teks(teks, Modifier.weight(1f), warna = warna); if (kanan.isNotEmpty()) Redup(kanan)
        if (panah) Icon(Ikon.Kanan, null, Modifier.size(18.dp), tint = LokalWarna.current.redup)
    }
/** Kalimat pendek yang membuka penjelasannya saat diketuk. */
@Composable
fun BarisPoin(p: Poin, awal: (@Composable () -> Unit)? = null, tebal: Boolean = false, warna: Color = LokalWarna.current.tinta) {
    var buka by rememberSaveable(p.pendek, p.awal) { mutableStateOf(false) }; val adaIsi = p.lengkap.trim('.') != p.pendek; val putar by animateFloatAsState(if (buka) 180f else 0f, label = "panah")
    Row(Modifier.fillMaxWidth().heightIn(min = 54.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        awal?.invoke()
        Column(Modifier.weight(1f).animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)).then(if (adaIsi) Modifier.ketuk { buka = !buka }.semantics { stateDescription = if (buka) "terbuka" else "tertutup" } else Modifier).padding(vertical = 12.dp)) {
            Teks(p.pendek, tebal = tebal, warna = warna); if (buka) Redup(p.lengkap, Modifier.padding(top = 5.dp))
        }
        if (adaIsi) Icon(Ikon.Bawah, null, Modifier.size(18.dp).rotate(putar), tint = LokalWarna.current.redup)
    }
}
/** Tanda centang yang tergambar sendiri saat dipilih. */
@Composable
fun Centangan(ya: Boolean, ukuran: Dp = 26.dp) { val w = LokalWarna.current; val v by animateFloatAsState(if (ya) 1f else 0f, spring(dampingRatio = .75f, stiffness = Spring.StiffnessMediumLow), label = "centang"); val ukur = remember { PathMeasure() }
    Canvas(Modifier.size(ukuran)) { val t = 1.6.dp.toPx(); val r = size.minDimension / 2
        drawCircle(w.b4, r - t / 2, style = Stroke(t)); if (v > 0) drawCircle(w.isi, r * v.coerceIn(0f, 1.05f))
        val j = Path().apply { moveTo(size.width * .29f, size.height * .52f); lineTo(size.width * .44f, size.height * .67f); lineTo(size.width * .72f, size.height * .36f) }; ukur.setPath(j, false)
        val sebagian = Path(); ukur.getSegment(0f, ukur.length * ((v - .35f) / .65f).coerceIn(0f, 1f), sebagian); if (v > .35f) drawPath(sebagian, w.diAtasIsi, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
@Composable
fun BarisCek(p: Poin, ya: Boolean, ubah: (Boolean) -> Unit) { val v = LocalView.current
    BarisPoin(p, { Box(Modifier.ketuk(peran = Role.Checkbox) { v.getar(!ya); ubah(!ya) }.semantics { contentDescription = p.pendek; toggleableState = if (ya) ToggleableState.On else ToggleableState.Off }.size(46.dp), Alignment.CenterStart) { Centangan(ya) } }, warna = if (ya) LokalWarna.current.redup else LokalWarna.current.tinta) }

/* ---- kendali ---- */
@Composable
fun Tombol(teks: String, modifier: Modifier = Modifier, utama: Boolean = false, aktif: Boolean = true, ikon: ImageVector? = null, tekan: () -> Unit) { val w = LokalWarna.current
    Row(modifier.ketuk(aktif = aktif, tekan = tekan).clip(RoundedCornerShape(16.dp)).background(if (utama) w.isi else w.b1).heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp).graphicsLayer { alpha = if (aktif) 1f else .4f }, Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        if (ikon != null) Icon(ikon, null, Modifier.size(20.dp), tint = if (utama) w.diAtasIsi else w.tinta); Teks(teks, tebal = true, warna = if (utama) w.diAtasIsi else w.tinta, rata = TextAlign.Center) } }
@Composable
fun TombolBulat(ikon: ImageVector, ket: String, modifier: Modifier = Modifier, ukuran: Dp = 54.dp, utama: Boolean = false, aktif: Boolean = true, isi: Color? = null, tekan: () -> Unit) { val w = LokalWarna.current
    Box(modifier.ketuk(ket, aktif, tekan = tekan).size(ukuran).clip(CircleShape).background(isi ?: if (utama) w.isi else w.b1), Alignment.Center) { Icon(ikon, ket, Modifier.size(ukuran * (if (ukuran > 60.dp) .42f else .43f)), tint = if (utama) w.diAtasIsi else if (aktif) w.tinta else w.redup.copy(alpha = .5f)) } }
@Composable
fun TombolTeks(teks: String, modifier: Modifier = Modifier, warna: Color = LokalWarna.current.redup, tekan: () -> Unit) = Box(modifier.ketuk(tekan = tekan).heightIn(min = 48.dp), Alignment.CenterStart) { Teks(teks, tebal = true, warna = warna) }
/** Pilihan berjajar. Penandanya bergeser ke pilihan yang diketuk. */
@Composable
fun <T> Pilihan(isi: List<Pair<T, String>>, kini: T, modifier: Modifier = Modifier, pilih: (T) -> Unit) { val w = LokalWarna.current; val letak by animateFloatAsState(isi.indexOfFirst { it.first == kini }.coerceAtLeast(0).toFloat(), spring(dampingRatio = .85f, stiffness = 420f), label = "pilihan"); val v = LocalView.current
    Box(modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(23.dp)).background(w.b1)) {
        // Belum ada yang dipilih, misalnya gender di profil yang masih kosong: penandanya belum tampil.
        if (isi.any { it.first == kini }) Canvas(Modifier.matchParentSize()) { val l = size.width / isi.size; val j = 3.dp.toPx(); drawRoundRect(w.kartu, Offset(l * letak + j, j), androidx.compose.ui.geometry.Size(l - 2 * j, size.height - 2 * j), androidx.compose.ui.geometry.CornerRadius(size.height / 2)) }
        Row(Modifier.fillMaxWidth().fillMaxHeight()) { isi.forEach { (k, t) -> Box(Modifier.weight(1f).fillMaxHeight().ketuk(peran = Role.Tab) { if (k != kini) { v.getar(); pilih(k) } }, Alignment.Center) { TeksTetap(t, 15, k == kini, if (k == kini) w.tinta else w.redup) } } } } }
@Composable
fun AngkaKecil(angka: String, kata: String, modifier: Modifier = Modifier, ukuran: Int = 27) = Column(modifier.semantics(mergeDescendants = true) { }) { Angka(angka, ukuran = ukuran); Box(Modifier.padding(top = 3.dp)) { if (' ' in kata) Redup(kata, ukuran = 14, miring = true, baris = 2) else TeksTetap(kata, 14, false, LokalWarna.current.redup, miring = true) } }
@Composable
fun Batang(bagian: Float, modifier: Modifier = Modifier, warna: Color = LokalWarna.current.isi) { val w = LokalWarna.current; val v by animateFloatAsState(bagian.coerceIn(0f, 1f), tween(700, easing = FastOutSlowInEasing), label = "batang")
    Canvas(modifier.fillMaxWidth().height(3.dp)) { val r = androidx.compose.ui.geometry.CornerRadius(size.height / 2); drawRoundRect(w.b2, cornerRadius = r); if (v > 0) drawRoundRect(warna, size = androidx.compose.ui.geometry.Size(size.width * v, size.height), cornerRadius = r) } }
/** Susunan gizi satu masakan: panjangnya mengikuti kalori dari protein, karbo, dan lemak. */
@Composable
fun BatangGizi(p: Int, k: Int, l: Int, modifier: Modifier = Modifier, tinggi: Dp = 4.dp) { val w = LokalWarna.current
    Row(modifier.fillMaxWidth().height(tinggi).clearAndSetSemantics { }, Arrangement.spacedBy(2.dp)) { listOf(p * 4 to w.isi, k * 4 to w.kuning, l * 9 to w.b5).filter { it.first > 0 }.forEach { (v, c) -> Box(Modifier.weight(v.toFloat()).fillMaxHeight().background(c, RoundedCornerShape(2.dp))) } } }
@Composable
fun Isian(label: String, nilai: String, ubah: (String) -> Unit, modifier: Modifier = Modifier, contoh: String = "", jenis: KeyboardType = KeyboardType.Text, baris: Int = 1, selesai: (() -> Unit)? = null, salah: Boolean = false) {
    val w = LokalWarna.current; val sumber = remember { MutableInteractionSource() }; val fokus by sumber.collectIsFocusedAsState(); val b = RoundedCornerShape(14.dp)
    Column(modifier, Arrangement.spacedBy(7.dp)) {
        Redup(label, Modifier.clearAndSetSemantics { }, 14)
        BasicTextField(nilai, ubah, Modifier.fillMaxWidth().semantics { contentDescription = label }, textStyle = gaya(18, FontWeight.Medium, w.tinta, baris = 1.35f), singleLine = baris == 1, minLines = baris, maxLines = maxOf(baris, 1),
            keyboardOptions = KeyboardOptions(keyboardType = jenis, imeAction = if (baris == 1) ImeAction.Done else ImeAction.Default), keyboardActions = KeyboardActions(onDone = { selesai?.invoke(); defaultKeyboardAction(ImeAction.Done) }), interactionSource = sumber, cursorBrush = SolidColor(w.isi),
            decorationBox = { dalam -> Box(Modifier.background(w.b1, b).border(1.5.dp, if (salah) w.lampu else if (fokus) w.isi else Color.Transparent, b).heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 12.dp), if (baris == 1) Alignment.CenterStart else Alignment.TopStart) { if (nilai.isEmpty()) Redup(contoh, ukuran = 16); dalam() } })
    }
}
/** Isian yang tersimpan sambil diketik. Tulisannya baru dirapikan setelah kolomnya ditinggalkan, supaya kursor tidak melompat. */
@Composable
fun IsianSimpan(label: String, nilai: String, jenis: KeyboardType, modifier: Modifier = Modifier, contoh: String = "", simpan: (String) -> Unit) {
    var t by rememberSaveable { mutableStateOf(nilai) }; var fokus by remember { mutableStateOf(false) }; val pengatur = androidx.compose.ui.platform.LocalFocusManager.current
    androidx.compose.runtime.LaunchedEffect(nilai, fokus) { if (!fokus) t = nilai }
    Isian(label, t, { t = it; simpan(it) }, modifier.onFocusChanged { fokus = it.hasFocus }, contoh, jenis, selesai = { pengatur.clearFocus() })
}
/** Ikon makanan dalam lingkaran. */
@Composable
fun Cap(ikon: ImageVector, ukuran: Dp = 46.dp, latar: Color = LokalWarna.current.b1, redup: Boolean = false, modifier: Modifier = Modifier) = Box(modifier.size(ukuran).background(latar, CircleShape), Alignment.Center) { Icon(ikon, null, Modifier.size(ukuran * .56f), tint = LokalWarna.current.tinta.copy(alpha = if (redup) .38f else 1f)) }
@Composable
fun Celah(t: Dp) = Box(Modifier.width(1.dp).height(t))

/* ---- gambar hidangan ---- */
private val GAMBAR_MAKAN = mapOf("ikan" to R.drawable.makan_ikan, "tuna" to R.drawable.makan_ikan, "cakalang" to R.drawable.makan_ikan, "ayam" to R.drawable.makan_ayam, "udang" to R.drawable.makan_udang, "sapi" to R.drawable.makan_sapi,
    "tahu" to R.drawable.makan_tahu, "telur" to R.drawable.makan_telur, "orak" to R.drawable.makan_orak, "oat" to R.drawable.makan_oat, "shake" to R.drawable.makan_shake, "smoothie" to R.drawable.makan_smoothie, "tonik" to R.drawable.makan_tonik,
    "teh" to R.drawable.makan_teh, "puding" to R.drawable.makan_puding, "kopi" to R.drawable.makan_kopi, "sambal" to R.drawable.makan_sambal, "bumbu" to R.drawable.makan_bumbu, "nasi" to R.drawable.makan_nasi, "luar" to R.drawable.makan_luar)
private val SEJUK = setOf("oat", "shake", "smoothie", "tonik", "teh", "puding", "kopi", "nasi")
/** Warna alas untuk gambar hidangan ini. */
@Composable
fun alasHidangan(nama: String): Color { val w = LokalWarna.current; return if (kunciGambar(nama) in SEJUK) w.sejuk else w.pasir }
/** Gambar hidangan di atas alas bersudut. Bahan tanpa gambar memakai ikon garis. */
@Composable
fun Hidangan(nama: String, ukuran: Dp, modifier: Modifier = Modifier, redup: Boolean = false, sudut: Dp = ukuran * .28f) { val w = LokalWarna.current; val g = GAMBAR_MAKAN[kunciGambar(nama)]
    Box(modifier.size(ukuran).clip(RoundedCornerShape(sudut)).background(alasHidangan(nama)).graphicsLayer { alpha = if (redup) .45f else 1f }, Alignment.Center) {
        if (g != null) Image(painterResource(g), null, Modifier.fillMaxSize(.84f)) else Icon(Ikon.makanan(nama), null, Modifier.size(ukuran * .5f), tint = w.tinta) } }
/** Gambar hidangan selebar kartu, untuk kepala resep dan hidangan berikutnya. */
@Composable
fun SampulHidangan(nama: String, modifier: Modifier = Modifier, tinggi: Dp = 168.dp, isi: @Composable BoxScope.() -> Unit = {}) { val g = GAMBAR_MAKAN[kunciGambar(nama)]
    Box(modifier.fillMaxWidth().height(tinggi).background(alasHidangan(nama))) { if (g != null) Image(painterResource(g), null, Modifier.align(Alignment.Center).size(tinggi * .9f)) else Icon(Ikon.makanan(nama), null, Modifier.align(Alignment.Center).size(tinggi * .4f), tint = LokalWarna.current.tinta); isi() } }
/** Penanda kecil berbentuk pil: kapan, berapa, atau status. */
@Composable
fun Pil(t: String, modifier: Modifier = Modifier, latar: Color = LokalWarna.current.b1, warna: Color = LokalWarna.current.tinta) = Box(modifier.clip(RoundedCornerShape(50)).background(latar).padding(horizontal = 11.dp, vertical = 5.dp)) { TeksTetap(t, 13, true, warna) }
/** Angka dengan keterangan di bawahnya, untuk deretan dua sampai empat angka. */
@Composable
fun AngkaLabel(angka: String, kata: String, modifier: Modifier = Modifier, ukuran: Int = 22, warna: Color = LokalWarna.current.tinta) = Column(modifier.semantics(mergeDescendants = true) { }) { Angka(angka, ukuran = ukuran, warna = warna); Teks(kata, Modifier.padding(top = 2.dp), 13, warna = LokalWarna.current.redup, baris = 1) }
