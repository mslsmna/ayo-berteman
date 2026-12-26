package id.ayoberteman

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Kotak yang dibuka dengan tiga ketukan. Isinya jadi milik anak dan langsung bisa ditaruh di pantai. */
@Composable
fun BukaKejutan(hari: Int, lanjut: () -> Unit) {
    val s = LokalSuara.current; val k = LokalKemajuan.current; var ketukan by remember { mutableIntStateOf(0) }; val benda = remember { k.bukaKotak(hari) }; val hewan = benda.hewan; var hias by remember { mutableStateOf(false) }
    if (hias) { LayarPantai("Selesai", benda.id, lanjut); return }
    val goyang = remember { Animatable(0f) }; val buka = remember { Animatable(0f) }; val isi = remember { Animatable(0f) }; val lingkup = rememberCoroutineScope(); val terbuka = ketukan >= 3
    UcapSaatMuncul(Unit, "Ada kotak kejutan! Ketuk tiga kali.")
    LaunchedEffect(terbuka) { if (terbuka) { s.nada(Suara.MENANG); launch { buka.animateTo(1f, tween(520)) }; delay(160); launch { if (hewan != null) s.ucap("Kamu dapat kartu hewan baru!", hewan.fakta) else s.ucap("Wah, kamu dapat ${benda.nama.lowercase()}!") }; isi.animateTo(1f, spring(dampingRatio = .45f, stiffness = 130f)) } }
    Box(Modifier.fillMaxSize()) {
        Penuh(LokalWarna.current.kuningLuas) {
            Teks(if (terbuka) "Kamu dapat ${benda.nama.lowercase()}!" else "Kotak kejutan!", 42, tebal = true, rata = androidx.compose.ui.text.style.TextAlign.Center); if (!terbuka) Teks("Ketuk ${3 - ketukan} kali lagi", 24)
            val l = if (LokalUkuran.current == Ukuran.HP) 270.dp else 350.dp
            Box(Modifier.size(l).semantics { contentDescription = "Kotak kejutan" }.pointerInput(Unit) { detectTapGestures(onPress = { if (ketukan < 3) { ketukan++; if (ketukan < 3) s.nada(Suara.KETUK); lingkup.launch { for (g in listOf(-9f, 8f, -6f, 4f, 0f)) goyang.animateTo(g, tween(70)) } } }) }, Alignment.Center) {
                Lukisan("kotak", Modifier.fillMaxSize().graphicsLayer { rotationZ = goyang.value; transformOrigin = TransformOrigin(.5f, 1f); alpha = 1 - buka.value * .0f })
                if (terbuka) Lukisan(benda.gambar, Modifier.fillMaxSize(.78f).graphicsLayer { scaleX = isi.value; scaleY = isi.value; translationY = -size.height * .28f * isi.value })
                Lukisan("kotak_tutup", Modifier.fillMaxSize().graphicsLayer { rotationZ = goyang.value * 1.4f + buka.value * 38; translationX = buka.value * size.width * .5f; translationY = -buka.value * size.height * .75f; alpha = 1 - buka.value * buka.value })
            }
            if (terbuka && hewan != null) Teks(hewan.fakta, 26, rata = androidx.compose.ui.text.style.TextAlign.Center)
            Box(Modifier.height(74.dp)) { if (terbuka) Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { if (hewan != null) Tombol("Masuk ke pulau", { s.nada(Suara.KETUK); lanjut() }, utama = true) else Tombol("Taruh di pantai", { s.nada(Suara.KETUK); hias = true }, utama = true) } }
        }
        if (terbuka) Kertas()
    }
}

