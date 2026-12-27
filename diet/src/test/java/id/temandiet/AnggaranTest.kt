package id.temandiet

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate

class AnggaranTest {
    /** Lauk contoh: nama, bahan utama, gram seporsi, kkal, protein. Harganya dari daftar bahan terbuka. */
    private class L(val nama: String, val utama: String, val gram: Int, val kkal: Int, val protein: Int)
    private val bahan = DaftarBahan(File(System.getProperty("bahan") ?: "src/main/assets/bahan.json").readText())
    private val isi = listOf(L("Ayam rica", "Ayam fillet", 150, 215, 34), L("Cakalang asam", "Cakalang", 200, 292, 52), L("Sapi rica", "Daging sapi cincang", 150, 378, 28), L("Tuna dabu", "Tuna", 200, 274, 50),
        L("Tahu tempe", "Tempe", 150, 330, 30), L("Udang tumis", "Udang", 200, 240, 41), L("Ikan kuning", "Ikan karang", 250, 304, 52), L("Ayam suwir", "Ayam fillet", 150, 193, 34), L("Cakalang bakar", "Cakalang", 200, 270, 50),
        L("Sapi balado", "Daging sapi cincang", 150, 376, 28), L("Omelet", "Telur", 165, 330, 24), L("Udang tiram", "Udang", 200, 250, 41), L("Tuna pepes", "Tuna", 200, 271, 49), L("Ayam kecap", "Ayam fillet", 150, 230, 34))
    private val lauk = isi.map { LaukBudget(it.nama, it.utama) }
    private val awal = Rencana(isi.indices.toList()); private val KARBO = 9
    /** Dua porsi tiap masak, 14 kali masak tiap 2 minggu, dua kali sebulan. Barang lain tetap. */
    private fun nilai(r: Rencana): Nilai {
        val gram = HashMap<String, Double>(); r.lauk.forEach { gram.merge(isi[it].utama, isi[it].gram * 2.0, Double::plus) }
        val biaya = 700_000 + 2 * (gram.entries.sumOf { (n, g) -> val b = bahan.cari(n)!!; bahan.beli(b, g * b.bersih).harga } + (KARBO - r.murah) * 9_000 + r.murah * 2_000)
        return Nilai(biaya, 45 + r.lauk.sumOf { isi[it].protein } / 7.0, 1180 + r.lauk.sumOf { isi[it].kkal } / 7.0) }
    private fun p(protein: Int = 100, kkal: Int = 1750, boleh: (Int) -> Boolean = { true }) = Penyesuai(lauk, awal, KARBO, protein, kkal, boleh, ::nilai)
    private val penuh = nilai(awal).biaya
    private val tingkat = (penuh + 50_000 downTo 700_000 step 7_000).toList()

    @Test fun `budget yang muat nggak mengubah apa-apa`() { val h = p().untuk(penuh); assertTrue(h.cukup); assertEquals(awal.lauk, h.rencana.lauk); assertEquals(0, h.rencana.murah); assertTrue(h.ganti.isEmpty()); assertEquals(penuh, h.belanja) }
    @Test fun `kurang seribu saja sudah mengganti satu lauk`() { val h = p().untuk(penuh - 1_000); assertTrue(h.cukup); assertEquals(1, h.ganti.size); assertTrue(h.belanja <= penuh - 1_000) }
    @Test fun `belanja nggak pernah lewat budget kalau disebut cukup`() { val x = p(); assertTrue(tingkat.any { x.untuk(it).cukup }); tingkat.forEach { b -> val h = x.untuk(b); if (h.cukup) assertTrue("$b: ${h.belanja}", h.belanja in 1..b) } }
    @Test fun `budget turun nggak pernah menaikkan belanja`() { val x = p(); val b = tingkat.map { x.untuk(it).belanja }; assertTrue(b.first() > b.last()); b.zipWithNext().forEach { (a, c) -> assertTrue("$a lalu $c", c <= a) } }
    @Test fun `budget dikembalikan, menunya kembali sama persis`() { val x = p(); val a = x.untuk(penuh - 200_000); x.untuk(800_000); val c = x.untuk(penuh - 200_000); assertEquals(a.rencana.lauk, c.rencana.lauk); assertEquals(a.belanja, c.belanja); assertTrue(a.ganti.isNotEmpty()) }
    @Test fun `belanja yang disebut sama dengan harga menu akhirnya`() { val x = p(); tingkat.forEach { val h = x.untuk(it); assertEquals(nilai(h.rencana).biaya, h.belanja) } }
    @Test fun `daftar penggantian cocok dengan menu akhirnya dan hematnya terjumlah`() { val h = p().untuk(penuh - 300_000); assertTrue(h.cukup); val r = awal.lauk.toMutableList(); h.ganti.forEach { g -> assertEquals(r[g.ke], g.dari); r[g.ke] = g.jadi }; assertEquals(h.rencana.lauk, r)
        assertEquals(penuh - nilai(Rencana(r)).biaya, h.ganti.sumOf { it.hemat }) }

