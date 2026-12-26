package id.temandiet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Kuning kuah kunyit untuk papan atas, biru punggung cakalang untuk aksi, merah cabai hanya untuk hal yang perlu diperhatikan. */
class Warna(val gelap: Boolean) {
    private fun p(terang: Long, gelapnya: Long) = Color(if (gelap) gelapnya else terang)
    val latar = p(0xFFFFFFFF, 0xFF10181A); val lapis = p(0xFFFFFFFF, 0xFF1A2527); val tinta = p(0xFF14252B, 0xFFE8EFEE); val redup = p(0xFF526469, 0xFFA3B3B5)
    val garis = p(0xFFD9E0E0, 0xFF2E3C3F); val papan = p(0xFFF8C62B, 0xFF3D3105); val diPapan = p(0xFF14252B, 0xFFFFE7A0); val papan2 = p(0xFFDFA900, 0xFF665310)
    val aksi = p(0xFF0E4A5C, 0xFF7CC8DA); val diAksi = p(0xFFFFFFFF, 0xFF08222B); val tipis = p(0xFFFDF2CC, 0xFF2A2611); val cabai = p(0xFFB92C1A, 0xFFFF8570)
}
val LokalWarna = staticCompositionLocalOf { Warna(false) }
/** Benar kalau sedang di atas papan kuning, supaya teks dan tombol ikut warnanya. */
val LokalPapan = staticCompositionLocalOf { false }

val Sofia = FontFamily(Font(R.font.sofia, FontWeight.Normal), Font(R.font.sofia_sedang, FontWeight.SemiBold), Font(R.font.sofia_tebal, FontWeight.Bold))
val Rapat = FontFamily(Font(R.font.sofia_rapat, FontWeight.ExtraBold))

@Composable
fun Tema(pilihan: String, isi: @Composable () -> Unit) {
    val gelap = when (pilihan) { "terang" -> false; "gelap" -> true; else -> isSystemInDarkTheme() }
    val w = remember(gelap) { Warna(gelap) }
    val skema = (if (gelap) darkColorScheme() else lightColorScheme()).copy(primary = w.aksi, onPrimary = w.diAksi, surface = w.lapis, onSurface = w.tinta, background = w.latar, onBackground = w.tinta, surfaceContainerLow = w.lapis)
    MaterialTheme(skema) { CompositionLocalProvider(LokalWarna provides w, content = isi) }
}
private val Tengah = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
private fun gaya(ukuran: Int, tebal: FontWeight, warna: Color, baris: Float) = TextStyle(warna, ukuran.sp, tebal, fontFamily = Sofia, fontFeatureSettings = "tnum", lineHeight = (ukuran * baris).sp, lineHeightStyle = Tengah)

@Composable
fun warnaTeks(redup: Boolean = false): Color { val w = LokalWarna.current; return if (LokalPapan.current) w.diPapan else if (redup) w.redup else w.tinta }
@Composable
fun Teks(t: String, modifier: Modifier = Modifier, ukuran: Int = 17, tebal: Boolean = false, warna: Color = warnaTeks(), rata: TextAlign = TextAlign.Start, coret: Boolean = false, baris: Int = Int.MAX_VALUE) =
    Text(t, modifier, style = gaya(ukuran, if (tebal) FontWeight.Bold else FontWeight.Normal, warna, 1.42f), textAlign = rata, textDecoration = if (coret) TextDecoration.LineThrough else null, maxLines = baris)
@Composable
fun Teks(t: AnnotatedString, modifier: Modifier = Modifier, warna: Color = warnaTeks()) = Text(t, modifier, style = gaya(17, FontWeight.Normal, warna, 1.42f))
@Composable
fun Redup(t: String, modifier: Modifier = Modifier, rata: TextAlign = TextAlign.Start) = Teks(t, modifier, 15, warna = warnaTeks(true), rata = rata)
/** Judul dan angka memakai huruf rapat. Ukuran di atas 40 dihitung dalam dp supaya angka besar tetap muat saat huruf HP diperbesar. */
@Composable
fun Judul(t: String, modifier: Modifier = Modifier, ukuran: Int = 27, warna: Color = warnaTeks(), kepala: Boolean = ukuran < 40, rata: TextAlign = TextAlign.Start, baris: Int = Int.MAX_VALUE) {
    val u = if (ukuran > 40) with(LocalDensity.current) { ukuran.dp.toSp() } else ukuran.sp
    Text(t, if (kepala) modifier.semantics { heading() } else modifier, style = TextStyle(warna, u, FontWeight.ExtraBold, fontFamily = Rapat, fontFeatureSettings = "tnum", lineHeight = u * (if (ukuran > 40) .9f else 1.1f), lineHeightStyle = Tengah, letterSpacing = if (ukuran > 40) (-.02f * ukuran).sp / 2 else 0.sp), textAlign = rata, maxLines = baris, softWrap = baris > 1)
}
fun tebalLalu(tebal: String, sisa: String) = buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(tebal) }; append(sisa) }

