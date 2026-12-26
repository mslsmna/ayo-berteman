package id.ayoberteman

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

/**
 * Raut wajah dalam angka, supaya perpindahannya mulus. Koordinatnya memakai kotak gambar 240 x 300.
 * alis: tinggi ujung luar, tinggi ujung dalam, dan lengkungnya. senyum: ke atas positif. ternganga: bukaan mulut waktu diam.
 */
private class Raut(val alisLuar: Float, val alisDalam: Float, val alisTengah: Float, val senyum: Float, val lebarMulut: Float, val ternganga: Float, val merem: Float, val melotot: Float)
private val RAUT = mapOf(
    "" to Raut(110f, 108f, 105f, 10f, 14f, 0f, 0f, 0f),
    "happy" to Raut(108f, 106f, 101f, 12f, 19f, .55f, 1f, 0f),
    "sad" to Raut(114f, 106f, 110f, -10f, 14f, 0f, 0f, 0f),
    "angry" to Raut(110f, 120f, 115f, -10f, 16f, 0f, 0f, 0f),
    "scared" to Raut(106f, 104f, 98f, 2f, 9f, .6f, 0f, 1f),
)
private val TINTA = Color(0xFF2A1D15); private val MULUT = Color(0xFF7B2F2B); private val BIBIR = Color(0xFF6A2A22); private val LIDAH = Color(0xFFE8857A)
private val BERAMBUT_BELAKANG = setOf("dinda", "sari", "nona")

/**
 * Teman yang hidup: bernapas, berkedip, dan mulutnya mengikuti keras suara waktu bicara.
 * [bicara] menyala selama kalimatnya sendiri yang sedang terdengar.
 */
@Composable
fun Tokoh(id: String, suasana: String, modifier: Modifier = Modifier, bicara: Boolean = false, siluet: Boolean = false) {
    val s = LokalSuara.current; val r = RAUT[suasana] ?: RAUT.getValue("")
    val halus = spring<Float>(stiffness = Spring.StiffnessMediumLow)
    val alisLuar by animateFloatAsState(r.alisLuar, halus, label = "alisLuar"); val alisDalam by animateFloatAsState(r.alisDalam, halus, label = "alisDalam"); val alisTengah by animateFloatAsState(r.alisTengah, halus, label = "alisTengah")
    val senyum by animateFloatAsState(r.senyum, halus, label = "senyum"); val lebar by animateFloatAsState(r.lebarMulut, halus, label = "lebar"); val ternganga by animateFloatAsState(if (bicara) 0f else r.ternganga, halus, label = "ternganga")
    val merem by animateFloatAsState(if (bicara) 0f else r.merem, tween(160), label = "merem"); val melotot by animateFloatAsState(r.melotot, tween(160), label = "melotot")
    val sedih by animateFloatAsState(if (suasana == "sad") 1f else 0f, spring(stiffness = 90f), label = "sedih")
    val gerak = rememberInfiniteTransition(label = "napas"); val napas by gerak.animateFloat(0f, 6.2832f, infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "napas")
    val miring by gerak.animateFloat(-1f, 1f, infiniteRepeatable(tween(3700), RepeatMode.Reverse), label = "miring")
    val kedip = remember { Animatable(0f) }; val lompat = remember { Animatable(0f) }; val buka = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { while (true) { delay(Random.nextLong(1900, 5200)); kedip.animateTo(1f, tween(70)); kedip.animateTo(0f, tween(110)); if (Random.nextInt(5) == 0) { delay(90); kedip.animateTo(1f, tween(60)); kedip.animateTo(0f, tween(100)) } } }
    // Senang atau sedih terlihat dari badannya juga, tidak cuma dari mukanya.
    LaunchedEffect(suasana) { if (suasana == "happy") { lompat.animateTo(1f, tween(150)); lompat.animateTo(0f, spring(dampingRatio = .42f, stiffness = 240f)) } }
    LaunchedEffect(bicara) { if (!bicara) buka.floatValue = 0f else while (true) withFrameNanos { val tuju = s.mulut; buka.floatValue += (tuju - buka.floatValue) * if (tuju > buka.floatValue) .55f else .3f } }
    val saring = if (siluet) ColorFilter.tint(Warna.Gelap) else null
    val kepala = Modifier.fillMaxSize().graphicsLayer { transformOrigin = TransformOrigin(.5f, .68f); rotationZ = miring * 1.3f + (if (bicara) sin(napas * 3) * 1.1f else 0f) + sedih * 3.5f; translationY = (sin(napas) * .003f - buka.floatValue * .008f + sedih * .014f) * size.height }
    Box(modifier.aspectRatio(.8f, true).graphicsLayer { transformOrigin = TransformOrigin(.5f, 1f); translationY = -lompat.value * size.height * .07f; scaleY = 1 + sin(napas) * .004f + lompat.value * .03f - sedih * .012f; scaleX = 1 - lompat.value * .015f }) {
        if (id in BERAMBUT_BELAKANG) Lukisan("tokoh_${id}_belakang", kepala, saring = saring)
        Lukisan("tokoh_${id}_badan", Modifier.fillMaxSize(), saring = saring)
        Box(kepala) {
            Lukisan("tokoh_${id}_kepala", Modifier.fillMaxSize(), saring = saring)
            if (!siluet) Canvas(Modifier.fillMaxSize()) {
                withTransform({ scale(size.width / 240f, size.height / 300f, Offset.Zero) }) {
                    alis(alisLuar, alisDalam, alisTengah); mata(if (merem > .5f) 0f else kedip.value, merem, melotot)
                    mulut(senyum, lebar, maxOf(ternganga, buka.floatValue), merem > .5f || senyum > 11f)
                    if (id == "tio") kacamata()
                    if (sedih > .6f && (id == "bima" || id == "sari")) drawPath(Path().apply { moveTo(90f, 142f); quadraticTo(86f, 152f, 90f, 157f); quadraticTo(94f, 152f, 90f, 142f); close() }, Color(0xFF8CCBF0))
                }
            }
        }
    }
}
private fun DrawScope.alis(luar: Float, dalam: Float, tengah: Float) { for (k in listOf(-1f, 1f)) drawPath(Path().apply { moveTo(120f + k * 36, luar); quadraticTo(120f + k * 25, tengah, 120f + k * 14, dalam) }, TINTA, style = Stroke(4.2f, cap = StrokeCap.Round)) }
private fun DrawScope.mata(kedip: Float, merem: Float, melotot: Float) { for (x in listOf(96f, 144f)) {
    if (merem > .5f) { drawPath(Path().apply { moveTo(x - 10, 128f); quadraticTo(x, 117f, x + 10, 128f) }, TINTA, style = Stroke(5.5f, cap = StrokeCap.Round)); continue }
    if (kedip > .75f) { drawLine(TINTA, Offset(x - 8, 130f), Offset(x + 8, 130f), 4.5f, StrokeCap.Round); continue }
    val buka = 1 - kedip
    if (melotot > .1f) drawOval(Color.White, Offset(x - 9 * melotot, 128f - 10 * melotot * buka), Size(18 * melotot, 20 * melotot * buka))
    val a = 6.5f - 1.5f * melotot; val b = (7.5f - 2.5f * melotot) * buka
    drawOval(TINTA, Offset(x - a, 128.5f - b), Size(a * 2, b * 2)); drawCircle(Color.White, 2.2f, Offset(x + 2, 128.5f - b * .4f)) } }