    @Test fun `protein dan kalori tetap dijaga di semua budget`() { val x = p(); tingkat.forEach { val n = nilai(x.untuk(it).rencana); assertTrue("protein ${n.protein}", n.protein >= 100); assertTrue("kkal ${n.kkal}", n.kkal in 1750 * .95..1750 * 1.05) } }
    /* Menu buatan: 14 lauk mahal yang semuanya beda, ditambah satu lauk murah (nomor 14). Harga, protein, dan kalorinya diatur per uji. */
    private fun buatan(protein: Int, murahProtein: Int = 30, murahKkal: Int = 300, harga: (Int) -> Int = { 50_000 }) = Penyesuai(List(15) { LaukBudget("L$it", "U$it") }, Rencana(List(14) { it }), 0, protein, 300, { true }) { r ->
        Nilai(r.lauk.withIndex().sumOf { (i, l) -> if (l == 14) 1_000 else harga(i) }, r.lauk.sumOf { if (it == 14) murahProtein else 30 } / 14.0, r.lauk.sumOf { if (it == 14) murahKkal else 300 } / 14.0) }
    private fun murah(p: Penyesuai) = p.untuk(1).rencana.lauk.count { it == 14 }
    @Test fun `lauk murah yang proteinnya kurang nggak dipakai kalau target jadi nggak sampai`() { assertEquals(3, murah(buatan(protein = 20, murahProtein = 10))); assertEquals(0, murah(buatan(protein = 30, murahProtein = 10))); assertEquals(1, murah(buatan(protein = 28, murahProtein = 10))) }
    @Test fun `lauk murah yang kalorinya terlalu jauh nggak dipakai walau proteinnya cukup`() { assertEquals(3, murah(buatan(protein = 30, murahKkal = 290))); assertEquals(1, murah(buatan(protein = 30, murahKkal = 100))); assertEquals(0, murah(buatan(protein = 30, murahKkal = 900))) }
    @Test fun `masakan terakhir dan pertama dianggap berturut-turut`() { listOf(90_000 to 80_000, 80_000 to 90_000).forEach { (a, z) -> val r = buatan(protein = 30) { i -> if (i == 0) a else if (i == 13) z else 2_000 }.untuk(1).rencana.lauk; assertEquals(1, listOf(r.first(), r.last()).count { it == 14 }) } }
    @Test fun `masakan bersebelahan nggak diganti ke lauk yang sama`() { val r = buatan(protein = 30) { i -> if (i == 5 || i == 6) 90_000 else 2_000 }.untuk(1).rencana.lauk; assertEquals(1, r.count { it == 14 }) }
    @Test fun `lauk yang sama nggak pernah berturut-turut, termasuk dari akhir ke awal lagi`() { val x = p(); tingkat.forEach { b -> val r = x.untuk(b).rencana.lauk; assertEquals(14, r.size); r.indices.forEach { assertNotEquals("$b", r[it], r[(it + 1) % 14]) } } }
    @Test fun `variasi cuma dilonggarkan sampai 3 kali lauk dan 8 kali bahan utama`() { val x = p(); tingkat.forEach { b -> val r = x.untuk(b).rencana.lauk; assertTrue(r.isNotEmpty() && r.groupingBy { it }.eachCount().values.max() <= 3 && r.groupingBy { isi[it].utama }.eachCount().values.max() <= 8) } }
    @Test fun `variasi dijaga dulu sebelum dilonggarkan`() { val h = p().untuk(penuh - 150_000); assertTrue(h.cukup); assertTrue(h.rencana.lauk.groupingBy { it }.eachCount().values.max() <= 2 && h.rencana.lauk.groupingBy { isi[it].utama }.eachCount().values.max() <= 5) }
    @Test fun `singkong baru dipakai sesudah lauk nggak bisa dihemat lagi`() { val x = p(); val s = tingkat.map { x.untuk(it) }; val pertama = s.first { it.rencana.murah > 0 }; val akhir = s.last(); assertEquals(akhir.ganti.size, pertama.ganti.size); assertEquals(KARBO, akhir.rencana.murah) }

    @Test fun `lauk yang bahannya nggak ada atau nggak dimakan nggak pernah jadi pengganti`() { val larang = setOf(1, 8); val x = p { it !in larang }; tingkat.forEach { b -> x.untuk(b).ganti.forEach { assertFalse(it.jadi in larang) } }; assertTrue(p().untuk(penuh - 300_000).ganti.any { it.jadi in larang }) }
    @Test fun `hemat di bawah 4 ribu nggak dianggap`() { val x = p(); tingkat.forEach { b -> x.untuk(b).ganti.forEach { assertTrue(it.hemat >= 4_000) } }; assertTrue(x.untuk(1).ganti.isNotEmpty()) }

