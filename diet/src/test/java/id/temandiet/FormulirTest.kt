package id.temandiet

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/** Isian profil sebelum disimpan. Data badannya karangan. */
class FormulirTest {
    private val hari = LocalDate.of(2027, 1, 5)
    private val penuh = Formulir("158", "68", "26", "56", laki = false)

    @Test fun `isian lengkap jadi profil`() { val s = penuh.copy(nggak = listOf("Cumi")).setelan(hari)!!; assertEquals(Badan(158.0, 68.0, 26, false), s.badan); assertEquals(56.0, s.target, 0.0); assertEquals(listOf("Cumi"), s.nggak); assertEquals(hari, s.tanggal) }
    @Test fun `koma dan titik dibaca sama`() { assertEquals(68.5, penuh.copy(berat = "68,5").setelan(hari)!!.badan.berat, 0.0); assertEquals(68.5, penuh.copy(berat = "68.5").setelan(hari)!!.badan.berat, 0.0) }
    @Test fun `yang belum diisi belum jadi profil, tapi nggak disebut salah`() { listOf(penuh.copy(tinggi = ""), penuh.copy(berat = ""), penuh.copy(umur = ""), penuh.copy(laki = null)).forEach { assertNull(it.setelan(hari)); assertNull(it.salah) }; assertNull(Formulir().salah) }
    @Test fun `target boleh kosong`() { assertEquals(0.0, penuh.copy(target = "").setelan(hari)!!.target, 0.0) }
    @Test fun `isian yang nggak masuk akal disebut di kolomnya, dan nggak bisa disimpan`() { mapOf("tinggi" to penuh.copy(tinggi = "15"), "berat" to penuh.copy(berat = "680"), "umur" to penuh.copy(umur = "5"), "target" to penuh.copy(target = "40")).forEach { (k, f) -> assertEquals(k, f.kolomSalah); assertNotNull(k, f.salah); assertNull(k, f.setelan(hari)) } }
    @Test fun `kesalahan kelihatan walau kolom lain masih kosong`() { assertEquals("berat", Formulir(berat = "680").kolomSalah); assertNull(Formulir(target = "40").kolomSalah) }
    @Test fun `hamil cuma dihitung buat perempuan`() { assertTrue(penuh.copy(hamil = true).setelan(hari)!!.badan.hamil); assertFalse(penuh.copy(laki = true, hamil = true).setelan(hari)!!.badan.hamil) }
    @Test fun `yang nggak dimakan bisa ditambah, dilepas, dan ditulis sendiri`() { val a = penuh.pilih("Cumi").pilih("Udang"); assertEquals(listOf("Cumi", "Udang"), a.nggak); assertEquals(listOf("Udang"), a.pilih("Cumi").nggak); assertEquals(listOf("Cumi", "Udang", "Ikan karang"), a.tulis("  ikan  karang ").nggak); assertEquals(a, a.tulis(" ")); assertEquals(a, a.tulis("cumi")) }
    @Test fun `disimpan dan dibuka lagi, isinya sama`() { val a = penuh.copy(berat = "68,", hamil = true, nggak = listOf("Cumi", "Ikan karang")); assertEquals(a, Formulir.buka(a.simpan())); assertEquals(Formulir(), Formulir.buka(Formulir().simpan())); assertNull(Formulir.buka(emptyList())) }
    @Test fun `dari profil yang berlaku`() { assertEquals(Formulir("158", "68,4", "26", "56", false, false, listOf("Cumi")), Formulir.dari(Setelan(hari, Badan(158.0, 68.4, 26, false), 56.0, listOf("Cumi")))); assertEquals("", Formulir.dari(Setelan(hari, Badan(158.0, 68.0, 26, false), 0.0)).target) }
    @Test fun `dibandingkan dengan isian awal`() { val s = Setelan(hari, Badan(158.0, 68.0, 26, false), 56.0); assertTrue(penuh.sama(s)); assertTrue(penuh.copy(berat = "68,0").sama(s)); assertFalse(penuh.copy(umur = "27").sama(s)); assertFalse(penuh.pilih("Cumi").sama(s)) }
}
