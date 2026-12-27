package id.temandiet

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** Pose satu saat. Tangan dan kaki cukup disebut ujungnya, siku dan lututnya dihitung. Angka ketiga berarti letaknya dihitung dari badan. */
class Pose(private val a: Map<String, FloatArray>) {
    private fun satu(k: String, d: Float = 0f) = a[k]?.get(0) ?: d
    val h get() = a.getValue("h"); val t get() = satu("t"); val k get() = satu("k"); val td get() = a.getValue("td"); val tb get() = a.getValue("tb"); val kd get() = a.getValue("kd"); val kb get() = a.getValue("kb")
    val sd get() = satu("sd", 1f); val sb get() = satu("sb", 1f); val gd get() = satu("gd", -1f); val gb get() = satu("gb", -1f); val fd get() = satu("fd"); val fb get() = satu("fb"); val genggam get() = satu("genggam")
    fun campur(b: Pose, u: Float) = Pose(a.mapValues { (k, x) -> val y = b.a[k] ?: x; FloatArray(x.size) { x[it] + ((y.getOrNull(it) ?: x[it]) - x[it]) * u } })
}
class Alatan(val nama: String, val x: FloatArray, val pihak: String)
class Peragaan(val id: String, val nama: String, val otot: List<String>, val kunci: List<Pose>, val cara: List<String>, val jaga: String, val alat: List<Alatan>, val fasa: List<String>, val tempo: List<Float>, val jenis: String) {
    /** Kotak yang memuat seluruh gerakan, supaya kameranya diam dan orangnya selalu utuh. */
    val bingkai: Rect by lazy { var k = Rect(1000f, 1000f, -1000f, 126f)
        kunci.forEach { p -> Sendi(p).titik.forEach { (x, y) -> k = Rect(min(k.left, x - 9), min(k.top, y - 9), maxOf(k.right, x + 9), 126f) } }
        alat.forEach { a -> when (a.nama) { "kursi" -> k = Rect(min(k.left, a.x[0] - 17), min(k.top, a.x[1] - 40), maxOf(k.right, a.x[0] + 17), 126f); "sandaran" -> k = Rect(k.left, k.top, maxOf(k.right, a.x[0] + 31), 126f); "meja" -> k = Rect(k.left, k.top, maxOf(k.right, a.x[0] + 45), 126f); "tembok" -> k = Rect(min(k.left, a.x[0] - 12), k.top, maxOf(k.right, a.x[0] + 12), 126f) } }; k }
    /** Pose pada detik ke-s, nomor fasanya, dan sejauh mana fasa itu berjalan. */
    fun pada(s: Float, tempoKhusus: List<Float>? = null): Triple<Pose, Int, Float> {
        fun halus(u: Float) = u * u * (3 - 2 * u)
        if (jenis == "tahan") { val u = (1 - cos(s / tempo[0] * PI.toFloat())) / 2; return Triple(kunci[0].campur(kunci[1], u), 0, u) }
        val (a, b, c) = (tempoKhusus ?: tempo); val jeda = if (a < .5f) 0f else .35f; val putaran = a + b + c + jeda; val ke = (s / putaran).toInt(); val u = s - ke * putaran
        val dari = kunci[(ke * 2) % kunci.size]; val ke2 = kunci[(ke * 2 + 1) % kunci.size]
        return if (u < a) Triple(dari.campur(ke2, halus(u / a)), 0, u / a) else if (u < a + b) Triple(ke2, 1, (u - a) / b) else if (u < a + b + c) Triple(ke2.campur(dari, halus((u - a - b) / c)), 2, (u - a - b) / c) else Triple(dari, 3, 0f)
    }
}
object Peragawan {
    private var semua = emptyMap<String, Peragaan>(); private var peta = emptyList<Pair<String, String>>()
    fun muat(ctx: Context) { if (semua.isNotEmpty()) return
        val j = JSONObject(ctx.assets.open("gerakan.json").use { it.bufferedReader().readText() }); fun larik(a: JSONArray) = FloatArray(a.length()) { a.getDouble(it).toFloat() }
        semua = j.getJSONObject("gerakan").let { o -> o.kunci().associateWith { id -> o.getJSONObject(id).let { g ->
            Peragaan(id, g.getString("nama"), g.getJSONArray("otot").teks(), g.getJSONArray("kunci").obj { p -> Pose(p.kunci().associateWith { k -> p.optJSONArray(k)?.let { larik(it) } ?: floatArrayOf(p.getDouble(k).toFloat()) }) }, g.getJSONArray("cara").teks(), g.getString("jaga"),
                g.getJSONArray("alat").larik { a -> Alatan(a.getString(0), (1 until a.length()).mapNotNull { a.getString(it).toFloatOrNull() }.toFloatArray(), if (a.length() > 1) a.getString(1) else "") }, g.getJSONArray("fasa").teks(), larik(g.getJSONArray("tempo")).toList(), g.getString("jenis")) } } }
        peta = j.getJSONObject("peta").let { o -> o.kunci().map { it to o.getString(it) } }.sortedByDescending { it.first.length } }
    /** Gerakan untuk nama di program. Superset seperti "row + deadlift" menghasilkan dua. */
    fun cari(nama: String): List<Peragaan> = nama.removePrefix("Superset: ").let { n -> if (n.startsWith("Plank +") || n.startsWith("EMOM").not() && '+' !in n) listOf(n) else if (n.startsWith("EMOM")) listOf("goblet squat", "push-up").filter { it in n } else n.split(" + ") }
        .mapNotNull { x -> val y = x.replace(Regex("^\\d+\\s+"), ""); (peta.firstOrNull { y.startsWith(it.first) } ?: peta.firstOrNull { y.startsWith(it.first, ignoreCase = true) })?.let { semua[it.second] } }.distinct()
}

