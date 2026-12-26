package id.ayoberteman

import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

/** Kemampuan hewan waktu berlari, jadi tiap hewan baru terasa beda dimainkan. */
enum class Sakti(val nama: String, val ucapan: String) {
    LOMPAT("Lompat dua kali", "Bisa lompat dua kali!"), MELAYANG("Melayang, tahan jarimu", "Bisa melayang. Tahan jarimu!"),
    KUAT("Menabrak 2 rintangan", "Kuat! Bisa menabrak dua rintangan."), GELEMBUNG("Gelembung, kebal sekali", "Punya gelembung. Kebal satu kali!")
}
private val MELAYANG = setOf("bebek", "burunghantu", "kelelawar", "lebah", "rangkong", "pinguin"); private val KUAT = setOf("gajah", "badak", "beruang", "komodo", "kepiting", "buaya", "jerapah")
private val LAUT = setOf("lumba", "hiupaus", "pari", "uburubur", "cumi", "gurita", "kudalaut", "ikanbadut", "penyu")
fun saktinya(hewan: String) = when (hewan) { in MELAYANG -> Sakti.MELAYANG; in KUAT -> Sakti.KUAT; in LAUT -> Sakti.GELEMBUNG; else -> Sakti.LOMPAT }

enum class Halang { BATU, SEMAK, KAYU, LUBANG, PAGAR }
class Rintangan(val x: Float, val jenis: Halang, val l: Float, val t: Float) { var lewat = false; var hancur = false }
class Pungut(val x: Float, val y: Float, val barang: Boolean) { var diambil = false }

/**
 * Satu lintasan lari. Semua ukuran dalam satuan lintasan (tinggi layar 1000), waktunya detik, dan y dihitung dari tanah ke atas.
 * Kelas ini tidak tahu soal layar, jadi bisa dimainkan robot waktu diuji.
 */
class Lari(val hewan: String, val tingkat: Int, benih: Int, val dikejar: Boolean, gagal: Int = 0) {
    val sakti = saktinya(hewan); val dasar = min(820f, 520f + 24f * tingkat); val panjang = dasar * (24f + min(tingkat, 9) * 1.5f)
    val rintangan = ArrayList<Rintangan>(); val pungut = ArrayList<Pungut>()
    var jarak = 0f; private set
    var y = 0f; private set
    var vy = 0f; private set
    var laju = 0f; private set
    /** Sisa waktu tersandung dan kebal sesudahnya. */
    var sandung = 0f; private set
    var kebal = 0f; private set
    /** Jarak buaya: 1 jauh di belakang, 0 tertangkap. */
    var jauh = 1f; private set
    var barang = 0; private set
    var bintang = 0; private set
    var sisaKuat = if (sakti == Sakti.KUAT) 2 else 0; private set
    var gelembung = sakti == Sakti.GELEMBUNG; private set
    var waktu = 0f; private set
    var tekanan = false; private set
    private var lompatan = 0; private var melayang = 0f; private var ingin = 0f; private var tadiDiTanah = 0f; private val denda = if (gagal > 0) .24f else if (tingkat <= 2) .28f else .34f
    val sampai get() = jarak >= panjang
    val tertangkap get() = dikejar && jauh <= 0f
    val diTanah get() = y <= 0f
    /** Kejadian sejak pembaruan terakhir, untuk bunyi dan percikan di layar. */
    enum class Kabar { LOMPAT, MENDARAT, BINTANG, BARANG, TABRAK, HANCUR, PECAH, CEBUR }
    val kabar = ArrayList<Pair<Kabar, Float>>()

    init { val r = Random(benih * 7919 + tingkat); val jeda = maxOf(1.02f, 1.75f - tingkat * .06f) + min(gagal, 3) * .14f; var x = dasar * 2.4f; val bagian = floatArrayOf(.24f, .52f, .8f); var ke = 0
        val boleh = Halang.entries.take(min(5, 2 + (tingkat - 1) / 2 + if (tingkat > 1) 1 else 0))
        while (x < panjang - dasar * 1.6f) {
            val j = if (r.nextInt(5) == 0) boleh.last() else boleh.random(r); val dua = tingkat >= 5 && j == Halang.BATU && r.nextInt(3) == 0
            val l = when (j) { Halang.BATU -> if (dua) 165f else 88f; Halang.SEMAK -> 125f; Halang.KAYU -> 140f; Halang.LUBANG -> min(290f, 190f + tingkat * 9); Halang.PAGAR -> 46f }; val t = when (j) { Halang.BATU -> 78f; Halang.SEMAK -> 92f; Halang.KAYU -> 88f; Halang.LUBANG -> 0f; Halang.PAGAR -> 140f }
            rintangan += Rintangan(x, j, l, t)
            // Bintang di atas rintangan menunjukkan lengkung lompatannya.
            if (r.nextInt(3) > 0) for (i in -2..2) pungut += Pungut(x + l / 2 + i * dasar * .115f, 300f - i * i * 44f, false)
            val sela = dasar * (jeda + r.nextFloat() * .7f); val tengah = x + l + sela * .52f
            if (ke < 3 && tengah > panjang * bagian[ke]) { pungut += Pungut(tengah, if (tingkat < 3) 95f else 250f, true); ke++ } else if (r.nextInt(4) > 0) for (i in 0 until 3) pungut += Pungut(tengah + (i - 1) * 78f, 62f, false)
            x += l + sela
        }
        while (ke < 3) { pungut += Pungut(panjang - dasar * (.9f - ke * .25f), 95f, true); ke++ }
    }

