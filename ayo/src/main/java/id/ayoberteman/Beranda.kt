package id.ayoberteman

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@Composable
fun Bintang(modifier: Modifier = Modifier) = Row(modifier, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
    Ikon("star", 34.dp); Teks("${LokalKemajuan.current.bintang}", 26, tebal = true)
}
/** Baris judul di atas layar selain beranda. */
@Composable
fun Bilah(judul: String, kembali: () -> Unit, kanan: @Composable RowScope.() -> Unit = {}) =
    Row(Modifier.fillMaxWidth().background(LokalWarna.current.halaman).windowInsetsPadding(WindowInsets.statusBars).height(76.dp).padding(horizontal = if (LokalUkuran.current == Ukuran.HP) 12.dp else 20.dp),
        Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Timbul(kembali, Modifier.size(56.dp, 61.dp), sudut = 14.dp, ket = "Kembali") { Ikon("back", 28.dp) }
        Teks(judul, 24, Modifier.weight(1f), tebal = true); kanan()
    }

/** Peta delapan minggu, dibuka dari dermaga. */
@Composable
fun LayarPeta(kembali: () -> Unit, mulaiHari: (Int) -> Unit) { val k = LokalKemajuan.current; val s = LokalSuara.current; val w = LokalWarna.current; var dibuka by remember { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxSize().background(w.laut)) { Bilah("Peta 8 minggu", kembali) { Teks("${k.selesai.size} dari ${Isi.jumlahHari} hari", 20) }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars).padding(if (LokalUkuran.current == Ukuran.HP) 16.dp else 24.dp, 16.dp)) { Peta { i -> if (i * 5 > k.hariBerikut) s.nada(Suara.LEMBUT) else { s.nada(Suara.KETUK); dibuka = i } } } }
    dibuka?.let { i -> PilihHari(i, { dibuka = null }) { dibuka = null; mulaiHari(it) } }
}

