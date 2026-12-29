package id.temandiet

import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate

class SimpananUji(var isi: String? = null) : Simpanan { override fun baca() = isi; override fun tulis(t: String) { isi = t } }
fun berkasUji(sifat: String, jalur: String) = listOf(File(System.getProperty(sifat) ?: ""), File(jalur)).first { it.isFile }
fun programUji() = berkasUji("contoh", "src/debug/assets/program.kunci").readBytes().let { Program.bongkar(it, Program.turunkan("UJICOBA", it)) }
fun pasarUji() = DaftarBahan(berkasUji("bahan", "src/main/assets/bahan.json").readText())

/** Catatan, hitungan, dan menu dipakai bersama seperti di aplikasi. Data badannya karangan. */
class CatatanTest {
    private val asliJam = jam; @After fun kembalikan() { jam = asliJam }
    private fun pada(t: String) { jam = { LocalDate.parse(t).atTime(9, 0) } }
    private val p = programUji(); private val pasar = pasarUji()
    private fun catatan(s: SimpananUji = SimpananUji()) = Catatan(s, p.catatanAwal)
    private fun hitung(c: Catatan) = Hitung(p, c, pasar)
    private val lain = Badan(158.0, 68.0, 26, false)

    @Test fun `profil yang disimpan ikut tercatat sebagai timbangan hari itu`() { pada("2027-01-05"); val s = SimpananUji(); catatan(s).simpanProfil(Setelan(hariIni(), lain, 56.0, listOf("Udang"))); val c = catatan(s)
        assertEquals("158", c.profil("tb")); assertEquals("26", c.profil("umur")); assertFalse(c.laki); assertEquals(56.0, c.target, 0.0); assertEquals(68.0, c.beratKini, 0.0); assertEquals(1, c.berat.size); assertEquals(listOf("Udang"), c.setelan.single().nggak) }
    @Test fun `disimpan dua kali di hari yang sama, yang dipakai yang terakhir`() { pada("2027-01-05"); val c = catatan(); c.simpanProfil(Setelan(hariIni(), lain, 56.0)); c.simpanProfil(Setelan(hariIni(), lain.copy(umur = 27), 57.0)); assertEquals(27, c.setelan.single().badan.umur); pada("2027-01-06"); c.simpanProfil(Setelan(hariIni(), lain, 56.0)); assertEquals(2, c.setelan.size) }
    @Test fun `berat yang nggak diganti nggak bikin timbangan baru`() { pada("2027-01-05"); val c = catatan(); c.simpanProfil(Setelan(hariIni(), Badan(175.0, 100.0, 36, true), 72.0)); assertEquals(0, c.berat.size) }
    @Test fun `cadangan membawa profil, budget, dan pengganti`() { pada("2027-01-05"); val c = catatan(); c.simpanProfil(Setelan(hariIni(), lain, 56.0)); c.aturBudget(LocalDate.of(2027, 1, 16), 1_400_000); c.aturGantiBarang("b_x_Udang", "Cumi"); val d = catatan(); assertTrue(d.pulihkan(c.cadangan())); assertEquals(1, d.setelan.size); assertEquals(mapOf("2027-01-16" to 1_400_000), d.budget); assertEquals("Cumi", d.keadaan.ganti["b_x_Udang"]) }
    @Test fun `cadangan dari versi lama tetap bisa dipulihkan`() { val lama = JSONObject(p.catatanAwal).put("bb", org.json.JSONArray().put(JSONObject().put("t", "2026-12-25").put("kg", 99.0))); val c = catatan(); assertTrue(c.pulihkan(lama.toString())); assertEquals(99.0, c.beratKini, 0.0); assertTrue(c.setelan.isEmpty()); assertTrue(c.budget.isEmpty()) }
    @Test fun `isian profil yang rusak di cadangan dilewati, bukan bikin macet`() { val x = JSONObject(p.catatanAwal).put("ubah", org.json.JSONArray().put(JSONObject().put("t", "kapan-kapan"))); val c = catatan(); assertTrue(c.pulihkan(x.toString())); assertTrue(c.setelan.isEmpty()) }
    @Test fun `hapus catatan mempertahankan profil yang berlaku`() { pada("2027-01-05"); val c = catatan(); c.simpanProfil(Setelan(hariIni(), lain, 56.0)); c.hapusCatatan(); assertEquals(0, c.berat.size); assertEquals(68.0, c.beratKini, 0.0); assertEquals(1, c.setelan.size) }