    fun tekan() { tekanan = true; ingin = .13f }
    fun lepas() { tekanan = false }

    fun maju(dt: Float) { var sisa = min(dt, .1f); while (sisa > 0f && !sampai && !tertangkap) { val d = min(sisa, 1f / 120); selangkah(d); sisa -= d } }
    private fun selangkah(d: Float) {
        waktu += d; ingin -= d; kebal -= d; if (sandung > 0) sandung -= d
        val tuju = dasar * (.9f + .22f * jarak / panjang) * if (sandung > 0) .42f else 1f; laju += (tuju - laju) * min(1f, d * if (sandung > 0) 14f else 4f); jarak += laju * d
        if (diTanah) { tadiDiTanah = waktu; lompatan = 0; melayang = .85f }
        // Ketukan sedikit terlalu awal atau terlambat tetap dihitung, supaya tidak terasa curang.
        if (ingin > 0) { if (lompatan == 0 && waktu - tadiDiTanah < .09f) lompat(1720f) else if (lompatan == 1 && sakti == Sakti.LOMPAT && waktu - tadiDiTanah > .16f) lompat(1480f) }
        if (!diTanah || vy > 0) { vy -= GRAVITASI * d; if (sakti == Sakti.MELAYANG && tekanan && vy < -170f && melayang > 0) { vy = -170f; melayang -= d }; y += vy * d; if (y <= 0f && vy < 0) { y = 0f; vy = 0f; kabar += Kabar.MENDARAT to 0f } }
        if (dikejar) jauh = min(1f, jauh + .028f * d)
        for (p in pungut) if (!p.diambil && abs(p.x - jarak) < 72f && abs(p.y - (y + 82f)) < (if (p.barang) 125f else 105f)) { p.diambil = true; if (p.barang) { barang++; if (sakti == Sakti.GELEMBUNG) gelembung = true; kabar += Kabar.BARANG to p.y } else { bintang++; kabar += Kabar.BINTANG to p.y } }
        for (r in rintangan) { if (r.lewat || r.hancur || r.x > jarak + 200f) continue; if (r.x + r.l < jarak - 44f) { r.lewat = true; continue }
            val kena = if (r.jenis == Halang.LUBANG) y <= 0f && jarak > r.x + 34f && jarak < r.x + r.l - 22f else y < r.t - 14f && r.x + 8f < jarak + 42f && r.x + r.l - 8f > jarak - 42f
            if (!kena || kebal > 0) continue
            if (r.jenis == Halang.LUBANG) { r.lewat = true; vy = 1350f; y = 1f; lompatan = 2; if (!lindung()) kena(Kabar.CEBUR) } else if (sisaKuat > 0) { sisaKuat--; r.hancur = true; kabar += Kabar.HANCUR to r.t } else { r.hancur = true; if (!lindung()) kena(Kabar.TABRAK) } }
    }
    private fun lompat(v: Float) { vy = v; y = maxOf(y, 1f); lompatan++; ingin = 0f; tadiDiTanah = -9f; kabar += Kabar.LOMPAT to y; if (lompatan == 1) tadiDiTanah = waktu - .09f }
    private fun lindung(): Boolean { if (!gelembung) return false; gelembung = false; kebal = .9f; kabar += Kabar.PECAH to y; return true }
    private fun kena(k: Kabar) { sandung = .55f; kebal = 1.25f; if (dikejar) jauh -= denda; kabar += k to y }
    /** Pemain robot: melompat kalau rintangan berikutnya sudah dekat. Dipakai waktu menguji. */
    fun robot() { val r = rintangan.firstOrNull { !it.lewat && !it.hancur && it.x + it.l > jarak } ?: return; val sela = r.x - jarak; val perlu = if (r.jenis == Halang.LUBANG) laju * .07f else laju * .5f * .366f * 2 - (r.l + 84f) / 2 + 42f - laju * .02f; if (diTanah && sela < perlu.coerceAtLeast(62f)) tekan() else lepas() }
    companion object { const val GRAVITASI = 4700f }
}
