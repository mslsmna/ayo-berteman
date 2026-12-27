package id.ayoberteman

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Aturan tampilan: yang bisa ditekan selalu timbul (tepi bawah tebal), yang tidak bisa ditekan selalu rata. */
class Warna(gelap: Boolean) {
    val halaman = if (gelap) Color(0xFF122830) else Color(0xFFFFFBF5)
    val tipis = if (gelap) Color(0xFF1D3A44) else Color(0xFFF3ECE1)
    val tepi = if (gelap) Color(0xFF0A1A20) else Color(0xFFD8C9B2)
    val garis = if (gelap) Color(0xFF2C4A54) else Color(0xFFE9E0D2)
    val tinta = if (gelap) Color(0xFFEEF6F6) else Color(0xFF1E2B33)
    val tinta2 = if (gelap) Color(0xFFA9C0C6) else Color(0xFF5A666E)
    val daun = if (gelap) Color(0xFF7FD094) else Color(0xFF23733D)
    val daunTipis = if (gelap) Color(0xFF1C4430) else Color(0xFFDCF1E0)
    val laut = if (gelap) Color(0xFF0C3745) else Color(0xFF1F7F95)
    val laut2 = if (gelap) Color(0xFF144858) else Color(0xFF3896AB)
    val papan = if (gelap) Color(0xFF1F4238) else Color(0xFF2D5A4C)
    val langit = if (gelap) Color(0xFF17414E) else Color(0xFFBFE3EC)
    val kuningLuas = if (gelap) Color(0xFF5C4508) else Color(0xFFFFD257)
    val meja = if (gelap) Color(0xFF4A3420) else Color(0xFFD2A26A)
    companion object {
        val Merah = Color(0xFFD53A2F); val MerahTepi = Color(0xFFA92E25); val Kuning = Color(0xFFFFC93C); val KuningTepi = Color(0xFFD59A10)
        val Gelap = Color(0xFF17323B); val Sumur = Color(0xFFDDEDF2); val Terpilih = Color(0xFFFFE08F); val Kayu = Color(0xFF9C6B43); val DaunTua = Color(0xFF23733D)
    }
}
enum class Ukuran { HP, TEGAK, LEBAR }

val LokalWarna = staticCompositionLocalOf { Warna(false) }
val LokalUkuran = staticCompositionLocalOf { Ukuran.LEBAR }
val LokalSuara = staticCompositionLocalOf<Suara> { error("Suara belum dipasang") }
val LokalKemajuan = staticCompositionLocalOf<Kemajuan> { error("Kemajuan belum dipasang") }
val Andika = FontFamily(Font(R.font.andika, FontWeight.Normal), Font(R.font.andika_tebal, FontWeight.Bold))

@Composable
fun Tema(ukuran: Ukuran, isi: @Composable () -> Unit) {
    val gelap = isSystemInDarkTheme()
    CompositionLocalProvider(LokalWarna provides remember(gelap) { Warna(gelap) }, LokalUkuran provides ukuran, content = isi)
}

@Composable
fun Teks(t: String, ukuran: Int, modifier: Modifier = Modifier, tebal: Boolean = false, warna: Color = LokalWarna.current.tinta, rata: TextAlign = TextAlign.Start) {
    val hp = LokalUkuran.current == Ukuran.HP
    val u = if (!hp) ukuran else if (ukuran > 30) (ukuran * 0.76f).toInt() else maxOf(16, (ukuran * 0.86f).toInt())
    Text(t, modifier, color = warna, fontSize = u.sp, lineHeight = (u * (if (u > 28) 1.22f else 1.4f)).sp, fontFamily = Andika, fontWeight = if (tebal) FontWeight.Bold else FontWeight.Normal, textAlign = rata)
}

