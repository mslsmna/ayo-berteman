package id.ayoberteman

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Hewan peliharaan: makan tiga kali sehari dan kamarnya bisa dihias. Hanya tersimpan di perangkat ini. */
class Piara private constructor(ctx: Context) {
    private val p = ctx.getSharedPreferences("peliharaan", Context.MODE_PRIVATE)
    private var tanggal by mutableStateOf(p.getString("tanggal", "")!!)
    private var suap by mutableIntStateOf(p.getInt("suap", 0))
    /** Tempat di kamar (0 sampai 5) dan benda yang ditaruh di sana. */
    val hias = mutableStateMapOf<Int, String>()
    /** Hiasan yang dibeli dengan bintang. Benda dari kotak kejutan tidak perlu dibeli. */
    val dibeli = mutableStateListOf<String>()
    init {
        (p.getString("hias", "") ?: "").split(',').forEach { x -> val a = x.split(':'); val i = a.getOrNull(0)?.toIntOrNull(); if (a.size == 2 && i != null && i in 0 until TEMPAT && Isi.benda.any { it.id == a[1] }) hias[i] = a[1] }
        dibeli += (p.getString("dibeli", "") ?: "").split(',').filter { x -> Isi.benda.any { it.id == x } }
    }
    fun suapHariIni(hari: String) = if (tanggal == hari) suap else 0
    fun lapar(hari: String) = suapHariIni(hari) < PENUH
    fun suapi(hari: String): Int { if (tanggal != hari) { tanggal = hari; suap = 0 }; suap = minOf(PENUH, suap + 1); simpan(); return suap }
    fun taruh(tempat: Int, id: String) { lepas(id); hias[tempat] = id; simpan() }
    fun lepas(id: String) { hias.filterValues { it == id }.keys.toList().forEach { hias.remove(it) }; simpan() }
    /** Lantai diisi dulu, lalu rak, baru dinding. */
    fun kosong(): Int? = listOf(4, 5, 2, 3, 0, 1).firstOrNull { it !in hias }
    fun beli(id: String) { if (id !in dibeli) { dibeli += id; simpan() } }
    private fun simpan() = p.edit().putString("tanggal", tanggal).putInt("suap", suap).putString("hias", hias.entries.joinToString(",") { "${it.key}:${it.value}" }).putString("dibeli", dibeli.joinToString(",")).apply()
    companion object {
        const val PENUH = 3; const val TEMPAT = 6; const val HARGA = 15
        private var satu: Piara? = null
        fun dari(ctx: Context): Piara = satu ?: Piara(ctx.applicationContext).also { satu = it }
    }
}

@Composable
private fun hewanku(): Hewan { val k = LokalKemajuan.current; return Isi.hewan.firstOrNull { it.id == k.hewanPilih } ?: Isi.hewan.first() }

/** Tombol di beranda. Kalau hewannya belum makan hari ini, dia bergoyang dan ada tanda makanan. */
@Composable
fun TombolRumah(modifier: Modifier, buka: () -> Unit) {
    val k = LokalKemajuan.current; val ctx = LocalContext.current; val r = remember { Piara.dari(ctx) }; val hp = LokalUkuran.current == Ukuran.HP
    val h = hewanku(); val lapar = r.lapar(k.tanggal); val d = if (hp) 88.dp else 112.dp
    val goyang = rememberInfiniteTransition(label = "lapar"); val g by goyang.animateFloat(-7f, 7f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "goyang")
    Column(modifier, Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
        Box {
            Timbul(buka, Modifier.size(d, d + 5.dp), Color.White, Color(0xFF8FB3BD), 32.dp, ket = "Rumah ${h.nama}") {
                Lukisan("hewan_${h.id}", Modifier.fillMaxSize().padding(10.dp).graphicsLayer { transformOrigin = TransformOrigin(.5f, 1f); rotationZ = if (lapar) g else 0f })
            }
            if (lapar) Box(Modifier.align(Alignment.TopEnd).offset(8.dp, (-8).dp).size(46.dp).background(Warna.Merah, CircleShape).border(3.dp, Color.White, CircleShape), Alignment.Center) {
                Lukisan("makan_${k.makanan.firstOrNull() ?: "kerupuk"}", Modifier.size(30.dp))
            }
        }
        Teks(if (lapar) "${h.nama} lapar!" else "Rumah ${h.nama}", 18, Modifier.background(Color.White, RoundedCornerShape(12.dp)).padding(12.dp, 3.dp), tebal = true, warna = Warna.Gelap, rata = TextAlign.Center)
    }
}