/* ---- rangka ---- */
private const val KEPALA = 7f; private const val BADAN = 31f; private const val LENGAN = 17f; private const val HASTA = 15.5f; private const val PAHA = 25f; private const val BETIS = 25f
private fun rad(d: Float) = d * PI.toFloat() / 180
private class Ruas(val tengah: Offset, val ujung: Offset)
private fun ruas(a: Offset, tuju: Offset, l1: Float, l2: Float, arah: Float): Ruas { var b = tuju; var d = hypot(b.x - a.x, b.y - a.y); val maks = l1 + l2 - .05f
    if (d > maks) { b = Offset(a.x + (b.x - a.x) * maks / d, a.y + (b.y - a.y) * maks / d); d = maks }; d = maxOf(d, abs(l1 - l2) + .05f)
    val u = atan2(b.y - a.y, b.x - a.x) + acos(((l1 * l1 + d * d - l2 * l2) / (2 * l1 * d)).coerceIn(-1f, 1f)) * arah; return Ruas(Offset(a.x + cos(u) * l1, a.y + sin(u) * l1), b) }
private class Sendi(p: Pose) {
    private val a = rad(p.t); private val h0 = Offset(p.h[0], p.h[1])
    fun lokal(x: Float, y: Float) = Offset(h0.x + cos(a) * x + sin(a) * y, h0.y + sin(a) * x - cos(a) * y)
    fun titik(q: FloatArray) = if (q.size > 2) lokal(q[0], q[1]) else Offset(q[0], q[1])
    val h = h0; val bahu = lokal(0f, BADAN); val n = rad(p.t + p.k)
    val leher = Offset(bahu.x + sin(n) * 4, bahu.y - cos(n) * 4); val kepala = Offset(bahu.x + sin(n) * 13.5f + cos(n) * 1.5f, bahu.y - cos(n) * 13.5f + sin(n) * 1.5f)
    val td = ruas(bahu, titik(p.td), LENGAN, HASTA, p.sd); val tb = ruas(bahu, titik(p.tb), LENGAN, HASTA, p.sb); val kd = ruas(h, titik(p.kd), PAHA, BETIS, p.gd); val kb = ruas(h, titik(p.kb), PAHA, BETIS, p.gb)
    val dada = lokal(1.5f, 21f); val perut = lokal(.8f, 9f)
    val titik get() = listOf(kepala, bahu, h, td.tengah, td.ujung, tb.tengah, tb.ujung, kd.tengah, kd.ujung, kb.tengah, kb.ujung)
}