    /* ---- menu yang tampil ---- */
    private fun Hitung.rata(dari: LocalDate) = (0L..13L).sumOf { d -> adaptif.menu(dari.plusDays(d)).makan.sumOf { it.kkal } } / 14.0
    @Test fun `menu yang tampil sampai ke jatah baru`() { pada("2027-01-20"); val c = catatan(); pada("2027-01-05"); c.simpanProfil(Setelan(hariIni(), lain, 56.0)); pada("2027-01-20"); val h = hitung(c); h.adaptif.stokRumah.forEach { h.adaptif.aturStok(it, true) }; assertEquals(1430, h.fase.kkal); assertEquals(1430.0, h.rata(hariIni()), 30.0); assertEquals("", h.catatanFase) }
    @Test fun `yang nggak dimakan nggak muncul di menu besok, juga bukan sebagai pengganti`() { pada("2027-01-05"); val c = catatan(); c.simpanProfil(Setelan(hariIni(), Badan(175.0, 100.0, 35, true), 72.0, listOf("Udang", "Telur"))); val h = hitung(c)
        // Bekal besok masih dari masakan malam ini, jadi diperiksa mulai lusa.
        (2L..40L).forEach { d -> val t = hariIni().plusDays(d); h.adaptif.menu(t).makan.forEachIndexed { i, m -> val x = m.judul.lowercase(); assertFalse("$t $x", "udang" in x || "telur" in x || "omelet" in x); h.adaptif.pilihan(t, i).forEach { (_, y) -> assertFalse("$t pilihan ${y.judul}", "udang" in y.judul.lowercase() || "omelet" in y.judul.lowercase()) } } } }
    @Test fun `resep ikut porsi, dan bumbunya tetap`() { pada("2027-01-05"); val c = catatan(); c.simpanProfil(Setelan(hariIni(), lain, 56.0)); val h = hitung(c); val i = p.lauk.indexOfFirst { it.judul == "Cakalang Kuah Asam Pedas Maluku" }; val f = h.selaras.porsi(LocalDate.of(2027, 1, 18)).lauk; assertTrue(f < 1)
        assertSame(p.lauk[i], h.adaptif.resep(i, LocalDate.of(2027, 1, 10))); val r = h.adaptif.resep(i, LocalDate.of(2027, 1, 18)); val a = p.lauk[i]; val k = a.bahan.indexOfFirst { it.startsWith("Cakalang") }; assertEquals("Cakalang ${(400 * f / 10).toInt() * 10} g", r.bahan[k]); assertEquals(a.bahan.filterIndexed { n, _ -> n != k }, r.bahan.filterIndexed { n, _ -> n != k }); assertTrue(r.gizi[1] < a.gizi[1]) }
    @Test fun `isi plastik memakai porsi periode belanjanya`() { pada("2027-01-05"); val c = catatan(); c.simpanProfil(Setelan(hariIni(), lain, 56.0)); val h = hitung(c); val a = h.adaptif.beratFreezer(h.adaptif.paket(LocalDate.of(2027, 1, 5))); val b = h.adaptif.paket(LocalDate.of(2027, 1, 16)).sumOf { it.gram }; val polos = hitung(catatan()).adaptif.paket(LocalDate.of(2027, 1, 16)).sumOf { it.gram }; assertTrue("$a $b $polos", b < polos) }
    @Test fun `barang yang diganti waktu belanja dianggap ada dan ditulis di menunya`() { pada("2027-01-16"); val c = catatan(); val h = hitung(c); val v = h.adaptif.jadwal.first { it.jenis.tiap == 14 }; val nama = "Ayam fillet dada beku"; val kunci = v.kunci(nama); c.aturCek(v.kunci("Cakalang"), true); val t = LocalDate.of(2027, 1, 18); assertFalse(h.adaptif.ada(nama, t))
        val lauk = h.selaras.penggantiBarang("Udang beku", v.tanggal!!); assertTrue(lauk.any { it.nama == "Cumi" }); c.aturGantiBarang(v.kunci("Udang beku"), "Cumi"); assertTrue(h.adaptif.ada("Udang beku", t)); assertFalse(h.adaptif.ada(nama, t)); assertNotNull(kunci)
        val i = p.lauk.indexOfFirst { it.kelompok == "udang" }; val r = h.adaptif.resep(i, t); val k = r.bahan.indexOfFirst { it.startsWith("Udang") }; assertTrue(h.adaptif.pengganti(r, k, t).toString(), h.adaptif.pengganti(r, k, t)!!.startsWith("cumi")) }