/** Letak tiap tempat hiasan di kamar: tengah bawahnya, dalam pecahan lebar dan tinggi kamar. */
private val LETAK = listOf(.13f to .31f, .87f to .31f, .11f to .585f, .89f to .585f, .15f to .97f, .85f to .97f)

@Composable
fun LayarRumah(kembali: () -> Unit) {
    val k = LokalKemajuan.current; val s = LokalSuara.current; val b = LokalBunyi.current; val u = LokalUkuran.current; val w = LokalWarna.current
    val ctx = LocalContext.current; val r = remember { Piara.dari(ctx) }; val h = hewanku(); val hari = k.tanggal
    val suap = r.suapHariIni(hari); val lapar = suap < Piara.PENUH; val ucapan = Isi.ucapan
    var tab by remember { mutableIntStateOf(if (lapar) 0 else 1) }; var pesan by remember { mutableStateOf("") }; var pesta by remember { mutableStateOf(false) }
    var terbangkan by remember { mutableStateOf<String?>(null) }; val terbang = remember { Animatable(0f) }; val gigit = remember { Animatable(0f) }; val lompat = remember { Animatable(0f) }; val lingkup = rememberCoroutineScope()
    val milik = k.milik.filter { it.hewan == null }.map { it.id }.toSet()
    LaunchedEffect(Unit) { delay(400); if (lapar) s.ucap(ucapan.getValue("lapar2")) else b.main("hati") }
    fun loncat() { lingkup.launch { lompat.animateTo(1f, spring(stiffness = 1400f)); lompat.animateTo(0f, spring(dampingRatio = .4f, stiffness = 260f)) } }
    fun kataMakan(m: Makanan): String { val kunci = when { 'p' in m.rasa -> "pedas"; m.rasa == "d" -> "segar"; m.rasa == "k" -> "kriuk"; m.rasa == "s" -> "kuah"; m.rasa == "b" -> "bau"; else -> null }
        return kunci?.let { ucapan.getValue(it) } ?: "Aku suka ${m.nama.replaceFirstChar { it.lowercase() }}!" }
    fun suapi(id: String) {
        if (terbangkan != null) return
        if (!r.lapar(hari)) { s.nada(Suara.LEMBUT); loncat(); return }
        terbangkan = id; b.main("plop")
        lingkup.launch {
            terbang.snapTo(0f); terbang.animateTo(1f, spring(dampingRatio = 1f, stiffness = 260f)); terbangkan = null
            repeat(2) { gigit.animateTo(1f, spring(stiffness = 2400f)); gigit.animateTo(0f, spring(dampingRatio = .5f, stiffness = 900f)) }
            val n = r.suapi(hari); val kata = kataMakan(Isi.makanan(id))
            if (n >= Piara.PENUH) { s.ucap(kata, ucapan.getValue("kenyang")); b.main("hati"); k.tambahBintang(2); pesta = true; loncat(); delay(3200); pesta = false } else s.ucap(kata)
        }
    }
    fun pilihHias(id: String) {
        if (id in r.hias.values) { r.lepas(id); s.nada(Suara.KETUK); pesan = ""; return }
        if (id !in milik && id !in r.dibeli) { if (k.pakaiBintang(Piara.HARGA)) { r.beli(id); b.main("bintang") } else { pesan = "Bintangmu belum cukup. Main dulu, yuk."; s.nada(Suara.LEMBUT); return } }
        val t = r.kosong(); if (t == null) { pesan = "Kamarnya penuh. Ketuk barang di kamar untuk mengambilnya."; s.nada(Suara.LEMBUT); return }
        r.taruh(t, id); s.nada(Suara.BENAR); pesan = ""
    }

    Column(Modifier.fillMaxSize().background(w.halaman)) {
        Bilah("Rumah ${h.nama}", { s.diam(); kembali() }) { Bintang() }
        @Composable fun kamar(m: Modifier) = Kamar(h, r.lapar(hari), k.makanan.firstOrNull(), r.hias, tab == 1, terbangkan, terbang.value, gigit.value, lompat.value, pesta, m, {
            if (r.lapar(hari)) { s.ucap(ucapan.getValue("lapar2")); tab = 0 } else b.main("hati"); loncat() }) { id -> r.lepas(id); s.nada(Suara.KETUK) }
        @Composable fun panel(m: Modifier) = Panel(h, suap, tab, { tab = it; pesan = "" }, pesan, milik, r, m, ::suapi, ::pilihHias)
        if (u == Ukuran.LEBAR) Row(Modifier.weight(1f).fillMaxWidth()) { kamar(Modifier.weight(1.3f).fillMaxHeight()); panel(Modifier.weight(1f).fillMaxHeight()) }
        else Column(Modifier.weight(1f).fillMaxWidth()) { kamar(Modifier.weight(1f).fillMaxWidth()); panel(Modifier.weight(1f).fillMaxWidth()) }
    }
}