/* ---- menggambar ---- */
private fun DrawScope.kapsul(a: Offset, ra: Float, b: Offset, rb: Float, w: Color) { val d = maxOf(hypot(b.x - a.x, b.y - a.y), .01f); val u = atan2(b.y - a.y, b.x - a.x); val v = acos(((ra - rb) / d).coerceIn(-1f, 1f)); val g = 180 / PI.toFloat()
    drawPath(Path().apply { arcTo(Rect(a, ra), (u + v) * g, 360 - 2 * v * g, true); arcTo(Rect(b, rb), (u - v) * g, 2 * v * g, false); close() }, w) }
private fun DrawScope.garis(w: Color, l: Float, t: List<Offset>) = drawPath(Path().apply { t.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }, w, style = Stroke(l, cap = StrokeCap.Round, join = StrokeJoin.Round))
private fun DrawScope.dumbel(o: Offset, sudut: Float, w: Color) = rotate(sudut, o) { drawRect(w, Offset(o.x - 6, o.y - 1.3f), Size(12f, 2.6f)); for (q in intArrayOf(-1, 1)) { drawRoundRect(w, Offset(o.x + q * 7 - 2.2f, o.y - 5), Size(4.4f, 10f), CornerRadius(1.4f)); drawRoundRect(w, Offset(o.x + q * 10.3f - 1.3f, o.y - 3.6f), Size(2.6f, 7.2f), CornerRadius(1f)) } }
private fun DrawScope.lengan(s: Sendi, r: Ruas, w: Color, otot: Color, dekat: Boolean, yang: List<String>) { kapsul(s.bahu, 5.2f, r.tengah, 3.7f, if (dekat && "lengan" in yang) otot else w); kapsul(r.tengah, 3.6f, r.ujung, 2.5f, if (dekat && "hasta" in yang) otot else w)
    kapsul(r.ujung, 2.8f, Offset(r.ujung.x + (r.ujung.x - r.tengah.x) * .18f, r.ujung.y + (r.ujung.y - r.tengah.y) * .18f), 2.3f, w); if (dekat && "bahu" in yang) drawCircle(otot, 5.3f, s.bahu) }
private fun DrawScope.kaki(s: Sendi, r: Ruas, telapak: Float, w: Color, otot: Color, dekat: Boolean, yang: List<String>) { kapsul(s.h, 7.4f, r.tengah, 4.7f, if (dekat && "paha" in yang) otot else w); kapsul(r.tengah, 4.6f, r.ujung, 2.9f, if (dekat && "betis" in yang) otot else w); val a = rad(telapak)
    kapsul(Offset(r.ujung.x - 1.5f * cos(a), r.ujung.y - 1.5f * sin(a) + 1.2f), 2.9f, Offset(r.ujung.x + 8 * cos(a), r.ujung.y + 8 * sin(a) + 2), 2f, w) }

