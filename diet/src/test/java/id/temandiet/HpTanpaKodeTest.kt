package id.temandiet

import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/** HP tanpa kode program: profil dulu, lalu menunya dari berkas. Data badannya karangan. */
class HpTanpaKodeTest {
    private val asliJam = jam; @After fun kembalikan() { jam = asliJam }
    private fun pada(t: String) { jam = { LocalDate.parse(t).atTime(9, 0) } }
    private val lain = Badan(158.0, 68.0, 26, false); private val pasar = pasarUji()
    private fun contoh() = berkasUji("contoh", "src/debug/assets/program.kunci").readBytes().let { Program.isi(it, Program.turunkan("UJICOBA", it)) }
    private fun menu(ubah: (JSONObject) -> Unit = {}) = BerkasMenu.baca(BerkasMenu.buat(contoh().also(ubah)))!!
    private fun hp(s: SimpananUji = SimpananUji()) = HpTanpaKode(s)

    @Test fun `HP baru belum punya apa-apa`() { val a = hp(); assertNull(a.profil); assertNull(a.program) }
    @Test fun `profilnya tersimpan walau menunya belum ada`() { pada("2027-01-05"); val s = SimpananUji(); hp(s).isiProfil(Setelan(hariIni(), lain, 56.0, listOf("Cumi"))); val b = hp(s); assertEquals(lain, b.profil!!.badan); assertEquals(listOf("Cumi"), b.profil!!.nggak); assertNull(b.program) }
    @Test fun `menu dari berkas tetap ada sesudah aplikasinya dibuka lagi`() { pada("2027-01-05"); val s = SimpananUji(); val a = hp(s); a.isiProfil(Setelan(hariIni(), lain, 56.0)); assertTrue(a.pasang(menu())); val p = hp(s).program!!; assertTrue(p.tanpaKode); assertFalse(p.tanpaMenu); assertFalse(p.adaLatihan) }
    @Test fun `tanpa profil, menunya belum bisa dipasang`() { assertFalse(hp().pasang(menu())) }
    @Test fun `simpanan yang rusak nggak bikin macet`() { listOf("bukan json", "{}", "{\"profil\":{\"t\":\"x\"},\"program\":{\"fase\":[]}}").forEach { val a = hp(SimpananUji(it)); assertNull(a.profil); assertNull(a.program) } }

    @Test fun `begitu dipasang, menu hari ini langsung ada dan sama dengan pengirim`() { listOf("2027-01-05", "2027-01-10", "2027-01-11", "2027-01-17", "2027-01-31").forEach { t -> pada(t); val a = hp(); a.isiProfil(Setelan(hariIni(), lain, 56.0)); a.pasang(menu()); val q = a.program!!; val asal = programUji()
        val kirim = Hitung(asal, Catatan(SimpananUji(), asal.catatanAwal), pasar); val terima = a.hitung(q); assertTrue(terima.hariKe(hariIni()) in 0..6)
        (0L..34L).map { hariIni().plusDays(it) }.forEach { x -> assertEquals("$t $x", kirim.selaras.rencana(x).makan.map { it.resep to it.label }, terima.selaras.rencana(x).makan.map { it.resep to it.label }) } } }
    @Test fun `masakan di hari pertama persis pengirim, walau belum ada yang dibelanjakan`() { val asal = Program(contoh()); listOf("2027-01-05", "2027-01-08").forEach { t -> pada(t); val a = hp(); a.isiProfil(Setelan(hariIni(), lain, 56.0)); a.pasang(menu())
        val kirim = Hitung(asal, Catatan(SimpananUji(), asal.catatanAwal), pasar); val terima = a.hitung(a.program!!); (0L..1L).map { hariIni().plusDays(it) }.forEach { d -> assertEquals("$t $d", kirim.adaptif.menu(d).makan.map { it.resep to it.pokok }, terima.adaptif.menu(d).makan.map { it.resep to it.pokok }) } } }
    @Test fun `lauk yang habis sebelum belanja pertama tetap ada gantinya`() { pada("2027-01-05"); val a = hp(); a.isiProfil(Setelan(hariIni(), lain, 56.0)); a.pasang(menu()); val h = a.hitung(a.program!!); val asli = (0L..6L).map { hariIni().plusDays(it) }; val dulu = asli.map { h.adaptif.menu(it).makan.map { x -> x.resep } }
        h.adaptif.aturStok("Daging sapi cincang", false); val kini = asli.map { h.adaptif.menu(it) }; assertNotEquals(dulu, kini.map { it.makan.map { x -> x.resep } }); kini.forEach { d -> d.makan.forEach { assertFalse(it.judul, it.judul.startsWith("Lauk yang ada")) } } }
    private fun HpTanpaKode.hitung(q: Program): Hitung { val c = Catatan(SimpananUji(), q.catatanAwal); profil?.let { c.simpanProfil(it) }; return Hitung(q, c, pasar) }
    @Test fun `porsinya dari profil di HP ini`() { pada("2027-01-05"); val a = hp(); a.isiProfil(Setelan(hariIni(), lain, 56.0)); a.pasang(menu()); val h = a.hitung(a.program!!); assertEquals(jatah(lain, 56.0).kkal, h.fase.kkal); assertNotEquals(Porsi.PAS, h.selaras.porsi(hariIni())) }
    @Test fun `berkas menu yang baru nggak menggeser hari dan belanjanya`() { pada("2027-01-05"); val a = hp(); a.isiProfil(Setelan(hariIni(), lain, 56.0)); a.pasang(menu()); val dulu = a.program!!; listOf("2027-01-13", "2027-02-02", "2027-03-01").forEach { t -> pada(t); assertTrue(a.pasang(menu())); val p = a.program!!; assertEquals(dulu.mulai, p.mulai); assertEquals(dulu.belanjaMulai, p.belanjaMulai); assertEquals(dulu.menuA.map { it.kkal }, p.menuA.map { it.kkal }) } }
    @Test fun `isi berkas yang baru ikut terpasang`() { pada("2027-01-05"); val a = hp(); a.isiProfil(Setelan(hariIni(), lain, 56.0)); a.pasang(menu()); a.pasang(menu { it.getJSONObject("resep").getJSONArray("utama").getJSONObject(0).put("judul", "Ayam Baru") }); assertEquals("Ayam Baru", a.program!!.lauk[0].judul) }
    @Test fun `tanpa latihan, tugas hariannya tanpa latihan dan nggak macet`() { pada("2027-01-05"); val a = hp(); a.isiProfil(Setelan(hariIni(), lain, 56.0)); a.pasang(menu()); val h = a.hitung(a.program!!); assertTrue(h.susunLatihan().isEmpty()); (0L..40L).forEach { d -> val x = Harian(h).tugas(hariIni().plusDays(d)); assertTrue(x.isNotEmpty()); assertTrue(x.none { it.jenis == Jenis.LATIHAN }) } }
    @Test fun `program dengan kode tetap punya latihan`() { pada("2027-01-05"); val p = programUji(); assertTrue(p.adaLatihan); val h = Hitung(p, Catatan(SimpananUji(), p.catatanAwal), pasar); assertTrue(h.susunLatihan().isNotEmpty()); assertTrue(Harian(h).tugas().any { it.jenis == Jenis.LATIHAN }) }
}