/* ---- susunan halaman ---- */
/** Papan kuning selebar layar, satu per halaman. */
@Composable
fun Papan(modifier: Modifier = Modifier, isi: @Composable ColumnScope.() -> Unit) {
    val w = LokalWarna.current
    Box(modifier.fillMaxWidth().background(w.papan), Alignment.TopCenter) { CompositionLocalProvider(LokalPapan provides true) { Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 16.dp), content = isi) } }
}
@Composable
fun Isi(isi: @Composable ColumnScope.() -> Unit) = Box(Modifier.fillMaxWidth(), Alignment.TopCenter) { Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 16.dp).padding(top = 6.dp, bottom = 28.dp), content = isi) }
@Composable
fun Garis() = Box(Modifier.fillMaxWidth().height(1.dp).background(LokalWarna.current.garis))
/** Bagian isi dipisah garis, bukan kartu. */
@Composable
fun Bagian(pertama: Boolean = false, isi: @Composable ColumnScope.() -> Unit) { if (!pertama) Garis(); Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), Arrangement.spacedBy(8.dp), content = isi) }
@Composable
fun KepalaBagian(judul: String, kanan: String) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { Judul(judul, Modifier.weight(1f).alignByBaseline()); Redup(kanan, Modifier.alignByBaseline()) }
@Composable
fun Lipat(kunci: String, buka: Boolean = false, kanan: (@Composable () -> Unit)? = null, garis: Boolean = true, judul: @Composable ColumnScope.() -> Unit, isi: @Composable ColumnScope.() -> Unit) {
    var terbuka by rememberSaveable(kunci) { mutableStateOf(buka) }
    if (garis) Garis()
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { terbuka = !terbuka }.semantics { stateDescription = if (terbuka) "terbuka" else "tertutup" }.heightIn(min = 60.dp).padding(vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f), content = judul); kanan?.invoke()
        Icon(Gambar.Panah, null, Modifier.size(20.dp).rotate(if (terbuka) 180f else 0f), tint = LokalWarna.current.redup)
    }
    if (terbuka) Column(Modifier.fillMaxWidth().padding(bottom = 18.dp), Arrangement.spacedBy(8.dp), content = isi)
}
@Composable
fun Butir(daftar: List<String>, nomor: Boolean = false) = Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
    daftar.forEachIndexed { i, t -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { if (nomor) Teks("${i + 1}.", Modifier.widthIn(min = 20.dp), tebal = true) else Box(Modifier.padding(top = 10.dp, start = 2.dp).size(5.dp).background(warnaTeks(true), RoundedCornerShape(3.dp))); Teks(t, Modifier.weight(1f)) } }
}
/** Tabel dua atau tiga kolom dengan garis tipis di antaranya. */
@Composable
fun Tabel(baris: List<List<String>>, lebar: List<Float>, kepala: Boolean = false, tebalKolom: Int = -1, redupKolom: Int = -1, tebalBaris: Int = -1) = Column {
    baris.forEachIndexed { i, b -> if (i > 0) Garis()
        Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), Arrangement.spacedBy(10.dp)) { b.forEachIndexed { k, t -> if (kepala && i == 0 || k == redupKolom) Redup(t, Modifier.weight(lebar[k])) else Teks(t, Modifier.weight(lebar[k]), 16, tebal = k == tebalKolom || i == tebalBaris && k == 0) } }
    }
}