    /* ---- takaran di menu ---- */
    @Test fun `tanpa perubahan, keterangan menunya tetap seperti dulu`() { pada("2027-01-05"); val h = hitung(catatan()); (0L..13L).forEach { d -> val t = hariIni().plusDays(d); h.adaptif.menu(t).makan.forEach { assertEquals(it.pendamping.joinToString(", "), h.adaptif.keterangan(it, t)) } } }
    @Test fun `porsi yang beda ditulis gramnya`() { pada("2027-01-05"); val c = catatan(); c.simpanProfil(Setelan(hariIni(), lain, 56.0)); val h = hitung(c); val t = LocalDate.of(2027, 1, 19); val f = h.selaras.porsi(t)
        val (d, x) = (0L..13L).map { t.plusDays(it) }.firstNotNullOf { d -> h.adaptif.menu(d).makan.find { it.resep != null && p.lauk[it.resep!!].kelompok == "cakalang" && it.pokok.isNotEmpty() }?.let { d to it } }; val g = h.adaptif.takaran(x, d); val gram = (p.lauk[x.resep!!].bahan.first { it.startsWith("Cakalang") }.let { Selaras.gramBaris(it) } / 2 * f.lauk / 10 + 1e-6).let { Math.round(it) }.toInt() * 10
        assertEquals("cakalang mentah" to gram, g[0]); assertEquals(x.pokok to Math.round(p.pokok.first { it.nama == x.pokok }.matang * h.selaras.porsi(d).karbo / 10).toInt() * 10, g[1]); val k = h.adaptif.keterangan(x, d); assertTrue(k, k.startsWith("cakalang mentah ${g[0].second} g, ${x.pokok} ${g[1].second} g") && k.endsWith(x.sayur)) }
    @Test fun `porsi snack yang dikecilkan disebut`() { pada("2027-01-05"); val c = catatan(); c.simpanProfil(Setelan(hariIni(), lain, 56.0)); val h = hitung(c); val t = LocalDate.of(2027, 1, 19); val x = h.adaptif.menu(t).makan.first { it.porsi != 1.0 }; assertTrue(h.adaptif.keterangan(x, t).startsWith("${tulisPorsi(x.porsi)} porsi")) }
    @Test fun `pasangan di resep nggak menyebut gram yang sudah nggak berlaku`() { assertEquals("Nasi merah + tumis kol wortel. Alternatif sayur: bayam/sawi kalau ada.", tanpaGramKarbo("Nasi merah 150 g matang + tumis kol wortel. Alternatif sayur: bayam/sawi kalau ada.")); assertEquals("Ubi + kangkung 200 g.", tanpaGramKarbo("Ubi 100 g + kangkung 200 g.")); assertEquals("Kentang rebus + kangkung rebus.", tanpaGramKarbo("Kentang rebus 200 g + kangkung rebus.")) }

