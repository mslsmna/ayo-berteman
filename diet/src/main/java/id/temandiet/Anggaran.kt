package id.temandiet

import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import kotlin.math.abs
import kotlin.math.ceil

/** Lauk untuk tiap kali masak dalam dua minggu (nomor lauk), dan berapa kali karbonya sudah diganti yang murah. */
class Rencana(val lauk: List<Int>, val murah: Int = 0)
/** Belanja sebulan dalam rupiah, lalu protein dan kalori sehari. */
class Nilai(val biaya: Int, val protein: Double, val kkal: Double)
class LaukBudget(val nama: String, val utama: String)
/** Masakan ke-`ke` diganti dari lauk `dari` ke lauk `jadi`. */
class Gantian(val ke: Int, val dari: Int, val jadi: Int, val hemat: Int)
/** `terendah` adalah budget paling kecil yang masih memenuhi protein dan kalori. */
class HasilBudget(val rencana: Rencana, val ganti: List<Gantian>, val belanja: Int, val cukup: Boolean, val terendah: Int) {
    /** Satu baris per masakan, dari lauk asli ke lauk akhirnya. */
    val ringkas: List<Gantian> get() = ganti.groupBy { it.ke }.map { (ke, g) -> Gantian(ke, g.first().dari, g.last().jadi, g.sumOf { it.hemat }) }.filter { it.dari != it.jadi }.sortedBy { it.ke }
}

private const val HEMAT_MIN = 4_000
/** Paling banyak berapa kali satu lauk dan satu bahan utama muncul, dari yang bervariasi ke yang dilonggarkan. */
private val VARIASI = listOf(2 to 5, 3 to 8)

/**
 * Menurunkan belanja selangkah demi selangkah: lauk dulu, lalu variasi dilonggarkan, terakhir karbo. Urutannya tidak bergantung pada budget,
 * jadi budget yang lebih kecil selalu meneruskan langkah budget yang lebih besar, dan budget yang sama selalu memberi menu yang sama.
 */
class Penyesuai(private val lauk: List<LaukBudget>, private val awal: Rencana, private val karbo: Int, private val protein: Int, private val kkal: Int, private val boleh: (Int) -> Boolean, private val nilai: (Rencana) -> Nilai) {
    private class Langkah(val rencana: Rencana, val nilai: Nilai, val ganti: List<Gantian>)

    private val langkah: List<Langkah> by lazy { val l = mutableListOf(Langkah(awal, nilai(awal), emptyList()))
        for (batas in VARIASI) while (true) l += hematLauk(l.last(), batas) ?: break
        while (l.last().rencana.murah < karbo) { val x = l.last(); val r = Rencana(x.rencana.lauk, x.rencana.murah + 1); val n = nilai(r); if (n.biaya >= x.nilai.biaya || !aman(x.nilai, n)) break; l += Langkah(r, n, x.ganti) }
        l }

    fun untuk(budget: Int): HasilBudget { val x = langkah.firstOrNull { it.nilai.biaya <= budget } ?: langkah.last()
        return HasilBudget(x.rencana, x.ganti, x.nilai.biaya, x.nilai.biaya <= budget, ceil(langkah.last().nilai.biaya / 10_000.0).toInt() * 10_000) }

    /** Satu penggantian yang paling hemat dibanding protein yang hilang, atau null kalau tidak ada lagi. */
    private fun hematLauk(x: Langkah, batas: Pair<Int, Int>): Langkah? = bervariasi(x.rencana.lauk, batas)
        .mapNotNull { (i, e) -> val r = Rencana(x.rencana.lauk.toMutableList().also { it[i] = e }, x.rencana.murah); val n = nilai(r); val hemat = x.nilai.biaya - n.biaya
            if (hemat < HEMAT_MIN || !aman(x.nilai, n)) null else hemat / (20 + maxOf(0.0, (x.nilai.protein - n.protein) * 7)) to Langkah(r, n, x.ganti + Gantian(i, x.rencana.lauk[i], e, hemat)) }
        .maxByOrNull { it.first }?.second

    private val bolehGanti: List<Int> by lazy { lauk.indices.filter(boleh) }
    /** Bahan utama tiap lauk sebagai nomor, supaya menghitung kemunculannya nggak membandingkan tulisan. */
    private val nomorUtama: IntArray = lauk.map { it.utama }.distinct().let { u -> IntArray(lauk.size) { u.indexOf(lauk[it].utama) } }
    /** Semua pasangan masakan dan lauk barunya yang belum terlalu sering muncul dan tidak sama dengan masakan di sebelahnya. */
    private fun bervariasi(r: List<Int>, batas: Pair<Int, Int>): List<Pair<Int, Int>> { val kali = IntArray(lauk.size); val kaliUtama = IntArray(lauk.size); r.forEach { kali[it]++; kaliUtama[nomorUtama[it]]++ }; val hasil = mutableListOf<Pair<Int, Int>>()
        for (i in r.indices) { val a = r[i]; val kiri = r[(i + r.size - 1) % r.size]; val kanan = r[(i + 1) % r.size]
            for (e in bolehGanti) if (e != a && e != kiri && e != kanan && kali[e] < batas.first && kaliUtama[nomorUtama[e]] - (if (nomorUtama[e] == nomorUtama[a]) 1 else 0) < batas.second) hasil += i to e }
        return hasil }

    /** Protein tetap sampai target dan kalori di dalam 5%. Menu yang dari awal sudah di luar itu boleh diganti asal tidak makin jauh. */
    private fun aman(dulu: Nilai, kini: Nilai) = (kini.protein >= protein || kini.protein >= dulu.protein) && abs(kini.kkal - kkal).let { it <= kkal * .05 || it <= abs(dulu.kkal - kkal) }
}

/** Budget tiap bulan belanja. Satu bulan 28 hari sejak `awal`, dan disimpan menurut tanggal mulainya. */
class BudgetBulan(private val awal: LocalDate, private val isi: Map<String, Int>, private val bawaan: Int) {
    fun mulai(k: Int): LocalDate = awal.plusDays(28L * k)
    /** Bulan yang belum diisi memakai angka bulan terakhir yang diisi. */
    fun untuk(k: Int): Int = (k downTo 0).firstNotNullOfOrNull { isi[mulai(it).toString()] } ?: bawaan
    /** Sesudah tanggal belanjanya lewat, budgetnya tetap. */
    fun bolehUbah(k: Int, hariIni: LocalDate): Boolean = k >= 0 && !mulai(k).isBefore(hariIni)
    fun pilihan(hariIni: LocalDate, banyak: Int = 3): List<Int> = generateSequence(0) { it + 1 }.first { bolehUbah(it, hariIni) }.let { a -> List(banyak) { a + it } }
}

/** Tanggal mulai berlakunya profil yang diganti: karbo dan snack, daftar belanja dan budget, lalu porsi lauk. */
class Berlaku(val karbo: LocalDate, val belanja: LocalDate, val lauk: LocalDate)
/** Belanja bulan yang lagi jalan sudah dibeli dan lauknya sudah di plastik, jadi keduanya menunggu belanja berikutnya. */
fun berlaku(hariIni: LocalDate, awal: LocalDate): Berlaku { val lewat = maxOf(0L, DAYS.between(awal, hariIni)); val belanja = awal.plusDays((lewat + 27) / 28 * 28)
    return Berlaku(hariIni.plusDays(1), belanja, belanja.plusDays((8L - belanja.dayOfWeek.value) % 7)) }
