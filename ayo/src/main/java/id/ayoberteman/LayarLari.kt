package id.ayoberteman

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

/** Dipakai waktu menguji: hewannya melompat sendiri. */
object Robot { @Volatile var nyala = false }
private enum class Fase { PILIH, PILIH2, SIAP, LARI, KENA, MENANG }
private val BIRU = Color(0xFF3E7CB8)

/** Lari sambil dikejar buaya, atau balapan berdua di satu layar. Hasilnya makanan buat mukbang dan bintang buat hewan baru. */
@Composable
fun MainLari(berdua: Boolean, terjeda: Boolean, lanjut: () -> Unit) {
    val k = LokalKemajuan.current; val s = LokalSuara.current; val b = LokalBunyi.current; var fase by remember { mutableStateOf(Fase.PILIH) }; var ronde by remember { mutableIntStateOf(0) }; var gagal by remember { mutableIntStateOf(0) }; var kedua by remember { mutableStateOf("kucing") }
    val bekal = remember(ronde) { (k.makananRahasia.shuffled() + k.makanan.shuffled()).distinct().take(3) }
    val main = remember(ronde, fase == Fase.PILIH || fase == Fase.PILIH2) { val benih = Random.nextInt(1, 90_000); if (berdua) listOf(Lari(k.hewanPilih, minOf(4, 1 + ronde), benih, false), Lari(kedua, minOf(4, 1 + ronde), benih, false)) else listOf(Lari(k.hewanPilih, k.lintasan, benih, true, gagal)) }
    LaunchedEffect(fase, terjeda) { b.musik(if (terjeda) null else if (fase == Fase.SIAP || fase == Fase.LARI) "musik_lari" else "musik_pulau", if (fase == Fase.LARI || fase == Fase.SIAP) .42f else .3f) }
    when (fase) {
        Fase.PILIH -> PilihHewan(if (berdua) "Biru, pilih hewanmu!" else "Pilih hewanmu!", true, if (berdua) "Sudah" else "Lari!", warna = if (berdua) BIRU else Warna.Merah, ucapan = if (berdua) "Biru, pilih hewanmu!" else "Pilih hewanmu!") { k.pilihHewan(it); fase = if (berdua) Fase.PILIH2 else Fase.SIAP }
        Fase.PILIH2 -> key(2) { PilihHewan("Merah, pilih hewanmu!", true, "Balapan!", awal = k.pemain.first { it != k.hewanPilih }, ucapan = "Merah, pilih hewanmu!", bawah = { Tombol("Nggak ada lawan, lanjut aja", { s.diam(); lanjut() }, warna = Color.White, ukuran = 18, tinggi = 50.dp) }) { kedua = it; ronde++; fase = Fase.SIAP } }
        else -> Box(Modifier.fillMaxSize().background(SUASANA[(main[0].tingkat - 1) / 2 % SUASANA.size].tanah)) {
            Arena(main, bekal, fase, terjeda, { fase = Fase.LARI }) { if (main.any { it.tertangkap }) { gagal++; fase = Fase.KENA } else { if (!berdua) { k.selesaiLari(main[0].bintang, bekal.take(main[0].barang)); gagal = 0 }; fase = Fase.MENANG } }
            if (fase == Fase.KENA) Tertangkap(k.hewanPilih) { ronde++; fase = Fase.SIAP }
            if (fase == Fase.MENANG) if (berdua) Juara(main, { ronde++; fase = Fase.SIAP }, lanjut) else Lolos(main[0], bekal, { ronde++; fase = Fase.SIAP }, { ronde++; fase = Fase.PILIH }, lanjut)
        }
    }
}

private class Percik(var x: Float, var y: Float, var vx: Float, var vy: Float, var umur: Float, val warna: Color, val r: Float)
private class Pentas(val jauh: ImageBitmap, val buaya: ImageBitmap, val bintang: ImageBitmap, val hewan: List<ImageBitmap>, val bekal: List<ImageBitmap>)

