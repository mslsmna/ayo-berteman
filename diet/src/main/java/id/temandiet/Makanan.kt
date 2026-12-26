package id.temandiet

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val LUKISAN = mapOf(
    "orak" to R.drawable.m_orak,
    "luar" to R.drawable.m_luar,
    "puding" to R.drawable.m_puding,
    "smoothie" to R.drawable.m_smoothie,
    "shake" to R.drawable.m_shake,
    "kopi" to R.drawable.m_kopi,
    "teh" to R.drawable.m_teh,
    "tonik" to R.drawable.m_tonik,
    "oat" to R.drawable.m_oat,
    "cakalang" to R.drawable.m_cakalang,
    "tuna" to R.drawable.m_tuna,
    "ikan" to R.drawable.m_ikan,
    "ayam" to R.drawable.m_ayam,
    "udang" to R.drawable.m_udang,
    "sapi" to R.drawable.m_sapi,
    "tahu" to R.drawable.m_tahu,
    "telur" to R.drawable.m_telur,
    "sambal" to R.drawable.m_sambal,
    "bumbu" to R.drawable.m_bumbu,
    "nasi" to R.drawable.m_nasi,
    "kentang" to R.drawable.m_kentang,
    "ubi" to R.drawable.m_ubi,
    "kangkung" to R.drawable.m_kangkung,
    "kol" to R.drawable.m_kol,
    "wortel" to R.drawable.m_wortel,
    "pepaya" to R.drawable.m_pepaya,
    "susu" to R.drawable.m_susu,
)
@DrawableRes
fun gambarMakanan(nama: String): Int = LUKISAN.getValue(kunciGambar(nama))

@Composable
fun Lukisan(@DrawableRes gambar: Int, ukuran: Dp, modifier: Modifier = Modifier, redup: Boolean = false) = Image(painterResource(gambar), null, modifier.size(ukuran), alpha = if (redup) .4f else 1f)

/** Piring dari atas: lauk paling besar, pendampingnya di samping. */
@Composable
fun Piring(m: Makan, ukuran: Dp, modifier: Modifier = Modifier, warna: Color = LokalWarna.current.tipis, garis: Color = LokalWarna.current.papan) {
    val isi = m.pendamping.take(2)
    Box(modifier.size(ukuran).clip(CircleShape).background(warna)) {
        Box(Modifier.fillMaxSize().padding(ukuran * .06f).border(1.5.dp, garis, CircleShape))
        val u = ukuran * (if (isi.isEmpty()) .6f else .5f)
        Lukisan(gambarMakanan(m.nama), u, if (isi.isEmpty()) Modifier.align(Alignment.Center) else Modifier.offset(ukuran * .1f, ukuran * (if (isi.size == 1) .22f else .25f)))
        isi.forEachIndexed { i, x -> Lukisan(gambarMakanan(x), ukuran * .32f, Modifier.offset(ukuran * .58f, ukuran * (if (isi.size == 1) .36f else if (i == 0) .18f else .51f))) }
    }
}
/** Kotak gambar persegi, dipakai untuk menu, resep, dan kantong bahan. */
@Composable
fun Petak(@DrawableRes gambar: Int, ukuran: Dp, modifier: Modifier = Modifier, warna: Color = LokalWarna.current.tipis, redup: Boolean = false) =
    Box(modifier.size(ukuran).background(warna, RoundedCornerShape(ukuran * .2f)), Alignment.Center) { Lukisan(gambar, ukuran * .72f, redup = redup) }
