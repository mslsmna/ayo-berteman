package id.temandiet

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/** Ringkasan "yang berubah" sebelum profil disimpan. Data badannya karangan. */
class BandingTest {
    private val p = programUji(); private val pasar = pasarUji(); private val hari = LocalDate.of(2027, 1, 5)
    private val asal = Badan(175.0, 100.0, 35, true); private val lain = Badan(158.0, 68.0, 26, false)
    private val awal = Keadaan(emptyList(), emptyList(), 100.0)
    private fun s(k: Keadaan) = Selaras(p, k, hari, pasar)
    private fun beda(x: Setelan) = bandingkan(s(awal), s(awal.dengan(x))).associateBy { it.nama }

    @Test fun `angka lama dan baru berdampingan`() { val b = beda(Setelan(hari, lain, 56.0)); val j = jatah(lain, 56.0)
        assertEquals(ribuan(p.fase[0].kkal), b.getValue("Kalori sehari").lama); assertEquals(ribuan(j.kkal), b.getValue("Kalori sehari").baru); assertEquals("${j.protein} g", b.getValue("Protein sehari").baru)
        assertEquals(ribuan(s(awal).sebulan(1)), b.getValue("Belanja sebulan").lama); assertEquals(ribuan(s(awal.dengan(Setelan(hari, lain, 56.0))).sebulan(1)), b.getValue("Belanja sebulan").baru) }
    @Test fun `takaran lauk dan nasi ikut porsinya, dan menyebut contohnya`() { val b = beda(Setelan(hari, lain, 56.0)); val g = { t: String -> t.removeSuffix(" g").toInt() }; val l = b.getValue("Lauk sekali makan"); assertTrue(g(l.baru) < g(l.lama)); assertTrue(l.ket.endsWith("mentah")); val n = b.getValue("Nasi merah"); val f = s(awal.dengan(Setelan(hari, lain, 56.0))).porsi(LocalDate.of(2027, 1, 18)).karbo; val x = p.pokok.first { it.nama == "nasi merah" }; assertEquals(Math.round(x.matang * f / 10).toInt() * 10, g(n.baru)); assertEquals(x.matang, g(n.lama)); assertTrue(n.ket.endsWith("matang")) }
    @Test fun `profil yang sama berarti dua kolomnya sama`() { bandingkan(s(awal), s(awal.dengan(Setelan(hari, asal, 72.0)))).forEach { assertEquals(it.nama, it.lama, it.baru) } }
    @Test fun `yang nggak dimakan menyebut berapa masakan yang diganti`() { assertNull(beda(Setelan(hari, lain, 56.0))["Masakan diganti"]); val b = beda(Setelan(hari, asal, 72.0, listOf("Udang"))).getValue("Masakan diganti"); assertEquals("0", b.lama); assertTrue(b.baru.toInt() > 0) }
    @Test fun `snack yang porsinya beda ikut ditulis`() { val k = awal.dengan(Setelan(hari, lain, 56.0)); val f = s(k).porsi(LocalDate.of(2027, 1, 18)).ringan; val b = beda(Setelan(hari, lain, 56.0))["Sarapan dan snack"]; assertEquals(if (f == 1.0) null else "${tulisPorsi(f)} porsi", b?.baru) }
}