object Gambar {
    private val simpan = object : LruCache<String, ImageBitmap>(40 * 1024) { override fun sizeOf(k: String, v: ImageBitmap) = v.width * v.height / 256 }
    fun muat(ctx: Context, nama: String): ImageBitmap = simpan.get(nama) ?: ctx.assets.open("gambar/$nama.webp").use { BitmapFactory.decodeStream(it) }.asImageBitmap().also { simpan.put(nama, it) }
    fun anak(id: String, suasana: String = "happy") = "anak_$id" + if (suasana.isEmpty()) "" else "_$suasana"
}
/** Gambar di atas piring biru muda, supaya gambar yang putih (bebek, kertas, balon kata) tetap kelihatan di kartu terang. */
@Composable
fun SumurGambar(nama: String, modifier: Modifier = Modifier, saring: ColorFilter? = null) = Box(modifier.background(Warna.Sumur, RoundedCornerShape(16.dp)).padding(6.dp)) { Lukisan(nama, Modifier.fillMaxSize(), saring = saring) }
@Composable
fun Lukisan(nama: String, modifier: Modifier = Modifier, skala: ContentScale = ContentScale.Fit, letak: Alignment = Alignment.Center, saring: ColorFilter? = null, ket: String? = null) {
    val ctx = LocalContext.current
    Image(remember(nama) { Gambar.muat(ctx, nama) }, ket, modifier, alignment = letak, contentScale = skala, colorFilter = saring)
}
@Composable
fun Tempat(nama: String, modifier: Modifier = Modifier, letak: Alignment = Alignment.BottomCenter) = Lukisan("tempat_$nama", modifier, ContentScale.Crop, letak)
@Composable
fun Ikon(nama: String, ukuran: Dp, warna: Color? = LokalWarna.current.tinta, modifier: Modifier = Modifier) =
    Lukisan("ic_$nama", modifier.size(ukuran), saring = if (nama == "star" && warna == LokalWarna.current.tinta) null else warna?.let { ColorFilter.tint(it) })

/** Permukaan timbul yang turun waktu ditekan. */
@Composable
fun Timbul(
    tekan: () -> Unit, modifier: Modifier = Modifier, warna: Color = LokalWarna.current.tipis, tepi: Color = LokalWarna.current.tepi,
    sudut: Dp = 20.dp, aktif: Boolean = true, rata: Boolean = false, ket: String? = null, letak: Alignment = Alignment.Center, isi: @Composable BoxScope.() -> Unit,
) {
    val sumber = remember { MutableInteractionSource() }
    val turun by sumber.collectIsPressedAsState()
    val timbul = aktif && !rata
    Box(
        modifier.drawBehind {
                if (timbul) { val t = 4.dp.toPx(); drawRoundRect(tepi, Offset(0f, t), Size(size.width, size.height - t), CornerRadius(sudut.toPx())) }
            }.padding(bottom = 4.dp),
        propagateMinConstraints = true,
    ) {
        Box(
            Modifier.offset(y = if (turun && timbul) 4.dp else 0.dp).background(warna, RoundedCornerShape(sudut))
                .clickable(sumber, null, enabled = aktif, role = Role.Button, onClick = tekan)
                .then(if (ket != null) Modifier.semantics { contentDescription = ket } else Modifier),
            contentAlignment = letak, content = isi,
        )
    }
}
@Composable
fun Tombol(
    teks: String, tekan: () -> Unit, modifier: Modifier = Modifier, utama: Boolean = false, ikon: String? = null, aktif: Boolean = true,
    warna: Color? = null, tepi: Color? = null, tinta: Color? = null, ukuran: Int = 22, tinggi: Dp = 64.dp,
) {
    val w = LokalWarna.current; val t = tinta ?: if (utama) Color.White else w.tinta
    Timbul(tekan, modifier.sizeIn(minHeight = tinggi + 4.dp), warna ?: if (utama) Warna.Merah else w.tipis, tepi ?: if (utama) Warna.MerahTepi else w.tepi, minOf(tinggi / 2, 36.dp), aktif = aktif) {
        Row(Modifier.padding(horizontal = 28.dp, vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            if (ikon != null) Ikon(ikon, (ukuran + 8).dp, if (ikon == "star") null else t)
            Teks(teks, ukuran, tebal = true, warna = if (aktif) t else t.copy(alpha = .6f), rata = TextAlign.Center)
        }
    }
}
@Composable
fun TombolSuara(ket: String, modifier: Modifier = Modifier, ukuran: Dp = 56.dp, berdenyut: Boolean = true, putar: () -> Unit) {
    val s = LokalSuara.current
    Timbul(putar, modifier.size(ukuran, ukuran + 4.dp), Warna.Kuning, Warna.KuningTepi, ukuran / 2, ket = ket) {
        val k = if (berdenyut && s.bicara) {
            val g = rememberInfiniteTransition(label = "bicara"); val x by g.animateFloat(1f, 1.18f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "bicara"); x
        } else 1f
        Ikon("speak", 28.dp, Warna.Gelap, Modifier.scale(k))
    }
}