/** Orang dan alatnya dalam satuan rangka. Lantai ada di 125. */
private fun DrawScope.adegan(g: Peragaan, p: Pose, w: Warna, putaran: Float) { val s = Sendi(p); val L = 125f; val o = g.otot; fun alat(n: String) = g.alat.filter { it.nama == n }
    // Tembok: garis tegak dengan bidang tipis di sisi yang jauh dari orangnya.
    alat("tembok").forEach { (x) -> val kiri = x < s.h.x; drawRect(w.b2, Offset(if (kiri) x - 10 else x, L - 118), Size(10f, 118f)); garis(w.b4, 3f, listOf(Offset(x, L), Offset(x, L - 118))) }
    alat("matras").forEach { drawRoundRect(w.b4, Offset(it.x[0], L - 2.2f), Size(it.x[1] - it.x[0], 2.6f), CornerRadius(1.3f)) }
    alat("kursi").forEach { (x, y, a) -> garis(w.b4, 3f, listOf(Offset(x - 15 * a, y - 38), Offset(x - 12 * a, y), Offset(x + 12 * a, y))); garis(w.b4, 3f, listOf(Offset(x - 12 * a, y), Offset(x - 14.5f * a, L))); garis(w.b4, 3f, listOf(Offset(x + 11 * a, y), Offset(x + 13 * a, L))) }
    alat("sandaran").forEach { (x, y) -> garis(w.b4, 3f, listOf(Offset(x - 1, y), Offset(x + 3, L - 22), Offset(x + 27, L - 22))); garis(w.b4, 3f, listOf(Offset(x + 3, L - 22), Offset(x + 1, L))); garis(w.b4, 3f, listOf(Offset(x + 26, L - 22), Offset(x + 28, L))) }
    alat("meja").forEach { (x, y) -> garis(w.b4, 3.2f, listOf(Offset(x, y), Offset(x + 42, y))); garis(w.b4, 3.2f, listOf(Offset(x + 5, y), Offset(x + 5, L))); garis(w.b4, 3.2f, listOf(Offset(x + 38, y), Offset(x + 38, L))) }
    if (alat("stepper").isNotEmpty()) { garis(w.b4, 3f, listOf(Offset(84f, L - 1), Offset(126f, L - 1))); garis(w.b4, 2.4f, listOf(Offset(88f, L - 2), Offset(s.kb.ujung.x + 4, s.kb.ujung.y + 5))); garis(w.b5, 3f, listOf(Offset(s.kb.ujung.x - 4, s.kb.ujung.y + 4.5f), Offset(s.kb.ujung.x + 11, s.kb.ujung.y + 4.5f))) }
    if (alat("tali").isNotEmpty()) { val u = s.td.ujung; val bawah = cos(putaran * 2 * PI.toFloat()); val y = if (bawah > 0) L + 6 else -4f; drawPath(Path().apply { moveTo(u.x + 2, u.y); cubicTo(u.x + 26, y, u.x - 44, y, u.x - 2, u.y) }, w.besi, style = Stroke(1.3f)) }
    alat("dumbel").firstOrNull { it.pihak == "b" }?.let { dumbel(Offset(s.tb.ujung.x + 1, s.tb.ujung.y + 1), it.x.last(), w.b4) }
    lengan(s, s.tb, w.jauh, w.otot, false, o); kaki(s, s.kb, p.fb, w.jauh, w.otot, false, o)
    kapsul(s.leher, 3.4f, s.kepala, 3.4f, w.badan); rotate(s.n * 180 / PI.toFloat(), s.kepala) { drawOval(w.badan, Offset(s.kepala.x - KEPALA * .9f, s.kepala.y - KEPALA * 1.08f), Size(KEPALA * 1.8f, KEPALA * 2.16f)) }
    kapsul(s.h, 7.8f, s.perut, 7.1f, if ("bokong" in o) w.otot else w.badan); kapsul(s.perut, 7.1f, s.dada, 8.8f, if ("perut" in o) w.otot else w.badan)
    kapsul(s.dada, 8.8f, Offset(s.dada.x + (s.bahu.x - s.dada.x) * .75f, s.dada.y + (s.bahu.y - s.dada.y) * .75f), 6.6f, if ("dada" in o || "punggung" in o) w.otot else w.badan)
    alat("plankbar").forEach { (x) -> garis(w.besi, 3.2f, listOf(Offset(x - 13, L - 6), Offset(x + 13, L - 6))); garis(w.besi, 2.6f, listOf(Offset(x - 11, L - 6), Offset(x - 11, L - 1))); garis(w.besi, 2.6f, listOf(Offset(x + 11, L - 6), Offset(x + 11, L - 1))) }
    alat("bar").forEach { (x) -> garis(w.besi, 2.6f, listOf(Offset(x - 6, L - 1), Offset(x - 6, L - 6.5f), Offset(x + 6, L - 6.5f), Offset(x + 6, L - 1))) }
    if (alat("stepper").isNotEmpty()) { garis(w.besi, 3.2f, listOf(Offset(s.kd.ujung.x - 4, s.kd.ujung.y + 4.5f), Offset(s.kd.ujung.x + 11, s.kd.ujung.y + 4.5f))); garis(w.b4, 2.4f, listOf(Offset(124f, L - 2), Offset(s.kd.ujung.x + 4, s.kd.ujung.y + 5))) }
    if (alat("roller").isNotEmpty()) { val r = Offset((s.td.ujung.x + s.tb.ujung.x) / 2, L - 8); drawCircle(w.b4, 8f, r); drawCircle(w.besi, 3f, r) }
    kaki(s, s.kd, p.fd, w.badan, w.otot, true, o); lengan(s, s.td, w.badan, w.otot, true, o)
    alat("dumbel").firstOrNull { it.pihak == "d" }?.let { dumbel(Offset(s.td.ujung.x + 1, s.td.ujung.y + 1), if (it.x.last() == 90f) 90 + p.t else it.x.last(), w.besi) }
    if (alat("gripper").isNotEmpty()) { val x = s.td.ujung.x + 4; val y = s.td.ujung.y - 1; val q = 3 + 7 * p.genggam; garis(w.besi, 2.2f, listOf(Offset(x, y - 9), Offset(x - 1, y + 2))); garis(w.besi, 2.2f, listOf(Offset(x, y - 9), Offset(x + q, y + 3))); drawCircle(w.besi, 2.2f, Offset(x, y - 10), style = Stroke(1.5f)) }
}
private operator fun Alatan.component1() = x[0]
private operator fun Alatan.component2() = x[1]
private operator fun Alatan.component3() = x[2]