    @Test fun `budget terlalu kecil menyebut angka terendah yang benar-benar cukup`() { val x = p(); val h = x.untuk(500_000); assertFalse(h.cukup); assertEquals(0, h.terendah % 10_000); assertTrue(h.terendah >= h.belanja && h.terendah - h.belanja < 10_000)
        assertTrue(x.untuk(h.terendah).cukup); assertFalse(x.untuk(h.belanja - 1).cukup) }
    @Test fun `angka terendah sama berapa pun budgetnya`() { val x = p(); assertEquals(1, tingkat.map { x.untuk(it).terendah }.toSet().size); assertTrue(x.untuk(1).terendah > 0) }

    @Test fun `menu yang proteinnya sudah kurang dari awal tetap bisa dihemat asal nggak turun lagi`() { val n = nilai(awal).protein; val x = p(protein = 200); val h = x.untuk(penuh - 40_000); assertTrue(h.ganti.isNotEmpty()); assertTrue(nilai(h.rencana).protein >= n) }
    @Test fun `masakan yang diganti dua kali tampil sekali, dari lauk asli ke lauk akhir`() { val x = p(); var dua = false
        tingkat.forEach { b -> val h = x.untuk(b); if (h.ganti.map { it.ke }.toSet().size < h.ganti.size) dua = true; assertEquals(h.ringkas.size, h.ringkas.map { it.ke }.toSet().size)
            h.ringkas.forEach { g -> assertEquals(awal.lauk[g.ke], g.dari); assertEquals(h.rencana.lauk[g.ke], g.jadi); assertNotEquals(g.dari, g.jadi) }; assertEquals(h.rencana.lauk.indices.count { h.rencana.lauk[it] != awal.lauk[it] }, h.ringkas.size) }
        assertTrue("contohnya nggak pernah mengganti dua kali", dua) }

    /* ---- bulan belanja ---- */
    private val des = LocalDate.of(2026, 12, 26); private val jan = LocalDate.of(2027, 1, 23)
    private fun bulan(vararg isi: Pair<String, Int>) = BudgetBulan(des, isi.toMap(), 1_800_000)
    @Test fun `bulan belanja berulang tiap 28 hari`() { val b = bulan(); assertEquals(jan, b.mulai(1)); assertEquals(LocalDate.of(2027, 2, 20), b.mulai(2)); assertEquals(LocalDate.of(2027, 3, 20), b.mulai(3)) }
    @Test fun `bulan yang belum diisi ikut bulan sebelumnya`() { val b = bulan("2027-01-23" to 1_500_000, "2027-03-20" to 1_200_000); assertEquals(listOf(1_800_000, 1_500_000, 1_500_000, 1_200_000, 1_200_000), (0..4).map { b.untuk(it) }) }
    @Test fun `mengubah Februari nggak mengubah Januari`() { val b = bulan("2027-02-20" to 900_000); assertEquals(1_800_000, b.untuk(1)); assertEquals(900_000, b.untuk(2)) }
    @Test fun `bulan yang sudah dibelanjain nggak bisa diubah, di hari belanjanya masih bisa`() { val b = bulan(); assertFalse(b.bolehUbah(0, LocalDate.of(2027, 1, 12))); assertTrue(b.bolehUbah(1, jan)); assertFalse(b.bolehUbah(1, jan.plusDays(1))) }
    @Test fun `yang ditawarkan tiga bulan berikutnya`() { assertEquals(listOf(1, 2, 3), bulan().pilihan(LocalDate.of(2027, 1, 12))); assertEquals(listOf(1, 2, 3), bulan().pilihan(jan)); assertEquals(listOf(2, 3, 4), bulan().pilihan(jan.plusDays(1))); assertEquals(listOf(0, 1, 2), bulan().pilihan(des.minusDays(9))) }

    /* ---- ganti profil di tengah bulan ---- */
    private fun tanggal(b: Berlaku) = listOf(b.karbo, b.belanja, b.lauk)
    @Test fun `ganti Selasa 12 Jan`() = assertEquals(listOf(LocalDate.of(2027, 1, 13), jan, LocalDate.of(2027, 1, 25)), tanggal(berlaku(LocalDate.of(2027, 1, 12), des)))
    @Test fun `ganti di hari belanja masih kebagian belanja itu`() = assertEquals(listOf(LocalDate.of(2027, 1, 24), jan, LocalDate.of(2027, 1, 25)), tanggal(berlaku(jan, des)))
    @Test fun `ganti sehari sesudah belanja menunggu bulan depan`() = assertEquals(listOf(LocalDate.of(2027, 1, 25), LocalDate.of(2027, 2, 20), LocalDate.of(2027, 2, 22)), tanggal(berlaku(jan.plusDays(1), des)))
    @Test fun `belanja yang jatuh Senin, lauknya langsung hari itu`() { val s = LocalDate.of(2027, 2, 1); assertEquals(s, berlaku(s.minusDays(3), s).lauk) }
}
