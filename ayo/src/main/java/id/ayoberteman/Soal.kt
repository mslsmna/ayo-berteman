package id.ayoberteman

import kotlin.random.Random

/** Satu soal berhitung tentang hewan. [kelompok] adalah hewan yang digambar, [pergi] yang digambar redup karena sudah pergi. */
class Soal(val teks: String, val jawab: Int, val pilihan: List<Int>, val gambar: List<String>, val kelompok: List<Int>, val pergi: Int, val bantuan: String, val rupiah: Boolean = false) {
    fun tulis(n: Int) = if (rupiah) "Rp" + n.toString().reversed().chunked(3).joinToString(".").reversed() else "$n"

    /**
     * Tingkat: 1 dan 2 tambah kurang sampai 10, 3 dan 4 sampai 20, 5 dan 6 sampai 100, 7 perkalian mudah, 8 perkalian 6 dan 8,
     * 9 pembagian, 10 uang kembalian, 11 dua jenis hewan, 12 dua langkah dengan ratusan.
     */
    companion object {
        val AWAL = listOf(1, 4, 7)
        val BATAS = listOf(1..5, 2..9, 5..12)
        private val KAKI = mapOf(2 to listOf("bebek", "pinguin"), 4 to listOf("kucing", "gajah", "kambing", "harimau", "katak"), 6 to listOf("semut", "lebah"), 8 to listOf("labalaba", "gurita"), 10 to listOf("kepiting"))

        fun buat(tingkat: Int, nama: (String) -> String, r: Random = Random): Soal {
            val biasa = listOf("kucing", "bebek", "kambing", "katak", "pinguin", "penyu", "lebah", "ikanbadut"); val h = biasa.random(r); val n = nama(h).lowercase()
            fun acak(a: Int, b: Int) = r.nextInt(a, b + 1)
            fun soal(teks: String, jawab: Int, dekat: List<Int>, bantuan: String, gambar: List<String> = listOf(h), kelompok: List<Int> = listOf(1), pergi: Int = 0, rupiah: Boolean = false): Soal {
                val lain = (dekat.shuffled(r) + listOf(jawab + 1, jawab - 1, jawab + 2, jawab + 3, jawab + 4)).filter { it > 0 && it != jawab }.distinct().take(3)
                return Soal(teks, jawab, (lain + jawab).shuffled(r), gambar, kelompok, pergi, bantuan, rupiah)
            }
            fun tambah(a: Int, b: Int) = soal("Ada $a $n. Datang $b lagi. Jadi berapa?", a + b, listOf(a + b - 1, a + b + 1, a + b + 10, a + b - 10, a + b + 2), if (a + b <= 20) "Mulai dari $a, lalu hitung maju $b kali." else "Tambah puluhannya dulu, baru satuannya.", kelompok = if (a + b <= 12) listOf(a, b) else listOf(1))
            fun kurang(a: Int, b: Int) = soal("Ada $a $n. Pergi $b. Sisa berapa?", a - b, listOf(a - b + 1, a - b - 1, a - b + 10, a - b - 10, a + b), if (a <= 20) "Mulai dari $a, lalu hitung mundur $b kali." else "Kurangi puluhannya dulu, baru satuannya.", kelompok = if (a <= 12) listOf(a) else listOf(1), pergi = if (a <= 12) b else 0)
            fun kaki(k: Int, m: Int): Soal { val x = KAKI.getValue(k).random(r); val bagian = if (x == "gurita") "Lengannya" else "Kakinya"
                return soal("Ada $m ${nama(x).lowercase()}. $bagian semua ada berapa?", k * m, listOf(k * (m - 1), k * (m + 1), k * m + 2, k * m - 2, k + m), "$m × $k. Hitung ${m - 1} × $k dulu, yaitu ${(m - 1) * k}, lalu tambah $k.", listOf(x), listOf(m)) }
            return when (tingkat) {
                1 -> acak(1, 6).let { tambah(it, acak(1, 10 - it)) }
                2 -> acak(4, 10).let { kurang(it, acak(1, it - 1)) }
                3 -> acak(6, 14).let { tambah(it, acak(3, 20 - it)) }
                4 -> acak(11, 20).let { kurang(it, acak(3, it - 2)) }
                5 -> acak(14, 65).let { tambah(it, acak(12, 99 - it)) }
                6 -> acak(40, 99).let { kurang(it, acak(12, it - 6)) }
                7 -> kaki(listOf(2, 4, 4, 10).random(r), acak(3, 9))
                8 -> kaki(listOf(6, 8).random(r), acak(3, 9))
                9 -> { val k = listOf(2, 4, 6, 8, 10).random(r); val m = acak(3, 9); val x = KAKI.getValue(k).random(r); val bagian = if (x == "gurita") "lengan" else "kaki"
                    soal("Terlihat ${k * m} $bagian ${nama(x).lowercase()}. Ada berapa ekor?", m, listOf(m + 1, m - 1, m + 2, k), "Satu ekor punya $k. $k dikali berapa supaya jadi ${k * m}?", listOf(x)) }
                10 -> { val bayar = listOf(5000, 10000, 20000).random(r); val harga = acak(3, bayar / 500 - 2) * 500
                    soal("Kamu beli makanan ${nama(listOf("kucing", "kambing", "bebek").random(r)).lowercase()} seharga ${uang(harga)}. Kamu bayar ${uang(bayar)}. Kembaliannya berapa?", bayar - harga, listOf(500, -500, 1000, -1000, 2000).map { bayar - harga + it }, "Hitung maju dari ${uang(harga)} sampai ${uang(bayar)}.", rupiah = true) }
                11 -> { val (k1, k2) = listOf(2, 4, 6, 8).shuffled(r); val a = acak(2, 5); val b = acak(2, 4); val x = KAKI.getValue(k1).filter { it != "gurita" }.random(r); val y = KAKI.getValue(k2).filter { it != "gurita" }.random(r)
                    soal("Ada $a ${nama(x).lowercase()} dan $b ${nama(y).lowercase()}. Kakinya semua ada berapa?", a * k1 + b * k2, listOf(k1, -k1, k2, -k2, 2).map { a * k1 + b * k2 + it }, "$a × $k1 = ${a * k1}. $b × $k2 = ${b * k2}. Sekarang jumlahkan.", listOf(x, y), listOf(a, b)) }
                else -> { val a = acak(120, 480); val b = acak(25, 95); val c = acak(20, 90)
                    soal("Peternak punya $a bebek. $b dijual, lalu $c telur menetas. Bebeknya jadi berapa?", a - b + c, listOf(10, -10, 100, -100, 1).map { a - b + c + it } + (a - b - c), "Kerjakan satu-satu. $a − $b = ${a - b}, lalu tambah $c.", listOf("bebek")) }
            }
        }
        private fun uang(n: Int) = "Rp" + n.toString().reversed().chunked(3).joinToString(".").reversed()
    }
}