/** Jam peraga dalam nanodetik, dipakai bersama oleh orangnya dan petunjuk temponya. */
@Composable
fun jamPeraga(kunci: Any?, jalan: Boolean = true): LongState { val t = remember(kunci) { mutableLongStateOf(0L) }
    LaunchedEffect(kunci, jalan) { if (jalan) { var lalu = withFrameNanos { it }; while (true) withFrameNanos { val d = it - lalu; lalu = it; t.longValue += minOf(d, 100_000_000L) } } }; return t }
/** Panggung peraga. Orangnya digambar ulang tiap bingkai tanpa menyusun ulang layarnya. */
@Composable
fun Peraga(g: Peragaan, waktu: LongState, modifier: Modifier = Modifier, tempo: List<Float>? = null, latar: Boolean = true) {
    val w = LokalWarna.current
    Canvas(modifier.semantics { contentDescription = "Peraga ${g.nama}" }) {
        val s = waktu.longValue / 1e9f; val p = g.pada(s, tempo).first; val k = g.bingkai
        val lantai = size.height * (if (latar) .9f else .94f); val skala = minOf(size.width * .86f / k.width, (lantai - size.height * .06f) / k.height, size.height / (if (latar) 92f else 78f))
        if (latar) { listOf(.34f to w.b1, .62f to w.b2).forEachIndexed { n, (y, warna) -> drawPath(Path().apply { moveTo(0f, size.height); var x = 0f; while (x <= size.width + 8) { lineTo(x, size.height * y + sin(x / size.width * 5f + n * 2.1f) * size.height * .018f); x += 8 }; lineTo(size.width, size.height); close() }, warna) }; drawRect(w.b3, Offset(0f, lantai), Size(size.width, size.height - lantai)) }
        withTransform({ translate(size.width / 2 - k.center.x * skala, lantai - 125f * skala); scale(skala, skala, Offset.Zero) }) { adegan(g, p, w, if (g.tempo[0] < .5f) (s / (g.tempo.sum())) else 0f) }
    }
}
/** Gambar diam kecil dari puncak gerakannya. */
@Composable
fun PeragaKecil(g: Peragaan, modifier: Modifier = Modifier) { val w = LokalWarna.current
    Canvas(modifier) { val k = g.bingkai; val lantai = size.height * .88f; val skala = minOf(size.width * .84f / k.width, lantai * .9f / k.height, size.height / 74f); withTransform({ translate(size.width / 2 - k.center.x * skala, lantai - 125f * skala); scale(skala, skala, Offset.Zero) }) { adegan(g, g.kunci[1], w, 0f) } } }
