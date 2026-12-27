package id.temandiet

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class BahanTest {
    private val d = DaftarBahan(File(System.getProperty("bahan") ?: "src/main/assets/bahan.json").readText())
    private fun b(n: String) = d.cari(n) ?: throw AssertionError("nggak ketemu: $n")

    @Test fun `semua bahan yang diminta ada`() = listOf("Cumi", "Ikan kecil", "Sarden kaleng", "Beras putih", "Singkong", "Pisang goroho", "Jagung kaleng", "Bihun", "Mi telur", "Kacang panjang", "Terong", "Sawi putih", "Daun singkong", "Tauge", "Labu kuning", "Buncis", "Semangka", "Melon", "Nanas", "Jeruk", "Buah naga", "Alpukat", "Gedi")
        .forEach { assertFalse(it, b(it).kadang) }
    @Test fun `yang kadang ada ditandai`() = listOf("Jagung segar", "Sawi hijau", "Apel", "Pir", "Mangga", "Bunga pepaya", "Langsat").forEach { assertTrue(it, b(it).kadang) }
    @Test fun `bahan yang nggak ada di Morotai nggak pernah tertulis`() { assertTrue(d.semua.size > 40)
        val larang = listOf("tongkol", "edamame", "skim", "shirataki", "brokoli", "lada hitam", "belimbing", "wijen", "jamur tiram", "pakis", "jantung pisang", "sagu", "kerang", "hati ayam")
        d.semua.forEach { x -> larang.forEach { l -> assertFalse("${x.nama}: $l", l in (x.nama + " " + x.cara).lowercase()) } } }

    @Test fun `isi tiap bahan masuk akal`() { assertTrue(d.semua.isNotEmpty()); d.semua.forEach { x ->
        assertTrue(x.nama, x.harga in 1_000..200_000 && x.isi in 40..1000 && x.langkah > 0 && x.bersih in .4..1.0 && x.gizi.size == 4)
        val (k, p, c, l) = x.gizi; val hitung = p * 4 + c * 4 + l * 9; assertTrue("${x.nama}: $k kkal tapi gizinya $hitung", kotlin.math.abs(hitung - k) <= maxOf(12.0, k * .15)) } }
    @Test fun `nama nggak dobel`() = assertEquals(d.semua.size, d.semua.map { it.nama.lowercase() }.toSet().size.coerceAtLeast(1))
    @Test fun `yang bisa menggantikan bahan lain menyebut bahan yang memang ada di daftar`() { assertTrue(d.semua.any { it.gantinya.isNotEmpty() }); d.semua.forEach { x -> x.gantinya.forEach { assertNotNull("${x.nama} mengganti $it", d.cari(it)) } } }

    @Test fun `nama di program yang lebih panjang tetap ketemu`() { assertEquals("Ayam fillet", b("Ayam fillet dada beku").nama); assertEquals("Oat", b("Oat kemasan plain").nama); assertEquals("Udang", b("Udang beku").nama) }
    @Test fun `nama yang mirip nggak tertukar`() { assertEquals("Pisang goroho", b("Pisang goroho").nama); assertEquals("Pisang", b("Pisang").nama); assertEquals("Beras merah", b("Beras merah").nama); assertEquals("Daun singkong", b("Daun singkong").nama); assertNull(d.cari("Daun salam")); assertNull(d.cari("Jeruk nipis")); assertNull(d.cari("Beras")) }

    @Test fun `lauk disamakan proteinnya`() { val g = d.setara(b("Udang"), b("Cumi"), 200); assertEquals(b("Udang").gizi[1] * 200, b("Cumi").gizi[1] * g, b("Cumi").gizi[1] * 5 + 1e-6); assertEquals(0, g % 10); assertTrue(g > 200) }
    @Test fun `karbo disamakan kalorinya`() { val g = d.setara(b("Kentang"), b("Singkong"), 200); assertEquals(b("Kentang").gizi[0] * 200, b("Singkong").gizi[0] * g, b("Singkong").gizi[0] * 5 + 1e-6); assertTrue(g < 120) }
    @Test fun `sayur ditukar sama beratnya`() = assertEquals(150, d.setara(b("Kangkung"), b("Terong"), 150))

    @Test fun `pengganti dari kelompok yang sama, tanpa bahan itu sendiri`() { val p = d.pengganti("Kentang"); assertTrue(p.any { it.nama == "Singkong" }); assertTrue(p.none { it.nama == "Kentang" }); assertTrue(p.all { it.kelompok == "karbo" }) }
    @Test fun `pengganti lauk cuma yang cocok dimasak dengan resep yang sama`() { assertEquals(listOf("Cumi"), d.pengganti("Udang beku").map { it.nama }); assertTrue(d.pengganti("Daging sapi cincang").none { it.nama == "Cumi" }) }
    @Test fun `yang nggak dimakan atau habis nggak ditawarkan`() = assertTrue(d.pengganti("Udang beku") { it != "Cumi" }.isEmpty())
    @Test fun `tiap karbo, sayur, dan buah punya paling sedikit 3 pengganti yang selalu ada`() { val x = d.semua.filter { it.kelompok in listOf("karbo", "hijau", "sayur", "buah") }; assertTrue(x.isNotEmpty()); x.forEach { assertTrue(it.nama, d.pengganti(it.nama).count { p -> !p.kadang } >= 3) } }

    @Test fun `beli dibulatkan naik ke ukuran jualnya dan menghitung kulitnya`() { val s = b("Singkong")   // butuh 1.000 g bersih, terbuang kulit
        val r = d.beli(s, 1000.0); assertTrue(r.banyak * s.isi * s.bersih >= 1000); assertTrue((r.banyak - s.langkah) * s.isi * s.bersih < 1000); assertEquals((r.banyak * s.harga).toInt(), r.harga) }
    @Test fun `barang per kemasan dibeli utuh`() { val s = b("Sarden kaleng"); assertEquals(2.0, d.beli(s, s.isi * s.bersih + 1).banyak, 1e-9) }
    @Test fun `pas satu kemasan nggak jadi dua`() { val s = b("Bihun"); assertEquals(1.0, d.beli(s, s.isi * s.bersih).banyak, 1e-9); assertEquals(0.0, d.beli(s, 0.0).banyak, 1e-9) }
    @Test fun `harga dari pemakai mengalahkan perkiraan`() { val s = b("Bihun"); assertEquals(9_000, d.beli(s, 10.0, 9_000).harga) }
}