/** Kartu bergambar untuk memilih permainan. */
@Composable
fun KartuMain(id: String, nama: String, modifier: Modifier, tekan: () -> Unit) = Timbul(tekan, modifier, sudut = 18.dp) {
    Column(Modifier.fillMaxSize().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) { Lukisan("main_$id", Modifier.weight(1f).fillMaxWidth().padding(6.dp)); Box(Modifier.height(58.dp), Alignment.Center) { Teks(nama, if (nama.length > 14) 18 else 20, tebal = true, rata = TextAlign.Center) } }
}
/** Delapan pulau berkelok, dihubungkan rute perahu. */
@Composable
private fun Peta(pilih: (Int) -> Unit) {
    val k = LokalKemajuan.current; val u = LokalUkuran.current
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        val kolom = if (u == Ukuran.LEBAR) 4 else 2; val lebar = maxWidth / kolom; val pulauL = minOf(lebar * .92f, 290.dp); val pulauT = pulauL * (170f / 240f)
        val tinggi = pulauT + 130.dp; val baris = (Isi.minggu.size + kolom - 1) / kolom; val posisi = minOf(k.hariBerikut / 5, Isi.minggu.size - 1); val n = k.hariBerikut
        fun kolomDari(i: Int) = (i % kolom).let { if (i / kolom % 2 == 1) kolom - 1 - it else it }
        fun turun(i: Int) = if (kolomDari(i) % 2 == 1) 26.dp else 0.dp
        fun x(i: Int) = lebar * kolomDari(i) + lebar / 2
        fun y(i: Int) = tinggi * (i / kolom) + turun(i) + 24.dp + pulauT * .72f
        Canvas(Modifier.fillMaxWidth().height(tinggi * baris + 40.dp)) {
            for (i in 1 until Isi.minggu.size) {
                val a = Offset(x(i - 1).toPx(), y(i - 1).toPx()); val z = Offset(x(i).toPx(), y(i).toPx()); val p = Path().apply { moveTo(a.x, a.y) }
                if (i % kolom == 0) { val luar = (if ((i - 1) / kolom % 2 == 1) -1 else 1) * lebar.toPx() * .62f; p.cubicTo(a.x + luar, a.y + 40.dp.toPx(), z.x + luar, z.y - 40.dp.toPx(), z.x, z.y) }
                else { val t = (a.x + z.x) / 2; p.cubicTo(t, a.y + 34.dp.toPx(), t, z.y + 34.dp.toPx(), z.x, z.y) }
                if (i <= posisi) drawPath(p, Warna.Kuning, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
                else drawPath(p, Color.White.copy(alpha = .75f), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 18.dp.toPx()))))
            }
        }
        Isi.minggu.forEachIndexed { i, m ->
            val terkunci = i * 5 > n; val kini = i == posisi && n < Isi.jumlahHari; val dapat = k.selesai.containsKey(i * 5 + 4)
            Column(Modifier.offset(lebar * kolomDari(i), tinggi * (i / kolom) + turun(i)).width(lebar).clickable(onClickLabel = "Buka minggu ${i + 1}") { pilih(i) }.padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(pulauL, pulauT)) {
                    Lukisan("pulau_${i % 2}" + if (terkunci) "_tutup" else "", Modifier.fillMaxSize())
                    when {
                        dapat -> Lukisan("stiker_${m.stiker}", Modifier.align(Alignment.TopCenter).offset(y = (-20).dp).size(pulauL * .42f))
                        terkunci -> Box(Modifier.align(Alignment.Center).offset(y = 6.dp).size(54.dp).background(Warna.Gelap, CircleShape), Alignment.Center) { Teks("${i + 1}", 26, tebal = true, warna = Color.White) }
                        else -> Lukisan(Gambar.anak(m.teman), Modifier.align(Alignment.TopCenter).offset(y = (-18).dp).height(pulauT * .74f))
                    }
                }
                if (kini) Box(Modifier.padding(top = 4.dp).background(Warna.Kuning, RoundedCornerShape(6.dp)).padding(horizontal = 10.dp)) { Teks("Kamu di sini", 17, tebal = true, warna = Warna.Gelap) }
                else Teks("Minggu ${i + 1}", 17, warna = Color.White)
                Teks(m.skill, 21, Modifier.padding(horizontal = 8.dp), tebal = true, warna = Color.White, rata = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun PilihHari(i: Int, tutup: () -> Unit, pilih: (Int) -> Unit) = Dialog(tutup) {
    val k = LokalKemajuan.current; val w = LokalWarna.current; val n = k.hariBerikut
    Column(Modifier.widthIn(max = 640.dp).background(w.halaman, RoundedCornerShape(24.dp)).verticalScroll(rememberScrollState()).padding(28.dp, 24.dp), Arrangement.spacedBy(12.dp)) {
        Teks("Minggu ${i + 1}: ${Isi.minggu[i].skill}", 28, tebal = true); Teks("Hari yang sudah selesai boleh dimainkan lagi.", 19, warna = w.tinta2)
        for (h in 0..4) { val x = i * 5 + h; val sudah = k.selesai.containsKey(x); val kini = x == n && k.terbuka(x); val t = if (kini) Color.White else if (sudah) w.tinta else w.tinta2
            Timbul({ pilih(x) }, Modifier.fillMaxWidth().heightIn(min = 70.dp), if (kini) Warna.Merah else if (sudah) w.tipis else Color.Transparent, if (kini) Warna.MerahTepi else w.tepi, aktif = sudah || kini, letak = Alignment.CenterStart) {
                Row(Modifier.padding(18.dp, 8.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp), Alignment.Center) { if (sudah) Ikon("star", 40.dp, null) else Teks("${h + 1}", 24, tebal = true, warna = t) }
                    Teks("Hari ${h + 1}: ${Rencana.namaHari[h]}", 20, Modifier.weight(1f), warna = t); if (!sudah && !kini) Ikon("lock", 24.dp, w.tinta2)
                }
            } }
        Tombol("Tutup", tutup, Modifier.fillMaxWidth())
    }
}
