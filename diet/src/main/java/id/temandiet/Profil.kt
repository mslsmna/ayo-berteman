package id.temandiet

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** Isian badan yang menentukan jatah. */
data class Badan(val tinggi: Double, val berat: Double, val umur: Int, val laki: Boolean, val hamil: Boolean = false) { val imt get() = berat / (tinggi * tinggi / 10_000)
    /** Selisih kecil dianggap membetulkan isian. Gender yang beda, atau tinggi dan umur yang jauh, berarti orangnya lain. */
    fun orangSama(b: Badan) = laki == b.laki && kotlin.math.abs(tinggi - b.tinggi) <= 5 && kotlin.math.abs(umur - b.umur) <= 5 }
/** Alasan jatahnya tanpa defisit. */
enum class Tahan { HAMIL, ANAK, KURUS, SAMPAI }
/** `turun` dalam kg seminggu. Kalau `tahan` terisi, kalorinya untuk berat tetap. */
class Jatah(val kkal: Int, val protein: Int, val turun: Double, val tahan: Tahan?)
/** Jatah dari program, dan badan waktu program itu disusun. */
class Dasar(val badan: Badan, val kkal: Int, val protein: Int)

private const val KKAL_PER_KG = 7700
private const val IMT_SEHAT = 18.5
private const val DEFISIT = 500.0

/** Kalori untuk berat tetap: Mifflin-St Jeor dikali 1,4, untuk orang yang banyak duduk. */
fun kebutuhan(b: Badan): Int = ((10 * b.berat + 6.25 * b.tinggi - 5 * b.umur + if (b.laki) 5 else -161) * 1.4).roundToInt()

/** Berat terendah yang IMT-nya masih sehat, dibulatkan naik ke 0,1 kg. */
fun beratSehat(tinggi: Double): Double = ceil(IMT_SEHAT * tinggi * tinggi / 10_000 * 10 - 1e-9) / 10

/**
 * Jatah sehari. Tanpa program, kebutuhan dikurangi paling banyak 500 kkal. Dengan program, angka program digeser sebesar selisih
 * kebutuhan dua badan, jadi koreksi kecil cuma menggeser sedikit. Dua-duanya dibatasi turun 1% berat seminggu dan batas bawah kalori.
 */
fun jatah(b: Badan, target: Double = 0.0, dasar: Dasar? = null): Jatah {
    val butuh = kebutuhan(b); val sama = dasar != null && dasar.badan == b
    val protein = if (dasar != null) ke5(dasar.protein * b.berat / dasar.badan.berat) else ke5(1.25 * minOf(b.berat, 30 * b.tinggi * b.tinggi / 10_000))
    val tahan = when { b.hamil -> Tahan.HAMIL; b.umur < 18 -> Tahan.ANAK; b.imt < IMT_SEHAT - 1e-9 -> Tahan.KURUS; target > 0 && b.berat <= target -> Tahan.SAMPAI; else -> null }
    if (tahan != null) return Jatah(ke10(butuh.toDouble()), protein, 0.0, tahan)
    fun jadi(kkal: Int) = Jatah(kkal, if (sama) dasar!!.protein else protein, maxOf(0.0, (butuh - kkal) * 7.0 / KKAL_PER_KG), null)
    if (sama) return jadi(dasar!!.kkal)
    val ingin = if (dasar != null) (dasar.kkal + butuh - kebutuhan(dasar.badan)).toDouble() else butuh - DEFISIT
    return jadi(ke10(maxOf(ingin, butuh - b.berat * .01 * KKAL_PER_KG / 7, if (b.laki) 1500.0 else 1200.0)))
}

/** Kalimat penolakan untuk isian yang tidak masuk akal, atau null kalau boleh disimpan. Target 0 berarti belum diisi. */
fun salahIsian(tinggi: Double, berat: Double, umur: Int, target: Double): String? = when {
    tinggi !in 120.0..220.0 -> "Tinggi diisi 120 sampai 220 cm."
    berat !in 30.0..250.0 -> "Berat diisi 30 sampai 250 kg."
    umur !in 10..90 -> "Umur diisi 10 sampai 90 tahun."
    target > 0 && target < beratSehat(tinggi) -> "Target paling rendah ${desimal(beratSehat(tinggi))} kg buat tinggi ${desimal(tinggi)} cm."
    else -> null
}

private fun ke10(v: Double) = (v / 10).roundToInt() * 10
private fun ke5(v: Double) = floor(v / 5 + .5).toInt() * 5
private fun desimal(v: Double) = (if (v == floor(v)) v.toInt().toString() else ((v * 10).roundToInt() / 10.0).toString()).replace('.', ',')