private val BESAR = setOf("istana", "sepeda", "pelangi", "tenda", "payung", "bendera", "h_gajah", "h_badak", "h_jerapah", "h_hiupaus", "h_harimau", "h_orangutan", "h_beruang", "h_komodo", "h_buaya", "h_pari")
/** Pantai milik anak: benda dan teman bisa digeser ke mana saja, dan letaknya diingat. */
@Composable
fun LayarPantai(tombol: String, baru: String? = null, keluar: () -> Unit) {
    val k = LokalKemajuan.current; val s = LokalSuara.current; val hp = LokalUkuran.current == Ukuran.HP
    val semua = k.milik.map { it.id to it.gambar } + k.temanPantai.map { "t_$it" to Gambar.anak(it) }; val ditaruh = semua.filter { k.letak.containsKey(it.first) }; val sisa = semua.filter { !k.letak.containsKey(it.first) }
    fun taruh(id: String) { s.nada(Suara.BENAR); // Dicari tempat yang paling lapang, supaya tidak bertumpuk.
        k.taruh(id, List(24) { Offset(.1f + Random.nextFloat() * .8f, .6f + Random.nextFloat() * .32f) }.maxBy { o -> k.letak.values.minOfOrNull { (it - o).getDistance() } ?: Random.nextFloat() }) }
    UcapSaatMuncul(Unit, "Ini pantaimu. Taruh bendanya di mana saja."); LaunchedEffect(Unit) { if (baru != null && !k.letak.containsKey(baru)) { delay(500); taruh(baru) } }
    Column(Modifier.fillMaxSize().background(LokalWarna.current.halaman)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) { val dasar = if (hp) 84.dp else 132.dp; Tempat("pantai", Modifier.fillMaxSize(), Alignment.BottomCenter)
            ditaruh.forEach { (id, gambar) -> key(id) { val ukuran = dasar * if (id.startsWith("t_")) 1.7f else if (id in BESAR) 1.45f else 1f; Taruhan(id, gambar, ukuran, maxWidth, maxHeight) } }
            Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Teks("Pantaiku", 30, Modifier.background(Color.White, RoundedCornerShape(16.dp)).padding(18.dp, 6.dp), tebal = true, warna = Warna.Gelap); Tombol(tombol, { s.nada(Suara.KETUK); keluar() }, utama = true) } }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars).height(if (hp) 96.dp else 124.dp).padding(16.dp, 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            if (sisa.isEmpty()) Teks("Semuanya sudah di pantai. Selesaikan latihan besok untuk dapat hewan baru.", 20)
            sisa.forEach { (id, gambar) -> Timbul({ taruh(id) }, Modifier.size(if (hp) 76.dp else 100.dp), sudut = 16.dp, ket = "Taruh $id") { Lukisan(gambar, Modifier.fillMaxSize().padding(8.dp)) } } }
    }
}
@Composable
private fun Taruhan(id: String, gambar: String, ukuran: Dp, lebar: Dp, tinggi: Dp) {
    val k = LokalKemajuan.current; val s = LokalSuara.current; val mula = k.letak[id] ?: return; var o by remember { mutableStateOf(mula) }; var dipegang by remember { mutableStateOf(false) }; val lompat = remember { Animatable(1f) }; val lingkup = rememberCoroutineScope(); val l = with(LocalDensity.current) { lebar.toPx() }; val t = with(LocalDensity.current) { tinggi.toPx() }; val luas = rememberUpdatedState(l to t)
    LaunchedEffect(Unit) { lompat.animateTo(0f, spring(dampingRatio = .4f, stiffness = 200f)) }
    // Yang lebih bawah terlihat lebih dekat: lebih besar dan ada di depan.
    val dekat = .78f + o.y * .42f
    Box(Modifier.offset { IntOffset((o.x * l - ukuran.toPx() / 2).roundToInt(), (o.y * t - ukuran.toPx() * .8f).roundToInt()) }.zIndex(if (dipegang) 9f else o.y).size(ukuran).semantics { contentDescription = "Geser $id" }
        .graphicsLayer { transformOrigin = TransformOrigin(.5f, .9f); val b = dekat * if (dipegang) 1.12f else 1f; scaleX = b; scaleY = b * (1 - lompat.value * .12f); translationY = -lompat.value * size.height * .35f }
        .pointerInput(id) { detectTapGestures { s.nada(Suara.KETUK); lingkup.launch { lompat.animateTo(1f, tween(130)); lompat.animateTo(0f, spring(dampingRatio = .4f, stiffness = 260f)) } } }
        .pointerInput(id) { detectDragGestures(onDragStart = { dipegang = true }, onDragEnd = { dipegang = false; k.taruh(id, o); s.nada(Suara.KETUK) }, onDragCancel = { dipegang = false; k.taruh(id, o) }) { c, d -> c.consume(); val (w, h) = luas.value; o = Offset((o.x + d.x * dekat / w).coerceIn(.03f, .97f), (o.y + d.y * dekat / h).coerceIn(.12f, .98f)) } }) { Lukisan(gambar, Modifier.fillMaxSize()) }
}
