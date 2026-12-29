package id.temandiet

import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/** Grafik berat waktu profilnya diganti: orang yang sama melanjutkan grafiknya, orang lain mulai dari beratnya sendiri. */
class ProgresTest {
    private val asliJam = jam; @After fun kembalikan() { jam = asliJam }
    private fun pada(t: String) { jam = { LocalDate.parse(t).atTime(9, 0) } }
    private val p = programUji(); private val c = Catatan(SimpananUji(), p.catatanAwal); private val h = Hitung(p, c, pasarUji())
    private val asal = Badan(175.0, 100.0, 35, true); private val lain = Badan(163.0, 74.0, 29, false)

    @Test fun `profil yang nggak diubah memakai berat awal program`() { pada("2027-01-05"); assertEquals(h.mulai, h.mulaiBerat); assertEquals(c.beratAwal, h.beratAwal, 0.0) }
    @Test fun `membetulkan profil sendiri nggak memutus grafiknya`() { pada("2026-12-28"); c.catatBerat("99,2"); pada("2027-01-05"); c.simpanProfil(Setelan(hariIni(), asal.copy(tinggi = 173.0, berat = 98.0), 72.0)); assertEquals(h.mulai, h.mulaiBerat); assertEquals(100.0, h.beratAwal, 0.0); assertEquals(listOf(99.2, 98.0), h.berat.map { it.nilai }) }
    @Test fun `orang lain mulai dari beratnya sendiri`() { pada("2026-12-28"); c.catatBerat("99,2"); pada("2027-01-05"); c.simpanProfil(Setelan(hariIni(), lain, 62.0)); assertEquals(hariIni(), h.mulaiBerat); assertEquals(74.0, h.beratAwal, 0.0); assertEquals(listOf(74.0), h.berat.map { it.nilai })
        pada("2027-01-19"); c.catatBerat("73"); assertEquals(74.0, h.beratAwal, 0.0); assertEquals(listOf(74.0, 73.0), h.berat.map { it.nilai }); assertEquals(74.0, h.perkiraan.first().kg, 0.0); assertEquals(62.0, h.perkiraan.last().kg, 0.0) }
    @Test fun `rencananya dihitung sejak orang itu mulai`() { pada("2027-01-05"); c.simpanProfil(Setelan(hariIni(), lain, 62.0)); val turun = h.selaras.jatah(hariIni().plusDays(1))!!.turun; assertEquals(74.0, h.rencanaBerat(hariIni())!!, .01); assertEquals(74.0 - 2 * turun, h.rencanaBerat(hariIni().plusDays(14))!!, .02); assertEquals(hariIni().plusWeeks(h.perkiraan.last().minggu.toLong()), h.tanggalTarget); assertNull(h.rencanaBerat(hariIni().minusDays(3))) }
    @Test fun `ukuran orang lain yang dibetulkan besoknya tetap satu orang`() { pada("2027-01-05"); c.simpanProfil(Setelan(hariIni(), lain, 62.0)); pada("2027-01-20"); c.simpanProfil(Setelan(hariIni(), lain.copy(tinggi = 164.0, berat = 73.0), 60.0)); assertEquals(LocalDate.parse("2027-01-05"), h.mulaiBerat); assertEquals(74.0, h.beratAwal, 0.0) }
    @Test fun `tanpa target nggak ada tanggal yang ditunggu`() { pada("2027-01-05"); assertTrue(h.adaTarget); c.simpanProfil(Setelan(hariIni(), lain, 0.0)); assertFalse(h.adaTarget) }
}