/* ---- kendali ---- */
@Composable
fun Tombol(teks: String, modifier: Modifier = Modifier, utama: Boolean = false, aktif: Boolean = true, tekan: () -> Unit) {
    val w = LokalWarna.current; val papan = LokalPapan.current; val bentuk = RoundedCornerShape(8.dp)
    val isi = if (!utama) Color.Transparent else if (papan) w.diPapan else w.aksi; val tinta = if (utama) (if (papan) w.papan else w.diAksi) else if (papan) w.diPapan else w.tinta
    Box(modifier.alpha(if (aktif) 1f else .38f).clip(bentuk).background(isi).then(if (utama) Modifier else Modifier.border(BorderStroke(1.5.dp, if (papan) w.diPapan else w.redup), bentuk))
        .clickable(enabled = aktif, role = Role.Button, onClick = tekan).heightIn(min = 50.dp).padding(horizontal = 14.dp, vertical = 8.dp), Alignment.Center) { Teks(teks, tebal = true, warna = tinta, rata = TextAlign.Center) }
}
@Composable
fun TombolPolos(teks: String, tekan: () -> Unit) = Box(Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button, onClick = tekan).heightIn(min = 48.dp), Alignment.CenterStart) {
    Text(teks, style = gaya(17, FontWeight.Bold, if (LokalPapan.current) LokalWarna.current.diPapan else LokalWarna.current.aksi, 1.4f), textDecoration = if (LokalPapan.current) TextDecoration.Underline else null) }
@Composable
fun KotakCentang(ya: Boolean, ukuran: Dp = 26.dp) { val w = LokalWarna.current; val b = RoundedCornerShape(6.dp)
    Box(Modifier.size(ukuran).background(if (ya) w.aksi else Color.Transparent, b).border(2.dp, if (ya) w.aksi else w.redup, b), Alignment.Center) { if (ya) Icon(Gambar.Cek, null, Modifier.size(ukuran * .66f), tint = w.diAksi) } }
@Composable
fun Centang(ya: Boolean, ubah: (Boolean) -> Unit, modifier: Modifier = Modifier, isi: @Composable RowScope.() -> Unit) =
    Row(modifier.toggleable(ya, role = Role.Checkbox, onValueChange = ubah).heightIn(min = 48.dp).padding(vertical = 6.dp), Arrangement.spacedBy(12.dp), Alignment.Top) { KotakCentang(ya); isi() }
@Composable
fun Centang(teks: String, ya: Boolean, coret: Boolean = true, ubah: (Boolean) -> Unit) = Centang(ya, ubah, Modifier.fillMaxWidth()) { Teks(teks, Modifier.weight(1f), warna = if (ya && coret) LokalWarna.current.redup else warnaTeks(), coret = ya && coret) }
@Composable
fun Isian(label: String, nilai: String, ubah: (String) -> Unit, modifier: Modifier = Modifier, contoh: String = "", jenis: KeyboardType = KeyboardType.Text, baris: Int = 1, selesai: (() -> Unit)? = null, salah: Boolean = false) {
    val w = LokalWarna.current; val sumber = remember { MutableInteractionSource() }; val fokus by sumber.collectIsFocusedAsState(); val b = RoundedCornerShape(8.dp)
    Column(modifier, Arrangement.spacedBy(5.dp)) {
        Teks(label, Modifier.clearAndSetSemantics { }, 15, tebal = true)
        BasicTextField(nilai, ubah, Modifier.fillMaxWidth().semantics { contentDescription = label }, textStyle = gaya(17, FontWeight.Normal, w.tinta, 1.35f), singleLine = baris == 1, minLines = baris, maxLines = maxOf(baris, 1),
            keyboardOptions = KeyboardOptions(keyboardType = jenis, imeAction = if (baris == 1) ImeAction.Done else ImeAction.Default), keyboardActions = KeyboardActions(onDone = { selesai?.invoke(); defaultKeyboardAction(ImeAction.Done) }), interactionSource = sumber, cursorBrush = SolidColor(w.aksi),
            decorationBox = { dalam -> Box(Modifier.background(w.lapis, b).border(if (fokus || salah) 2.5.dp else 1.5.dp, if (salah) w.cabai else if (fokus) w.aksi else w.redup, b).heightIn(min = 50.dp).padding(horizontal = 12.dp, vertical = 10.dp), if (baris == 1) Alignment.CenterStart else Alignment.TopStart) { if (nilai.isEmpty()) Teks(contoh, warna = w.redup); dalam() } })
    }
}
@Composable
fun Batang(bagian: Float, modifier: Modifier = Modifier) { val w = LokalWarna.current; val papan = LokalPapan.current; val b = RoundedCornerShape(3.dp)
    Box(modifier.fillMaxWidth().height(6.dp).background(if (papan) w.papan2 else w.garis, b)) { if (bagian > 0) Box(Modifier.fillMaxWidth(bagian.coerceIn(0f, 1f)).fillMaxHeight().background(if (papan) w.diPapan else w.aksi, b)) } }