private fun DrawScope.mulut(senyum: Float, lebar: Float, buka: Float, gigi: Boolean) { val y = 153f - minOf(0f, senyum) * .55f
    if (buka < .07f) { drawPath(Path().apply { moveTo(120f - lebar, y); quadraticTo(120f, y + senyum, 120f + lebar, y) }, BIBIR, style = Stroke(4.7f, cap = StrokeCap.Round)); return }
    val l = lebar * (1 - buka * .16f); val atas = y - 1 + senyum * .1f; val bawah = y + senyum * .55f + buka * 27
    val rongga = Path().apply { moveTo(120f - l, y); quadraticTo(120f, atas, 120f + l, y); cubicTo(120f + l * .82f, bawah, 120f - l * .82f, bawah, 120f - l, y); close() }
    drawPath(rongga, MULUT); drawPath(rongga, MULUT, style = Stroke(2.4f))
    clipPath(rongga) { drawOval(LIDAH, Offset(120f - l * .6f, y + (bawah - y) * .5f), Size(l * 1.2f, (bawah - y) * .7f)); if (gigi || buka > .45f) drawRect(Color.White, Offset(120f - l, y - 3), Size(l * 2, 3f + buka * 4.5f)) } }
private fun DrawScope.kacamata() { val g = Color(0xFF33414D); for (x in listOf(96f, 144f)) { drawCircle(Color.White.copy(alpha = .18f), 16f, Offset(x, 128f)); drawCircle(g, 16f, Offset(x, 128f), style = Stroke(4f)) }; drawPath(Path().apply { moveTo(112f, 126f); quadraticTo(120f, 121f, 128f, 126f) }, g, style = Stroke(4f)) }