@Composable
private fun Kamar(h: Hewan, lapar: Boolean, makanan: String?, hias: Map<Int, String>, menghias: Boolean, terbangkan: String?, terbang: Float, gigit: Float, lompat: Float, pesta: Boolean, modifier: Modifier, tekanHewan: () -> Unit, ambil: (String) -> Unit) =
    BoxWithConstraints(modifier.clipToBounds()) {
        val lebar = maxWidth; val tinggi = maxHeight
        Canvas(Modifier.fillMaxSize()) {
            val lantai = size.height * .7f
            drawRect(Color(0xFFFFE9C7), size = Size(size.width, lantai))
            val jarak = 64f
            var y = jarak / 2; var baris = 0
            while (y < lantai - 20) { var x = if (baris % 2 == 0) jarak / 2 else jarak; while (x < size.width) { drawCircle(Color(0xFFFFDCA8), 6f, Offset(x, y)); x += jarak }; y += jarak; baris++ }
            drawRect(Color(0xFFD69A5E), Offset(0f, lantai), Size(size.width, size.height - lantai))
            for (i in 1..4) { val yy = lantai + (size.height - lantai) * i / 5f; drawLine(Color(0xFFC08448), Offset(0f, yy), Offset(size.width, yy), 3f) }
            drawRect(Color(0xFFB9783F), Offset(0f, lantai - 12f), Size(size.width, 16f))
            val jw = size.width * .28f; val jh = lantai * .4f; val jx = size.width / 2 - jw / 2; val jy = lantai * .1f
            drawRoundRect(Color.White, Offset(jx - 12f, jy - 12f), Size(jw + 24f, jh + 24f), CornerRadius(26f))
            drawRoundRect(Color(0xFFBFE3EC), Offset(jx, jy), Size(jw, jh), CornerRadius(16f))
            drawCircle(Color(0xFFFFD257), jh * .15f, Offset(jx + jw * .72f, jy + jh * .3f))
            drawLine(Color.White, Offset(jx + jw / 2, jy), Offset(jx + jw / 2, jy + jh), 9f); drawLine(Color.White, Offset(jx, jy + jh / 2), Offset(jx + jw, jy + jh / 2), 9f)
            for (fx in listOf(.11f, .89f)) drawRoundRect(Color(0xFF9C6B43), Offset(size.width * (fx - .1f), size.height * .585f), Size(size.width * .2f, 18f), CornerRadius(8f))
            drawOval(Color(0xFFCF5A4A), Offset(size.width * .25f, size.height * .83f), Size(size.width * .5f, size.height * .14f))
            drawOval(Color(0xFFE88B6E), Offset(size.width * .3f, size.height * .855f), Size(size.width * .4f, size.height * .09f))
        }
        val d = min(lebar, tinggi) * .19f
        LETAK.forEachIndexed { i, (fx, fy) -> val id = hias[i]
            Box(Modifier.offset(lebar * fx - d / 2, tinggi * fy - d).size(d).zIndex(1f)
                .then(if (id != null) Modifier.semantics { contentDescription = "Ambil ${Isi.benda.first { it.id == id }.nama}" }.clickable(remember { MutableInteractionSource() }, null, role = Role.Button) { ambil(id) } else Modifier), Alignment.BottomCenter) {
                if (id != null) Lukisan("benda_$id", Modifier.fillMaxSize())
                else if (menghias) Canvas(Modifier.fillMaxSize().padding(8.dp)) { drawCircle(Color(0xFF9C6B43), size.minDimension / 2, style = Stroke(5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f)))) }
            }
        }
        val p = min(lebar * .44f, tinggi * .5f)
        Box(Modifier.align(Alignment.BottomCenter).offset(y = tinggi * -.06f).size(p).zIndex(2f)
            .graphicsLayer { transformOrigin = TransformOrigin(.5f, 1f); scaleX = 1 + gigit * .08f; scaleY = 1 - gigit * .1f + lompat * .05f; translationY = -lompat * size.height * .25f }
            .semantics { contentDescription = h.nama }.clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = tekanHewan)) {
            Lukisan("hewan_${h.id}", Modifier.fillMaxSize())
        }
        if (lapar && makanan != null && terbangkan == null) Box(Modifier.align(Alignment.BottomCenter).offset(x = p * .55f, y = tinggi * -.06f - p * .9f).size(p * .34f).zIndex(3f).background(Warna.Sumur, CircleShape).border(4.dp, Color(0xFFFFDCA8), CircleShape), Alignment.Center) {
            Lukisan("makan_$makanan", Modifier.fillMaxSize(.7f))
        }
        if (terbangkan != null) Lukisan("makan_$terbangkan", Modifier.align(Alignment.BottomCenter).zIndex(4f).offset(x = p * (.6f * (1f - terbang)), y = tinggi * (-.06f - .1f * (1f - terbang)) - p * .55f).size(p * .32f).graphicsLayer { val k = 1 - terbang * .7f; scaleX = k; scaleY = k; alpha = 1 - terbang * terbang })
        if (pesta) Kertas(Modifier.fillMaxSize().zIndex(5f))
    }