@Composable
private fun Arena(main: List<Lari>, bekal: List<String>, fase: Fase, terjeda: Boolean, mulai: () -> Unit, selesai: () -> Unit) {
    val ctx = LocalContext.current; val b = LokalBunyi.current; val s = LokalSuara.current; val k = LokalKemajuan.current; val hp = LokalUkuran.current == Ukuran.HP; val dua = main.size > 1
    val g = remember(main, bekal) { Pentas(Gambar.muat(ctx, "pulau_jauh"), Gambar.muat(ctx, "hewan_buaya"), Gambar.muat(ctx, "ic_star"), main.map { Gambar.muat(ctx, "hewan_${it.hewan}") }, bekal.map { Gambar.muat(ctx, "makan_$it") }) }
    val tik = remember { mutableLongStateOf(0L) }; val percik = remember(main) { main.map { ArrayList<Percik>() } }; val guncang = remember(main) { FloatArray(2) }; val rata = remember(main) { FloatArray(2) }; var hitung by remember(main) { mutableIntStateOf(3) }; val besar = remember { Animatable(1f) }; val barang = remember(main) { mutableIntStateOf(0) }; val bintang = remember(main) { mutableIntStateOf(0) }; val akhir = rememberUpdatedState(selesai)
    LaunchedEffect(main, fase == Fase.SIAP) { if (fase != Fase.SIAP) return@LaunchedEffect
        if (k.lintasan == 1 && !dua) { s.ucap("Ketuk layar buat lompat. Awas, ada buaya!"); delay(2600) } else if (dua) { s.ucap("Biru ketuk sebelah kiri. Merah ketuk sebelah kanan."); delay(3000) }
        for (i in 3 downTo 1) { hitung = i; b.main("hitung"); besar.snapTo(1.5f); besar.animateTo(1f, tween(420)); delay(120) }; hitung = 0; b.main("mulai"); mulai() }
    LaunchedEffect(main, fase, terjeda) { if (terjeda) return@LaunchedEffect; var lalu = withFrameNanos { it }; var habis = false
        while (true) { val t = withFrameNanos { it }; val d = ((t - lalu) / 1e9f).coerceIn(0f, .1f); lalu = t
            main.forEachIndexed { i, x -> if (fase == Fase.LARI) { if (Robot.nyala) x.robot(); x.maju(d) }; val p = percik[i]
                fun sembur(n: Int, y: Float, kuat: Float, w: List<Color>) = repeat(n) { p += Percik(0f, y, (Random.nextFloat() - .45f) * 620 * kuat, (Random.nextFloat() * 700 + 120) * kuat, .35f + Random.nextFloat() * .45f, w.random(), 5 + Random.nextFloat() * 11) }
                x.kabar.forEach { (apa, y) -> when (apa) { Lari.Kabar.LOMPAT -> { b.main("lompat", .7f, .94f + Random.nextFloat() * .12f); sembur(4, 8f, .5f, listOf(Color(0xFFF6E7C8))) }; Lari.Kabar.MENDARAT -> { rata[i] = 1f; sembur(4, 6f, .4f, listOf(Color(0xFFF6E7C8))) }; Lari.Kabar.BINTANG -> { b.main("bintang", .55f, 1f + min(x.bintang % 8, 7) * .05f); sembur(3, y, .5f, listOf(Warna.Kuning)) }
                    Lari.Kabar.BARANG -> { b.main("barang"); sembur(16, y, .9f, listOf(Warna.Kuning, Warna.Merah, Color.White)) }; Lari.Kabar.TABRAK -> { b.main("tabrak"); guncang[i] = 1f; sembur(12, 60f, .9f, listOf(Color(0xFF8B7D71), Color(0xFFB9AEA2))) }; Lari.Kabar.HANCUR -> { b.main("hancur"); guncang[i] = .7f; sembur(24, 70f, 1.2f, listOf(Color(0xFF8B7D71), Color(0xFFA9713F), Color(0xFF3E9B63))) }
                    Lari.Kabar.PECAH -> { b.main("pecah"); sembur(16, y + 90, .8f, listOf(Color(0xFFBFE3EC), Color.White)) }; Lari.Kabar.CEBUR -> { b.main("cebur"); guncang[i] = .6f; sembur(22, 0f, 1.1f, listOf(Color(0xFF6FB7C6), Color(0xFFBFE3EC))) } } }; x.kabar.clear()
                guncang[i] = (guncang[i] - d * 3).coerceAtLeast(0f); rata[i] = (rata[i] - d * 6).coerceAtLeast(0f); val it2 = p.iterator(); while (it2.hasNext()) { val r = it2.next(); r.umur -= d; r.vy -= 2400 * d; r.x += (r.vx - x.laju * if (fase == Fase.LARI) .6f else 0f) * d; r.y += r.vy * d; if (r.umur <= 0) it2.remove() } }
            if (barang.intValue != main[0].barang) barang.intValue = main[0].barang; if (bintang.intValue != main[0].bintang) bintang.intValue = main[0].bintang; tik.longValue = t
            if (fase == Fase.LARI && !habis && main.any { it.sampai || it.tertangkap }) { habis = true; b.main(if (main.any { it.tertangkap }) "tangkap" else "menang"); akhir.value() } } }
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars).semantics { contentDescription = "Arena lari" }.pointerInput(main) { val jari = HashMap<PointerId, Int>()
        awaitEachGesture { do { val e = awaitPointerEvent(); e.changes.forEach { c -> if (c.changedToDown()) { val i = if (dua && c.position.x > size.width / 2) 1 else 0; jari[c.id] = i; main[i].tekan(); c.consume() } else if (c.changedToUp()) { jari.remove(c.id)?.let { main[it].lepas() }; c.consume() } } } while (e.changes.any { it.pressed }); jari.clear(); main.forEach { it.lepas() } } }) {
        Canvas(Modifier.fillMaxSize()) { val t = tik.longValue / 1e9f; val tinggi = size.height / main.size
            main.forEachIndexed { i, x -> clipRect(0f, tinggi * i, size.width, tinggi * (i + 1)) { translate(0f, tinggi * i) { lintasan(x, g, i, tinggi, t, percik[i], guncang[i], rata[i], dua) } }; if (i > 0) drawRect(Color.White, Offset(0f, tinggi * i - 4), Size(size.width, 8f)) } }
        if (!dua) Row(Modifier.align(Alignment.TopCenter).padding(top = 14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Row(Modifier.background(Color.White, RoundedCornerShape(24.dp)).padding(10.dp, 6.dp), Arrangement.spacedBy(6.dp)) { bekal.forEachIndexed { i, id -> val ada = i < barang.intValue; Lukisan("makan_$id", Modifier.size(if (hp) 34.dp else 46.dp).alpha(if (ada) 1f else .3f), saring = if (ada) null else ColorFilter.tint(Color(0xFF7D8B94))) } }
            Row(Modifier.background(Color.White, RoundedCornerShape(24.dp)).padding(14.dp, 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Ikon("star", 30.dp, null); Teks("${bintang.intValue}", 24, tebal = true, warna = Warna.Gelap) } }
        else { Teks("Ketuk kiri", 22, Modifier.align(Alignment.BottomStart).padding(18.dp).background(BIRU, RoundedCornerShape(18.dp)).padding(18.dp, 8.dp), tebal = true, warna = Color.White); Teks("Ketuk kanan", 22, Modifier.align(Alignment.BottomEnd).padding(18.dp).background(Warna.Merah, RoundedCornerShape(18.dp)).padding(18.dp, 8.dp), tebal = true, warna = Color.White) }
        if (fase == Fase.SIAP) Box(Modifier.align(Alignment.Center).scale(besar.value).background(Warna.Kuning, CircleShape).size(150.dp), Alignment.Center) { Teks("$hitung", 84, tebal = true, warna = Warna.Gelap) }
    }
}

/* ---------- menggambar satu lintasan ---------- */
private class Suasana(val tanah: Color, val pinggir: Color, val bintik: Color, val daun: Color, val gelap: Float, val palem: Boolean)
private val SUASANA = listOf(Suasana(Color(0xFFF2DCA0), Color(0xFFFBEBC0), Color(0xFFDDBF7C), Color(0xFF3E9B63), 0f, true), Suasana(Color(0xFF86BB6C), Color(0xFFA6D389), Color(0xFF6FA557), Color(0xFF3E9B63), 0f, false), Suasana(Color(0xFFE0A766), Color(0xFFF0C48A), Color(0xFFC98A4B), Color(0xFFD9713A), .12f, false), Suasana(Color(0xFF5E9A5B), Color(0xFF7DB874), Color(0xFF4A8248), Color(0xFF2C7549), .42f, true))
private fun acak(n: Int, i: Int) = ((n * 7349 + i * 1913) and 1023) / 1023f

private fun DrawScope.lintasan(x: Lari, g: Pentas, nomor: Int, tinggi: Float, t: Float, percik: List<Percik>, guncang: Float, rata: Float, dua: Boolean) {
    // Satuan lintasan ke piksel. Di layar tegak dunianya diperkecil supaya rintangan tetap kelihatan dari jauh.
    val u = min(tinggi / 1000f, size.width / if (tinggi > size.width) 1250f else 1450f); val lebar = size.width / u; val tanahY = tinggi * if (tinggi > size.width * .8f) .72f else .8f; val aku = lebar * .27f; val w = SUASANA[(x.tingkat - 1) / 2 % SUASANA.size]; val geserX = sin(t * 70) * guncang * 13 * u
    fun px(d: Float) = (d - x.jarak + aku) * u + geserX
    fun py(y: Float) = tanahY - y * u
    // langit dan bukit
    val lj = maxOf(tanahY * 1.06f * g.jauh.width / g.jauh.height, size.width * 1.2f); val tj = lj * g.jauh.height / g.jauh.width; val aj = tanahY * 1.06f - tj; val o = x.jarak * u * .1f; var n = floor(o / lj).toInt(); drawRect(Color(0xFFCFE9EE), size = Size(size.width, tinggi))
    while (n * lj - o < size.width) { val kiri = n * lj - o; val cermin = n % 2 != 0; scale(if (cermin) -1f else 1f, 1f, Offset(kiri + lj / 2, 0f)) { drawImage(g.jauh, dstOffset = IntOffset(kiri.roundToInt(), aj.roundToInt()), dstSize = IntSize(lj.roundToInt() + 1, tj.roundToInt())) }; n++ }
    // pohon di kejauhan, bergeser setengah kecepatan tanahnya
    val o2 = x.jarak * .5f; for (i in floor((o2 - 300) / 520f).toInt()..((o2 + lebar + 300) / 520f).toInt()) { val a = acak(i, 1); val xx = (i * 520 + a * 260 - o2) * u; val b = (.75f + acak(i, 2) * .5f) * u; pohon(xx, tanahY + 6 * u, b, w.daun, w.palem && acak(i, 3) > .35f) }
    if (w.gelap > 0) drawRect(Color(0xFF10234A), size = Size(size.width, tanahY), alpha = w.gelap)
    // tanah
    drawRect(w.tanah, Offset(0f, tanahY), Size(size.width, tinggi - tanahY)); drawRect(w.pinggir, Offset(0f, tanahY), Size(size.width, 20 * u))
    for (i in floor((x.jarak - aku - 200) / 150f).toInt()..((x.jarak + lebar) / 150f).toInt()) { val a = acak(i, 4); val xx = px(i * 150 + a * 90); drawOval(w.bintik, Offset(xx, tanahY + (46 + acak(i, 5) * 120) * u), Size((26 + a * 34) * u, 12 * u)); if (a > .7f) for (q in -1..1) drawLine(w.daun, Offset(xx + q * 6 * u, tanahY + 2 * u), Offset(xx + q * 15 * u, tanahY - 24 * u), 5 * u, StrokeCap.Round) }
    // garis akhir
    val gx = px(x.panjang); if (gx < size.width + 400 * u) { for (q in 0..1) drawRect(Color(0xFF9C6B43), Offset(gx + q * 250 * u - 9 * u, py(430f)), Size(18 * u, 430 * u)); for (a in 0 until 10) for (q in 0 until 2) drawRect(if ((a + q) % 2 == 0) Color.White else Warna.Gelap, Offset(gx + a * 25 * u, py(430f) + q * 25 * u), Size(25 * u, 25 * u)) }
    for (r in x.rintangan) { val a = px(r.x); if (a > size.width + 60 || a + r.l * u < -60 || r.hancur) continue; halangan(r, a, tanahY, u, t, tinggi) }
    for (p in x.pungut) { if (p.diambil) continue; val a = px(p.x); if (a > size.width + 90 || a < -90) continue; val yy = py(p.y) + sin(t * 4 + p.x) * 7 * u
        if (p.barang) { val d = 128 * u; val ke = x.pungut.filter { it.barang }.indexOf(p); drawCircle(Color.White, d * .66f, Offset(a, yy), alpha = .55f); drawImage(g.bekal[ke % g.bekal.size], dstOffset = IntOffset((a - d / 2).roundToInt(), (yy - d / 2).roundToInt()), dstSize = IntSize(d.roundToInt(), d.roundToInt())) }
        else { val d = 54 * u; scale(abs(sin(t * 2.6f + p.x * .01f)) * .5f + .5f, 1f, Offset(a, yy)) { drawImage(g.bintang, dstOffset = IntOffset((a - d / 2).roundToInt(), (yy - d / 2).roundToInt()), dstSize = IntSize(d.roundToInt(), d.roundToInt())) } } }
    // buaya mendekat tiap kali tersandung
    if (x.dikejar) { val d = 330 * u; val bx = (aku - 235 - x.jauh * 560) * u - d / 2 + geserX; if (bx > -d) { val lompat = abs(sin(t * 9)) * 16 * u; rotate(sin(t * 9) * 4, Offset(bx + d / 2, tanahY)) { drawImage(g.buaya, dstOffset = IntOffset(bx.roundToInt(), (tanahY - d * .84f - lompat).roundToInt()), dstSize = IntSize(d.roundToInt(), d.roundToInt())) } } }
    // hewannya sendiri
    val d = (when (x.hewan) { "gajah", "jerapah", "badak" -> 232f; "semut", "lebah" -> 170f; else -> 200f }) * u; val hx = aku * u + geserX; val jalan = x.jarak / 62f; val udara = !x.diTanah; val naik = if (udara) 0f else abs(sin(jalan)) * 17 * u * min(1f, x.laju / 300f); val hy = py(x.y) - naik
    drawOval(Color.Black, Offset(hx - d * .32f, tanahY - 9 * u), Size(d * .64f, 20 * u), alpha = (.24f - x.y * .0004f).coerceAtLeast(.05f))
    val putar = if (x.sandung > 0) sin(t * 34) * 15 else if (udara) (-x.vy / 1720f * 13).coerceIn(-13f, 15f) else sin(jalan) * 4
    rotate(putar, Offset(hx, hy - d / 2)) { scale(1 + rata * .16f, 1 - rata * .16f, Offset(hx, hy)) { drawImage(g.hewan[nomor], dstOffset = IntOffset((hx - d / 2).roundToInt(), (hy - d * .95f).roundToInt()), dstSize = IntSize(d.roundToInt(), d.roundToInt()), alpha = if (x.kebal > 0 && (t * 11).toInt() % 2 == 0) .45f else 1f) } }
    if (x.gelembung) { drawCircle(Color(0xFFBFE3EC), d * .6f, Offset(hx, hy - d * .47f), alpha = .32f); drawCircle(Color.White, d * .6f, Offset(hx, hy - d * .47f), style = Stroke(5 * u), alpha = .85f); drawArc(Color.White, 200f, 50f, false, Offset(hx - d * .47f, hy - d * .94f), Size(d * .94f, d * .94f), style = Stroke(9 * u, cap = StrokeCap.Round)) }
    for (i in 0 until x.sisaKuat) drawCircle(Warna.Merah, 11 * u, Offset(hx - 16 * u + i * 32 * u, hy - d * 1.04f))
    for (p in percik) drawCircle(p.warna, p.r * u, Offset(hx + p.x * u, tanahY - p.y * u), alpha = (p.umur * 3).coerceIn(0f, 1f))
    if (dua) { val pita = if (nomor == 0) BIRU else Warna.Merah; val l = size.width * .5f; val kiri = size.width * .25f; val yy = 26 * u + 8; drawRoundRect(Color.White, Offset(kiri, yy), Size(l, 22 * u + 8), CornerRadius(20f)); drawRoundRect(pita, Offset(kiri, yy), Size(maxOf(20f, l * (x.jarak / x.panjang).coerceIn(0f, 1f)), 22 * u + 8), CornerRadius(20f)) }
    else { val l = size.width * .42f; val kiri = size.width * .29f; val yy = tinggi - 26 * u - 14; drawRoundRect(Color.White, Offset(kiri, yy), Size(l, 14 * u + 5), CornerRadius(20f), alpha = .8f); val a = kiri + l * (x.jarak / x.panjang).coerceIn(0f, 1f); drawRoundRect(Warna.Merah, Offset(kiri, yy), Size(maxOf(12f, a - kiri), 14 * u + 5), CornerRadius(20f)) }
}
private fun DrawScope.pohon(x: Float, y: Float, b: Float, daun: Color, palem: Boolean) {
    if (palem) { val p = Path().apply { moveTo(x - 12 * b, y); quadraticTo(x + 14 * b, y - 150 * b, x + 46 * b, y - 290 * b); lineTo(x + 66 * b, y - 286 * b); quadraticTo(x + 40 * b, y - 150 * b, x + 20 * b, y); close() }; drawPath(p, Color(0xFFA57B52)); for (a in listOf(-160f, -120f, -62f, -20f, 20f)) rotate(a, Offset(x + 56 * b, y - 290 * b)) { drawOval(daun, Offset(x + 56 * b, y - 312 * b), Size(150 * b, 40 * b)) }; drawCircle(Color(0xFF7A4B28), 15 * b, Offset(x + 50 * b, y - 276 * b)); drawCircle(Color(0xFF7A4B28), 15 * b, Offset(x + 72 * b, y - 272 * b)) }
    else { drawRoundRect(Color(0xFF9C6B43), Offset(x - 14 * b, y - 150 * b), Size(28 * b, 150 * b), CornerRadius(8 * b)); for ((dx, dy, r) in listOf(Triple(-52f, -170f, 66f), Triple(50f, -176f, 70f), Triple(0f, -236f, 82f))) drawCircle(daun, r * b, Offset(x + dx * b, y + dy * b)); drawCircle(Color.White, 60 * b, Offset(x - 18 * b, y - 256 * b), alpha = .12f) }
}
private fun DrawScope.halangan(r: Rintangan, a: Float, tanah: Float, u: Float, t: Float, tinggi: Float) { val l = r.l * u; val h = r.t * u
    when (r.jenis) {
        Halang.BATU -> { val n = if (r.l > 120) 2 else 1; for (i in 0 until n) { val x = a + i * l / n; val b = l / n; drawPath(Path().apply { moveTo(x, tanah + 6 * u); quadraticTo(x - 4 * u, tanah - h * .8f, x + b * .34f, tanah - h); quadraticTo(x + b * .9f, tanah - h * 1.02f, x + b, tanah + 6 * u); close() }, Color(0xFF8C9BA5)); drawPath(Path().apply { moveTo(x + b * .55f, tanah + 6 * u); quadraticTo(x + b * .8f, tanah - h * .5f, x + b * .62f, tanah - h * .98f); quadraticTo(x + b * .95f, tanah - h * .8f, x + b, tanah + 6 * u); close() }, Color(0xFF6E7F8A)) } }
        Halang.SEMAK -> { for ((dx, rr) in listOf(.22f to .34f, .78f to .34f, .5f to .46f)) drawCircle(Color(0xFF2C7549), l * rr, Offset(a + l * dx, tanah - h * .38f)); drawCircle(Color(0xFF3E9B63), l * .3f, Offset(a + l * .42f, tanah - h * .56f)); for ((dx, dy) in listOf(.25f to .5f, .5f to .3f, .72f to .55f, .56f to .78f)) drawCircle(Warna.Merah, 8 * u, Offset(a + l * dx, tanah - h * dy)) }
        Halang.KAYU -> { drawRoundRect(Color(0xFFA9713F), Offset(a, tanah - h), Size(l, h + 5 * u), CornerRadius(h * .5f)); drawRect(Color(0xFF85552B), Offset(a + h * .5f, tanah - h * .3f), Size(l - h, h * .12f)); drawCircle(Color(0xFFE0B27A), h * .5f, Offset(a + l - h * .48f, tanah - h * .48f)); drawCircle(Color(0xFFA9713F), h * .3f, Offset(a + l - h * .48f, tanah - h * .48f), style = Stroke(5 * u)); drawCircle(Color(0xFFA9713F), h * .1f, Offset(a + l - h * .48f, tanah - h * .48f)) }
        Halang.LUBANG -> { drawRect(Color(0xFF2F7F95), Offset(a, tanah), Size(l, tinggi - tanah)); drawRect(Color(0xFF6FB7C6), Offset(a, tanah + 16 * u), Size(l, 26 * u)); clipRect(a, tanah, a + l, tinggi) { for (i in 0..4) drawOval(Color.White, Offset(a + ((i * 74 + t * 46) % (r.l + 74) - 74) * u, tanah + 14 * u), Size(50 * u, 11 * u), alpha = .7f) } }
        Halang.PAGAR -> { for (i in 0..1) drawRoundRect(Color(0xFFF4F7F8), Offset(a + i * (l - 12 * u), tanah - h), Size(12 * u, h + 4 * u), CornerRadius(5 * u)); for (q in 0..1) for (i in 0..2) drawRect(if ((i + q) % 2 == 0) Warna.Merah else Color.White, Offset(a - 14 * u + i * (l + 28 * u) / 3, tanah - h + (10 + q * 52) * u), Size((l + 28 * u) / 3, 26 * u)) }
    } }

/* ---------- sesudah lari ---------- */
@Composable
private fun BoxScope.Papan(isi: @Composable ColumnScope.() -> Unit) { val muncul = remember { Animatable(.6f) }; LaunchedEffect(Unit) { muncul.animateTo(1f, spring(dampingRatio = .6f, stiffness = 300f)) }
    Column(Modifier.align(Alignment.Center).padding(16.dp).scale(muncul.value).widthIn(max = 640.dp).background(Color.White, RoundedCornerShape(32.dp)).padding(30.dp, 24.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally, isi) }
@Composable
private fun BoxScope.Tertangkap(hewan: String, lagi: () -> Unit) { val s = LokalSuara.current; val hp = LokalUkuran.current == Ukuran.HP; LaunchedEffect(Unit) { delay(700); s.ucap("Kena! Buayanya cuma mau kenalan.") }
    Papan { Row(verticalAlignment = Alignment.CenterVertically) { Lukisan("hewan_buaya", Modifier.size(if (hp) 130.dp else 180.dp)); Lukisan("hewan_$hewan", Modifier.size(if (hp) 110.dp else 150.dp).graphicsLayer { scaleX = -1f }) }
        Teks("Kena!", 48, tebal = true, warna = Warna.Gelap); Teks("Buayanya cuma mau kenalan.", 24, warna = Warna.Gelap, rata = TextAlign.Center); Tombol("Lari lagi!", { s.diam(); lagi() }, Modifier.fillMaxWidth(), utama = true, ukuran = 28, tinggi = 78.dp) } }
@Composable
private fun BoxScope.Lolos(x: Lari, bekal: List<String>, lagi: () -> Unit, ganti: () -> Unit, lanjut: () -> Unit) { val s = LokalSuara.current; val k = LokalKemajuan.current; val hp = LokalUkuran.current == Ukuran.HP; var buka by remember { mutableStateOf(false) }; val dapat = bekal.take(x.barang)
    if (buka) { HewanBaru { buka = false }; return }
    LaunchedEffect(Unit) { delay(900); if (dapat.isEmpty()) s.ucap("Hebat! Kamu lolos dari buaya.") else s.ucap("Hebat! Kamu lolos dari buaya.", "Makanannya dapat! Sekarang waktunya makan.") }; Kertas()
    Papan { Teks("Lolos dari buaya!", 42, tebal = true, warna = Warna.Gelap, rata = TextAlign.Center); if (dapat.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { dapat.forEach { id -> Column(horizontalAlignment = Alignment.CenterHorizontally) { Lukisan("makan_$id", Modifier.size(if (hp) 78.dp else 104.dp)); Teks(Isi.makanan(id).nama, 17, tebal = true, warna = Warna.Gelap) } } }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Ikon("star", 36.dp, null); Teks("+${x.bintang}", 30, tebal = true, warna = Warna.Gelap) }; TabunganHewan(Modifier.background(Color(0xFFE6F1F3), RoundedCornerShape(16.dp)).padding(12.dp, 8.dp))
        if (k.bisaBuka) Tombol("Buka hewan baru!", { s.diam(); buka = true }, Modifier.fillMaxWidth(), utama = true, ukuran = 26, tinggi = 72.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Tombol("Lari lagi", { s.diam(); if (k.hewanPilih != x.hewan) ganti() else lagi() }, warna = Color(0xFFE6F1F3), tepi = Color(0xFFB9D0D5), tinta = Warna.Gelap); Tombol("Lanjut", { s.diam(); lanjut() }, utama = !k.bisaBuka) } } }
@Composable
private fun BoxScope.Juara(main: List<Lari>, lagi: () -> Unit, lanjut: () -> Unit) { val s = LokalSuara.current; val k = LokalKemajuan.current; val hp = LokalUkuran.current == Ukuran.HP; val i = if (main[0].jarak >= main[1].jarak) 0 else 1; val nama = if (i == 0) "biru" else "merah"
    LaunchedEffect(Unit) { k.tabung(15); delay(800); s.ucap("Pemain $nama menang! Salaman dulu, yuk.") }; Kertas()
    Papan { Box(Modifier.background(if (i == 0) Color(0xFFCFE0F2) else Color(0xFFF8D5CF), RoundedCornerShape(24.dp)).padding(20.dp, 10.dp)) { Lukisan("hewan_${main[i].hewan}", Modifier.size(if (hp) 130.dp else 180.dp)) }; Teks("Pemain $nama menang!", 40, tebal = true, warna = Warna.Gelap, rata = TextAlign.Center); Teks("Salaman dulu, yuk.", 24, warna = Warna.Gelap)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Tombol("Balapan lagi", { s.diam(); lagi() }, warna = Color(0xFFE6F1F3), tepi = Color(0xFFB9D0D5), tinta = Warna.Gelap); Tombol("Lanjut", { s.diam(); lanjut() }, utama = true) } } }