    /* ---- budget ---- */
    @Test fun `budget yang tampil dari program sampai diisi sendiri`() { pada("2027-01-05"); val c = catatan(); val h = hitung(c); assertEquals(p.budget, h.budget(0)); c.aturBudget(LocalDate.of(2027, 1, 16), 1_400_000); assertEquals(p.budget, h.budget(0)); assertEquals(1_400_000, h.budget(1)); assertEquals(1_400_000, h.budget(2)) }
    @Test fun `budget yang dikosongkan kembali ke angka sebelumnya`() { pada("2027-01-05"); val c = catatan(); val h = hitung(c); c.aturBudget(LocalDate.of(2027, 1, 16), 1_400_000); c.aturBudget(LocalDate.of(2027, 2, 13), 1_200_000); c.aturBudget(LocalDate.of(2027, 2, 13), 0); assertEquals(1_400_000, h.budget(2)); c.aturBudget(LocalDate.of(2027, 1, 16), 0); assertEquals(p.budget, h.budget(1)); assertEquals(0, h.selaras.budget(1)) }
    @Test fun `garis target ikut profil`() { pada("2027-01-05"); val c = catatan(); val h = hitung(c); assertEquals(p.fase.map { it.ke.toDouble() }, h.tandaBerat); assertTrue(h.selaras.pakaiFase); c.simpanProfil(Setelan(hariIni(), lain, 56.0)); assertEquals(listOf(56.0), h.tandaBerat); assertFalse(h.selaras.pakaiFase); c.simpanProfil(Setelan(hariIni(), lain, 0.0)); assertEquals(emptyList<Double>(), h.tandaBerat) }
    @Test fun `koreksi kecil tetap memakai fase program`() { pada("2027-01-05"); val c = catatan(); c.simpanProfil(Setelan(hariIni(), Badan(175.0, 100.0, 36, true), 72.0)); val h = hitung(c); assertTrue(h.selaras.pakaiFase); assertEquals(p.fase.map { it.ke.toDouble() }, h.tandaBerat) }
    @Test fun `harga yang diganti sesudah belanja nggak mengganti menu bulan itu`() { pada("2027-01-10"); val c = catatan(); val h = hitung(c); c.aturBudget(LocalDate.of(2027, 1, 16), h.selaras.sebulan(1) - 60_000); pada("2027-01-17"); h.bekukan(); val t = LocalDate.of(2027, 1, 18); val dulu = (0L..13L).map { h.selaras.rencana(t.plusDays(it)).makan.map { m -> m.resep } }
        c.aturHarga("Cakalang", "300000"); c.aturHarga("Ayam fillet dada beku", "1000"); assertEquals(dulu, (0L..13L).map { h.selaras.rencana(t.plusDays(it)).makan.map { m -> m.resep } }) }
    @Test fun `tanpa budget, nggak ada yang dibekukan`() { pada("2027-01-17"); val c = catatan(); val v = c.versi; hitung(c).bekukan(); assertEquals(v, c.versi) }

    @Test fun `barang yang ditukar nggak menghitung ulang menu yang muat`() { pada("2027-01-05"); val c = catatan(); val h = hitung(c); val b = LocalDate.of(2027, 1, 16); c.aturBudget(b, h.selaras.sebulan(1) - 60_000); val dulu = h.selaras.bulan(1)
        val k = h.adaptif.jadwal.first { it.tanggal!! >= hariIni() }; val x = k.jenis.barang.first { h.selaras.penggantiBarang(it.nama, k.tanggal!!).isNotEmpty() }; c.aturGantiBarang(k.kunci(x.nama), h.selaras.penggantiBarang(x.nama, k.tanggal!!).first().nama); assertSame(dulu, h.selaras.bulan(1))
        c.aturBudget(b, h.selaras.sebulan(1) - 200_000); assertNotSame(dulu, h.selaras.bulan(1)); val kini = h.selaras.bulan(1); c.aturHarga(x.nama, "99000"); assertNotSame(kini, h.selaras.bulan(1)); assertEquals(hitung(c).selaras.bulan(1).rencana.lauk, h.selaras.bulan(1).rencana.lauk) }

    /* ---- perkiraan berat ---- */
    @Test fun `perkiraan berat berhenti di target baru`() { pada("2027-01-05"); val c = catatan(); c.simpanProfil(Setelan(hariIni(), lain, 60.0)); val r = hitung(c).perkiraan; assertEquals(60.0, r.last().kg, .01); assertTrue(r.any { it.kg == 68.0 }) }
    @Test fun `tanpa defisit, perkiraannya datar`() { pada("2027-01-05"); val c = catatan(); c.simpanProfil(Setelan(hariIni(), lain.copy(hamil = true), 0.0)); val r = hitung(c).perkiraan; assertEquals(68.0, r.last().kg, .01); assertTrue(r.size > 1) }
    @Test fun `barang yang ditukar langsung tampil di jadwal belanja`() { pada("2027-01-05"); val p = programUji(); val c = Catatan(SimpananUji(), p.catatanAwal); val h = Hitung(p, c, pasarUji()); fun barang() = h.adaptif.jadwal.first { it.tanggal!! >= hariIni() }.let { k -> k to k.jenis.barang[0] }
        val (k, b) = barang(); assertEquals("", b.ganti); val ke = h.selaras.penggantiBarang(b.nama, k.tanggal!!).first().nama; c.aturGantiBarang(k.kunci(b.nama), ke); assertEquals(ke, barang().second.ganti); c.aturGantiBarang(k.kunci(b.nama), null); assertEquals("", barang().second.ganti) }
}