/** Baris kecil dengan ikon di kiri. Seluruh barisnya bisa diketuk. */
@Composable
fun Baris(ikon: ImageVector, teks: String, modifier: Modifier = Modifier, kanan: String = "", warna: Color = LokalWarna.current.tinta, panah: Boolean = true, tekan: () -> Unit) =
    Row(modifier.fillMaxWidth().clickable(role = Role.Button, onClick = tekan).heightIn(min = 60.dp).padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Icon(ikon, null, Modifier.size(24.dp), tint = if (warna == LokalWarna.current.tinta) LokalWarna.current.aksi else warna)
        Teks(teks, Modifier.weight(1f), tebal = true, warna = warna); if (kanan.isNotEmpty()) Redup(kanan)
        if (panah) Icon(Gambar.Kanan, null, Modifier.size(18.dp), tint = LokalWarna.current.redup)
    }
/** Kalimat pendek yang membuka penjelasannya saat diketuk. */
@Composable
fun BarisPoin(p: Poin, awal: (@Composable () -> Unit)? = null, tebal: Boolean = true, warna: Color = LokalWarna.current.tinta) {
    var buka by rememberSaveable(p.pendek, p.awal) { mutableStateOf(false) }; val adaIsi = p.lengkap.trim('.') != p.pendek
    Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(vertical = 4.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        awal?.invoke()
        Column(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).then(if (adaIsi) Modifier.clickable(role = Role.Button) { buka = !buka }.semantics { stateDescription = if (buka) "terbuka" else "tertutup" } else Modifier).padding(vertical = 8.dp)) {
            Teks(p.pendek, tebal = tebal, warna = warna); if (buka) Teks(p.lengkap, Modifier.padding(top = 4.dp), 16, warna = LokalWarna.current.redup)
        }
        if (adaIsi) Icon(Gambar.Panah, null, Modifier.size(18.dp).rotate(if (buka) 180f else 0f), tint = LokalWarna.current.garis)
    }
}
@Composable
fun BarisCek(p: Poin, ya: Boolean, ubah: (Boolean) -> Unit) = BarisPoin(p, { Box(Modifier.toggleable(ya, role = Role.Checkbox, onValueChange = ubah).semantics { contentDescription = p.pendek }.size(48.dp), Alignment.CenterStart) { KotakCentang(ya) } }, warna = if (ya) LokalWarna.current.redup else LokalWarna.current.tinta)
/** Pilihan pendek berjajar, seperti Bahan dan Masak. */
@Composable
fun <T> Pilihan(isi: List<Pair<T, String>>, kini: T, modifier: Modifier = Modifier, pilih: (T) -> Unit) { val w = LokalWarna.current; val b = RoundedCornerShape(10.dp)
    Row(modifier.fillMaxWidth().clip(b).background(w.tipis).padding(3.dp)) { isi.forEach { (k, t) -> val ya = k == kini
        Box(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (ya) w.aksi else Color.Transparent).selectable(ya, role = Role.Tab) { pilih(k) }.heightIn(min = 44.dp), Alignment.Center) { Teks(t, ukuran = 16, tebal = true, warna = if (ya) w.diAksi else w.tinta) } } }
}
/** Angka besar dengan satu kata di bawahnya. */
@Composable
fun AngkaKecil(angka: String, kata: String, modifier: Modifier = Modifier, ukuran: Int = 24) = Column(modifier.semantics(mergeDescendants = true) { }) { Judul(angka, ukuran = ukuran, kepala = false, baris = 1); Redup(kata) }

