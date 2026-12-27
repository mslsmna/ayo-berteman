package id.temandiet

import org.junit.Assert.*
import org.junit.Test

/** Semua badan di sini karangan. */
class ProfilTest {
    private val pria = Badan(168.0, 82.0, 32, true)
    private val wanita = Badan(158.0, 68.0, 26, false)

    @Test fun `kebutuhan memakai rumus Mifflin kali 1,4`() { assertEquals(2401, kebutuhan(pria)); assertEquals(1927, kebutuhan(wanita)) }
    @Test fun `jatah umum mengurangi paling banyak 500 kkal dan dibulatkan ke 10`() { assertEquals(1900, jatah(pria).kkal); assertEquals(1430, jatah(wanita).kkal) }
    @Test fun `turunnya ikut kalori yang benar-benar dikurangi`() = assertEquals(.45, jatah(wanita).turun, .01)
    @Test fun `badan ringan dibatasi 1 persen berat seminggu, bukan 500 kkal`() {
        val b = Badan(150.0, 43.0, 25, false); val j = jatah(b)   // 1% dari 43 kg = 473 kkal sehari
        assertTrue("${j.turun}", j.turun <= .43 + .01); assertTrue(kebutuhan(b) - j.kkal <= 473 + 5) }

    @Test fun `perempuan nggak pernah di bawah 1200`() = assertEquals(1200, jatah(Badan(145.0, 45.0, 60, false)).kkal)
    @Test fun `laki-laki nggak pernah di bawah 1500`() = assertEquals(1500, jatah(Badan(155.0, 55.0, 65, true)).kkal)
    @Test fun `kebutuhan di bawah batas bawah tetap diberi batas bawah tanpa janji turun`() { val b = Badan(145.0, 40.0, 85, false); assertTrue(kebutuhan(b) < 1200); val j = jatah(b); assertEquals(1200, j.kkal); assertEquals(0.0, j.turun, 1e-9) }

    @Test fun `hamil atau menyusui tanpa defisit`() { val j = jatah(wanita.copy(hamil = true)); assertEquals(Tahan.HAMIL, j.tahan); assertEquals(1930, j.kkal); assertEquals(0.0, j.turun, 1e-9) }
    @Test fun `umur 17 tanpa defisit, umur 18 sudah boleh`() { assertEquals(Tahan.ANAK, jatah(wanita.copy(umur = 17)).tahan); assertNull(jatah(wanita.copy(umur = 18)).tahan) }
    @Test fun `IMT di bawah 18,5 tanpa defisit, tepat 18,5 boleh`() {
        val tepat = 18.5 * 1.6 * 1.6
        assertEquals(Tahan.KURUS, jatah(Badan(160.0, tepat - .1, 25, false)).tahan); assertNull(jatah(Badan(160.0, tepat, 25, false)).tahan) }
    @Test fun `berat sudah di target berarti berat tetap`() { val j = jatah(wanita, target = 68.0); assertEquals(Tahan.SAMPAI, j.tahan); assertEquals(1930, j.kkal) }

    @Test fun `protein 1,25 g per kg dibulatkan ke 5`() { assertEquals(85, jatah(wanita).protein); assertEquals(105, jatah(pria).protein) }
    @Test fun `protein orang berat sekali dihitung dari IMT 30`() = assertEquals(110, jatah(Badan(170.0, 150.0, 30, true)).protein)

    private val program = Dasar(pria, 1700, 140)
    @Test fun `profil yang nggak disentuh memakai angka program apa adanya`() { val j = jatah(pria, dasar = program); assertEquals(1700, j.kkal); assertEquals(140, j.protein); assertNull(j.tahan) }
    @Test fun `koreksi umur setahun cuma menggeser beberapa kalori`() = assertEquals(1690, jatah(pria.copy(umur = 33), dasar = program).kkal)
    @Test fun `ganti orang menggeser sebesar selisih kebutuhannya`() = assertEquals(1230, jatah(wanita, dasar = program).kkal)   // 1700 - (2401 - 1927) = 1226
    @Test fun `pergeseran program tetap kena batas 1 persen dan batas bawah`() {
        val kecil = Badan(150.0, 50.0, 40, false); val j = jatah(kecil, dasar = program); assertTrue(j.kkal >= 1200); assertTrue(j.turun <= .51) }
    @Test fun `defisit program yang besar dipotong ke 1 persen berat orang yang lebih ringan`() { val j = jatah(Badan(180.0, 60.0, 18, true), dasar = Dasar(pria, 1500, 140)); assertEquals(1640, j.kkal); assertTrue("${j.turun}", j.turun <= .601) }
    @Test fun `hamil mengalahkan angka program`() = assertEquals(Tahan.HAMIL, jatah(wanita.copy(hamil = true), dasar = program).tahan)
    @Test fun `protein program ikut berat`() = assertEquals(115, jatah(pria.copy(berat = 68.0), dasar = program).protein)

    @Test fun `berat sehat terendah dibulatkan naik supaya IMT nya nggak kurang`() { assertEquals(46.2, beratSehat(158.0), 1e-9); assertTrue(beratSehat(158.0) / (1.58 * 1.58) >= 18.5) }

    @Test fun `isian wajar diterima, termasuk tepat di batas`() { assertNull(salahIsian(158.0, 68.0, 26, 56.0)); assertNull(salahIsian(120.0, 30.0, 10, 0.0)); assertNull(salahIsian(220.0, 250.0, 90, 0.0)) }
    @Test fun `isian di luar batas ditolak dengan batasnya disebut`() {
        assertEquals("Tinggi diisi 120 sampai 220 cm.", salahIsian(119.0, 68.0, 26, 0.0)); assertEquals("Berat diisi 30 sampai 250 kg.", salahIsian(158.0, 251.0, 26, 0.0)); assertEquals("Umur diisi 10 sampai 90 tahun.", salahIsian(158.0, 68.0, 9, 0.0)) }
    @Test fun `target di bawah berat sehat ditolak`() = assertEquals("Target paling rendah 46,2 kg buat tinggi 158 cm.", salahIsian(158.0, 68.0, 26, 46.0))
}