@Composable
private fun Panel(h: Hewan, suap: Int, tab: Int, gantiTab: (Int) -> Unit, pesan: String, milik: Set<String>, r: Piara, modifier: Modifier, suapi: (String) -> Unit, hias: (String) -> Unit) {
    val k = LokalKemajuan.current; val w = LokalWarna.current; val hp = LokalUkuran.current == Ukuran.HP; val kolom = if (hp) 3 else 4
    Column(modifier.background(w.halaman).windowInsetsPadding(WindowInsets.navigationBars).padding(20.dp, 14.dp), Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            listOf("Makan", "Hias kamar").forEachIndexed { i, t -> val ya = tab == i
                Timbul({ gantiTab(i) }, Modifier.weight(1f).height(66.dp), if (ya) Warna.Merah else w.tipis, if (ya) Warna.MerahTepi else w.tepi, 33.dp) { Teks(t, 22, tebal = true, warna = if (ya) Color.White else w.tinta, rata = TextAlign.Center) } }
        }
        if (tab == 0) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                Teks(if (suap >= Piara.PENUH) "Kenyang! Besok kasih makan lagi, ya." else "${h.nama} lapar. Pilih makanannya.", 20, Modifier.weight(1f), tebal = true)
                repeat(Piara.PENUH) { i -> Box(Modifier.size(if (hp) 22.dp else 28.dp).background(if (i < suap) Warna.Merah else w.garis, CircleShape)) }
            }
            Kisi(k.makanan, kolom, Modifier.weight(1f)) { id -> val m = Isi.makanan(id)
                Ubin("makan_$id", m.nama, null, Modifier.weight(1f), "Kasih ${m.nama}") { suapi(id) } }
        } else {
            Teks(pesan.ifEmpty { "Pilih barang buat kamarnya. Ketuk barang di kamar untuk mengambilnya lagi." }, 18, warna = if (pesan.isEmpty()) w.tinta2 else Warna.Merah)
            Kisi(Isi.benda.map { it.id }, kolom, Modifier.weight(1f)) { id -> val nama = Isi.benda.first { it.id == id }.nama; val punya = id in milik || id in r.dibeli
                Ubin("benda_$id", if (id in r.hias.values) "Dipasang" else nama, if (punya) null else Piara.HARGA, Modifier.weight(1f), nama, terpilih = id in r.hias.values) { hias(id) } }
        }
    }
}

@Composable
private fun Kisi(isi: List<String>, kolom: Int, modifier: Modifier, ubin: @Composable androidx.compose.foundation.layout.RowScope.(String) -> Unit) =
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
        isi.chunked(kolom).forEach { baris -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { baris.forEach { ubin(it) }; repeat(kolom - baris.size) { Spacer(Modifier.weight(1f)) } } }
    }

@Composable
private fun Ubin(gambar: String, nama: String, harga: Int?, modifier: Modifier, ket: String, terpilih: Boolean = false, tekan: () -> Unit) {
    val w = LokalWarna.current
    Timbul(tekan, modifier.height(128.dp), if (terpilih) w.daunTipis else w.tipis, if (terpilih) w.daun else w.tepi, 20.dp, ket = ket) {
        Column(Modifier.fillMaxSize().padding(8.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            SumurGambar(gambar, Modifier.weight(1f).fillMaxWidth())
            if (harga != null) Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { Ikon("star", 20.dp, null); Teks("$harga", 17, tebal = true) }
            else Teks(nama, 16, tebal = true, warna = if (terpilih) w.daun else w.tinta, rata = TextAlign.Center)
        }
    }
}