/* ---- ikon garis ---- */
object Gambar {
    private fun garis(d: String, tebal: Float = 2f) = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(addPathNodes(d), stroke = SolidColor(Color.Black), strokeLineWidth = tebal, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round).build()
    val Rumah = garis("M3 12l9-8 9 8M5 10v10h14V10"); val Program = garis("M6 4h12v16H6zM9 8h6M9 12h6M9 16h3"); val Latihan = garis("M6 9v6M18 9v6M3 11v2M21 11v2M6 12h12"); val Progres = garis("M4 19V9m6 10V5m6 14v-7m4 7H2")
    val Tambah = garis("M12 6v12M6 12h12", 2.5f); val Panah = garis("M6 9l6 6 6-6"); val Cek = garis("M5 12l5 5 9-10", 3.5f)
    val Timbang = garis("M4 4h16v16H4zM7.5 9.5a6 6 0 0 1 9 0L14 12h-4z"); val Gelas = garis("M6 3h12l-1.5 17a1.5 1.5 0 0 1-1.5 1.4H9a1.5 1.5 0 0 1-1.5-1.4z"); val Lingkar = garis("M3 12h18M6 8l-3 4 3 4M18 8l3 4-3 4")
    val Kanan = garis("M9 6l6 6-6 6"); val Kembali = garis("M19 12H5M11 6l-6 6 6 6", 2.5f); val Kurang = garis("M6 12h12", 2.5f); val Panci = garis("M5 10h14v7a3 3 0 0 1-3 3H8a3 3 0 0 1-3-3zM3 10h18M9 6.500c0-1.500 1.500-1.500 1.500-3M14 6.500c0-1.500 1.500-1.500 1.500-3")
    val Salju = garis("M12 3v18M4.200 7.500l15.600 9M19.800 7.500l-15.600 9M9.500 4.500L12 7l2.500-2.500M9.500 19.500L12 17l2.500 2.500"); val Tetes = garis("M12 3.500c4 5 6.500 7.800 6.500 11a6.500 6.500 0 0 1-13 0c0-3.200 2.500-6 6.500-11z"); val Keranjang = garis("M3 4h2.500l2.200 11h10l2.300-8H6.300M9.500 19.500h.01M16.500 19.500h.01", 2.2f)
    val Jam = garis("M12 3.500a8.500 8.500 0 1 0 0 17a8.500 8.500 0 1 0 0-17zM12 7.500V12l3 2"); val Tanda = garis("M6 3.500h12V21l-6-4.500L6 21z"); val Orang = garis("M8.500 8a3.500 3.500 0 1 0 7 0a3.500 3.500 0 1 0-7 0zM5 20.500c.5-4 3-6 7-6s6.500 2 7 6"); val Segar = garis("M19.500 12a7.500 7.500 0 1 1-2.300-5.400M19.500 3.500v4h-4"); val Salin = garis("M8 8h12v12H8zM16 8V4H4v12h4")
    val Tangga = garis("M3 20h5v-5h5v-5h5V5h3"); val Hati = garis("M12 20s-7.500-4.700-7.500-10.200A4.300 4.300 0 0 1 12 7.200a4.300 4.300 0 0 1 7.500 2.600C19.500 15.300 12 20 12 20z"); val Awas = garis("M12 4L2.500 20h19zM12 10v4.500M12 17.200v.01"); val Gelasan = garis("M6 5h12l-1.500 14.500h-9zM6.700 11h10.600"); val Info = garis("M12 3.500a8.500 8.500 0 1 0 0 17a8.500 8.500 0 1 0 0-17zM12 11v5M12 7.800v.01"); val Buku = garis("M4 5c3-1.500 6-1 8 .5v14c-2-1.500-5-2-8-.5zM20 5c-3-1.500-6-1-8 .5v14c2-1.500 5-2 8-.5z")
    val Kotak = garis("M4 7l8-4 8 4v10l-8 4-8-4zM4 7l8 4 8-4M12 11v10"); val Unduh = garis("M12 4v11m0 0l-4-4m4 4l4-4M5 20h14")
    val Atur = garis("M9 12a3 3 0 1 0 6 0a3 3 0 1 0-6 0zM19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z")
}
fun Modifier.onFokus(berubah: (Boolean) -> Unit) = onFocusChanged { berubah(it.hasFocus) }
