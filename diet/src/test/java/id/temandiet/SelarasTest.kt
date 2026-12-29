package id.temandiet

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import kotlin.math.abs

/** Program contoh (kode UJICOBA) dipasangkan dengan badan karangan. Belanjanya mulai 19 Des 2026, jadi bulan berikutnya 16 Jan dan 13 Feb. */
class SelarasTest {
    private fun berkas(sifat: String, jalur: String) = listOf(File(System.getProperty(sifat) ?: ""), File(jalur)).first { it.isFile }
    private val p = berkas("contoh", "src/debug/assets/program.kunci").readBytes().let { Program.bongkar(it, Program.turunkan("UJICOBA", it)) }
    private val pasar = DaftarBahan(berkas("bahan", "src/main/assets/bahan.json").readText())
    private val hari = LocalDate.of(2027, 1, 5)
    private fun t(b: Int, h: Int) = LocalDate.of(2027, b, h)
    /** Badan yang sama dengan isian program contoh. */
    private val asal = Badan(175.0, 100.0, 35, true)
    private val lain = Badan(158.0, 68.0, 26, false)
    private fun set(b: Badan, target: Double = 72.0, nggak: List<String> = emptyList(), tgl: LocalDate = hari) = Setelan(tgl, b, target, nggak)
    private fun selaras(vararg s: Setelan, budget: Map<String, Int> = emptyMap(), harga: Map<String, Int> = emptyMap(), ganti: Map<String, String> = emptyMap(), beku: Map<String, Rencana> = emptyMap(), berat: List<Ukur> = emptyList(), t: LocalDate = hari, program: Program = p) =
        Selaras(program, Keadaan(s.toList(), berat + s.map { Ukur(it.tanggal, it.badan.berat) }, 100.0, budget, harga, ganti, beku), t, pasar)
    /** Menu satu hari seperti yang tampil: porsinya sudah disesuaikan, dan bekal ikut masakan semalam. */
    private fun Selaras.sehari(t: LocalDate): List<Makan> = rencana(t).makan.map { m -> terapkan(rencana(t.minusDays(1)).makan.last().takeIf { m.bekal && it.resep != null && t > LocalDate.of(2026, 12, 21) } ?: m, t) }
    private fun Selaras.rata(dari: LocalDate, hari: Int = 14) = (0L until hari).map { d -> sehari(dari.plusDays(d)).let { m -> m.sumOf { it.kkal } to m.sumOf { it.protein } } }.let { l -> l.sumOf { it.first } / hari.toDouble() to l.sumOf { it.second } / hari.toDouble() }
    private fun Selaras.barang(k: Int) = belanja(k).filter { it.tiap > 0 }.flatMap { it.barang }.associateBy { it.nama }
    private fun dekat(a: Double, b: Double, persen: Double) = assertTrue("$a lawan $b", abs(a - b) <= b * persen / 100)

    /* ---- yang nggak disentuh ---- */
    @Test fun `tanpa perubahan, menu dan belanjanya persis punya program`() { val s = selaras()
        (0L..60L).forEach { d -> val x = LocalDate.of(2026, 12, 21).plusDays(d); val n = d.toInt(); val asli = (if (n / 7 % 2 == 1) p.menuB else p.menuA)[n % 7]; assertEquals("$x", asli.makan, s.rencana(x).makan.map { s.terapkan(it, x) }) }
        (0..3).forEach { assertSame(p.belanja, s.belanja(it)) }; assertNull(s.jatah(hari)) }
    @Test fun `profil yang disimpan ulang dengan isi yang sama nggak mengubah apa-apa`() { val s = selaras(set(asal)); (0L..60L).forEach { d -> val x = hari.plusDays(d); assertEquals("$x", selaras().sehari(x), s.sehari(x)) }; (0..3).forEach { assertSame(p.belanja, s.belanja(it)) } }
    @Test fun `profil yang dikembalikan, semua angkanya ikut kembali`() { val s = selaras(set(lain, 56.0, tgl = t(1, 5)), set(asal, tgl = t(2, 1)), t = t(2, 1)); assertSame(p.belanja, s.belanja(2)); (0L..20L).forEach { d -> val x = t(2, 16).plusDays(d); assertEquals("$x", selaras().sehari(x), s.sehari(x)) } }

    /* ---- angka ikut profil ---- */
    @Test fun `koreksi umur setahun cuma menggeser beberapa kalori`() { val a = selaras().rata(t(2, 1)); val b = selaras(set(asal.copy(umur = 36))).rata(t(2, 1)); assertTrue("$a $b", a.first - b.first in 5.0..15.0); assertEquals(a.second, b.second, 1.0) }
    @Test fun `kalori dan protein sehari sampai ke angka baru`() { val s = selaras(set(lain, 56.0)); val j = s.jatah(t(2, 1))!!; val r = s.rata(t(2, 1)); dekat(r.first, j.kkal.toDouble(), 2.0); assertTrue("${r.second}", r.second >= j.protein * .97) }
    @Test fun `orang yang butuh lebih banyak dapat porsi lebih besar`() { val s = selaras(set(Badan(185.0, 120.0, 25, true), 90.0)); assertEquals(jatah(Badan(185.0, 120.0, 25, true), 90.0).kkal, s.jatah(t(2, 1))!!.kkal); val j = s.jatah(t(2, 1))!!; assertTrue(j.kkal > 2100); val r = s.rata(t(2, 1)); dekat(r.first, j.kkal.toDouble(), 2.0); assertTrue(s.porsi(t(2, 1)).lauk > 1) }
    @Test fun `koreksi kecil di fase 2 nggak mengubah lauk dan snack`() { val s = selaras(set(asal.copy(umur = 36, berat = 86.0))); val f = s.porsi(t(2, 1)); assertEquals(1.0, f.lauk, 0.0); assertEquals(1.0, f.ringan, 0.0); assertTrue(f.karbo < 1); val a = selaras(berat = listOf(Ukur(hari, 86.0))).rata(t(2, 1)).first; assertTrue("$a", a - s.rata(t(2, 1)).first in 3.0..17.0) }
    @Test fun `hamil berarti tanpa defisit, mulai besok`() { val s = selaras(set(lain.copy(hamil = true), 0.0)); val j = s.jatah(hari.plusDays(1))!!; assertEquals(Tahan.HAMIL, j.tahan); assertEquals(kebutuhan(lain) / 10.0, j.kkal / 10.0, .51); dekat(s.rata(t(1, 6)).first, kebutuhan(lain).toDouble(), 3.0) }

    /* ---- mulai kapan ---- */
    @Test fun `hari ini masih angka lama, besok kalorinya sudah baru`() { val s = selaras(set(lain, 56.0)); assertEquals(selaras().sehari(hari), s.sehari(hari)); assertNotEquals(selaras().sehari(hari.plusDays(1)), s.sehari(hari.plusDays(1))) }
    @Test fun `sebelum belanja berikutnya laukmu tetap, karbonya yang menutup`() { val s = selaras(set(lain, 56.0)); val x = t(1, 11); assertEquals(1.0, s.porsi(x).lauk, 0.0); dekat(s.rata(hari.plusDays(1), 12).first, s.jatah(x)!!.kkal.toDouble(), 6.0); assertEquals(1.0, s.porsi(t(1, 17)).lauk, 0.0); assertTrue(s.porsi(t(1, 18)).lauk < 1) }
    @Test fun `belanja bulan yang lagi jalan nggak berubah, bulan berikutnya ikut`() { val s = selaras(set(lain, 56.0)); assertSame(p.belanja, s.belanja(0)); assertTrue(s.barang(1).getValue("Ayam fillet dada beku").kali!! < selaras().barang(1).getValue("Ayam fillet dada beku").kali!!) }
    @Test fun `diganti tepat di hari belanja, daftar hari itu ikut`() { val s = selaras(set(lain, 56.0, tgl = t(1, 16)), t = t(1, 16)); assertNotSame(p.belanja, s.belanja(1)); assertSame(p.belanja, s.belanja(0)) }

    @Test fun `jumlah lauk yang dibeli sebanding dengan porsinya`() { val s = selaras(set(lain, 56.0)); val a = selaras().barang(1).getValue("Ayam fillet dada beku").kali!!; val b = s.barang(1).getValue("Ayam fillet dada beku").kali!!; assertTrue("$b ${s.porsi(t(1, 18))}", b >= a * s.porsi(t(1, 18)).lauk - 1e-9 && b < a * s.porsi(t(1, 18)).lauk + .1) }

    /* ---- timbangan ---- */
    @Test fun `timbangan harian nggak menggoyang belanja bulan yang lagi jalan`() { val s = set(asal.copy(berat = 130.0), 90.0, tgl = t(1, 5)); val a = selaras(s, t = t(1, 25)); val b = selaras(s, berat = listOf(Ukur(t(1, 20), 127.0), Ukur(t(1, 25), 126.0)), t = t(1, 25))
        assertEquals(a.barang(1).mapValues { it.value.kali }, b.barang(1).mapValues { it.value.kali }); assertEquals(a.jatah(t(1, 26))!!.kkal, b.jatah(t(1, 26))!!.kkal) }
    @Test fun `berat yang sudah sampai target langsung tanpa defisit`() { val s = selaras(set(lain, 60.0, tgl = t(1, 5)), berat = listOf(Ukur(t(1, 25), 59.5)), t = t(1, 25)); assertEquals(Tahan.SAMPAI, s.jatah(t(1, 26))!!.tahan) }

    /* ---- nggak dimakan ---- */
    @Test fun `yang nggak dimakan hilang dari rencana dan belanja berikutnya`() { val s = selaras(set(asal, nggak = listOf("Udang"))); assertFalse(s.nggak("Udang beku", hari)); assertTrue(s.nggak("Udang beku", hari.plusDays(1))); assertFalse(s.nggak("Tuna", hari.plusDays(1)))
        assertFalse("Udang beku" in s.barang(1)); assertTrue("Udang beku" in s.barang(0)); (0L..27L).forEach { d -> s.rencana(t(1, 18).plusDays(d)).makan.forEach { m -> assertFalse(m.judul, "udang" in m.judul.lowercase()) } } }
    @Test fun `lauk pengganti yang nggak dimakan cukup dibelanjain`() { val s = selaras(set(asal, nggak = listOf("Udang", "Cakalang", "ikan karang", "Ayam"))); val b = s.barang(1); val lama = p.menuA.plus(p.menuB).flatMap { it.makan }.mapNotNull { it.resep }.flatMap { p.lauk[it].utama.flatten() }.toSet(); val perlu = HashMap<String, Double>()
        (0L..13L).flatMap { d -> s.rencana(t(1, 18).plusDays(d)).makan.filter { it.resep != null && !it.bekal } }.forEach { m -> val r = p.lauk[m.resep!!]; perlu.merge(r.utama[0][0], Selaras.gramBaris(r.bahan.first { x -> x.startsWith(r.utama[0][0].substringBefore(' ')) }), Double::plus) }
        val baru = perlu.filterKeys { it !in lama }; assertTrue("$perlu", baru.isNotEmpty()); baru.forEach { (n, g) -> assertTrue("$n ${b.getValue(n).kali} $g", b.getValue(n).kali!! * 1000 >= g) } }
    @Test fun `kata yang ditulis sendiri cuma kena barang dengan kata itu`() { val s = selaras(set(asal, nggak = listOf("ikan karang", "kol"))); val b = hari.plusDays(1); assertTrue(s.nggak("Ikan karang", b)); assertTrue(s.nggak("Kol", b)); assertFalse(s.nggak("Ikan segar", b)); assertFalse(s.nggak("Kakao bubuk", b)) }
    @Test fun `nggak makan pedas berarti tanpa cabai`() { val s = selaras(set(asal, nggak = listOf("Pedas"))); val b = hari.plusDays(1); assertTrue(s.nggak("Cabai rawit", b)); assertTrue(s.nggak("Cabai bubuk", b)); assertFalse(s.nggak("Tomat", b)) }

    /* ---- budget ---- */
    private val jan = "2027-01-16"; private val feb = "2027-02-13"
    @Test fun `tanpa budget yang diisi, belanja nggak diutak-atik walau lewat`() { assertTrue(selaras().sebulan(1) > p.budget); assertNull(selaras().bulan(1).hasil) }
    @Test fun `belanja turun sampai muat di budget, dan bulan lain nggak ikut`() { val penuh = selaras().sebulan(1); val s = selaras(budget = mapOf(feb to penuh - 60_000)); assertTrue("${s.sebulan(2)}", s.sebulan(2) <= penuh - 60_000); assertSame(p.belanja, s.belanja(1)); assertTrue(s.bulan(2).hasil!!.cukup); assertTrue(s.bulan(2).hasil!!.ganti.isNotEmpty()) }
    @Test fun `menu yang tampil sama dengan yang dibelanjain`() { val penuh = selaras().sebulan(1); val s = selaras(budget = mapOf(jan to penuh - 100_000)); val h = s.bulan(1).hasil!!; val dimasak = (0L..13L).flatMap { d -> s.rencana(t(1, 18).plusDays(d)).makan.filter { it.resep != null && !it.bekal }.map { it.resep!! } }.toSet()
        h.ringkas.forEach { assertTrue(p.lauk[it.jadi].judul, it.jadi in dimasak) }; val nama = s.barang(1).keys; dimasak.filter { p.lauk[it].kelompok !in listOf("sapi", "tahu") }.forEach { r -> assertTrue(p.lauk[r].judul, p.lauk[r].utama.all { g -> g.any { it in nama } }) } }
    @Test fun `bekal besok ikut masakan malam yang sudah diganti`() { val s = selaras(budget = mapOf(jan to 1)); (0L..26L).forEach { d -> val malam = s.rencana(t(1, 18).plusDays(d)).makan.last(); val bekal = s.rencana(t(1, 19).plusDays(d)).makan.firstOrNull { it.bekal }; if (malam.resep != null && bekal != null) assertEquals(malam.resep, bekal.resep) } }
    @Test fun `budget yang kekecilan menyebut angka terendah`() { val h = selaras(budget = mapOf(jan to 100_000)).bulan(1).hasil!!; assertFalse(h.cukup); assertTrue(h.terendah >= h.belanja); assertTrue(h.terendah > 100_000); assertTrue(selaras(budget = mapOf(jan to h.terendah)).bulan(1).hasil!!.cukup) }
    @Test fun `budget dikembalikan, menunya kembali sama persis`() { val penuh = selaras().sebulan(1); val s = selaras(budget = mapOf(jan to penuh + 10_000)); assertSame(p.belanja, s.belanja(1)); (0L..27L).forEach { d -> assertEquals(selaras().sehari(t(1, 18).plusDays(d)), s.sehari(t(1, 18).plusDays(d))) } }
    @Test fun `harga baru sesudah belanja nggak mengganti menu bulan itu`() { val penuh = selaras().sebulan(1); val b = mapOf(jan to penuh - 60_000); val dulu = selaras(budget = b).bulan(1).rencana; val s = selaras(budget = b, harga = mapOf("Cakalang" to 200_000, "Tuna" to 1_000), beku = mapOf(jan to dulu), t = t(1, 20)); assertEquals(dulu.lauk, s.bulan(1).rencana.lauk) }
    @Test fun `protein nggak turun dari rencana waktu berhemat`() { val awal = selaras().rata(t(1, 18)).second; listOf(50_000, 150_000, 400_000).forEach { x -> val s = selaras(budget = mapOf(jan to selaras().sebulan(1) - x)); assertTrue("$x", s.rata(t(1, 18)).second >= awal - 1) } }

    /* ---- barang yang diganti waktu belanja ---- */
    @Test fun `barang yang nggak dapat diganti dengan gram yang setara`() { val kunci = "b_2027-01-16_Udang beku"; fun udang(tgl: LocalDate) = selaras(ganti = mapOf(kunci to "Cumi")).kunjungan(1).filter { it.tanggal == tgl }.flatMap { it.jenis.barang }.first { it.nama == "Udang beku" }
        val b = udang(t(1, 16)); assertEquals("Cumi", b.tampil); assertEquals(70_000, b.hargaAwal); assertTrue("${b.kali}", b.kali!! in 0.9..1.1)
        assertEquals("Udang beku", udang(t(1, 30)).tampil) }
    @Test fun `pengganti yang sudah ada di daftar hari itu ditaruh di bawah`() { val s = selaras(); var ada = 0
        s.kunjungan(1).forEach { v -> val t = v.tanggal!!; val daftar = s.kunjungan(1).filter { it.tanggal == t }.flatMap { it.jenis.barang }.mapNotNull { pasarUji().cari(it.nama)?.nama }.toSet()
            v.jenis.barang.forEach { b -> val x = s.penggantiBarang(b.nama, t).filter { !it.kadang }; val dobel = x.map { it.nama in daftar }; assertEquals("${b.nama} ${x.map { it.nama }}", dobel.sorted(), dobel); if (true in dobel && false in dobel) ada++ } }; assertTrue(ada > 0) }
    @Test fun `pengganti yang ditawarkan nggak pernah yang nggak dimakan`() { val s = selaras(set(asal, nggak = listOf("Cumi"))); assertTrue(selaras().penggantiBarang("Udang beku", t(1, 16)).any { it.nama == "Cumi" }); assertFalse(s.penggantiBarang("Udang beku", t(1, 16)).any { it.nama == "Cumi" }) }

    /* ---- HP lain lewat berkas menu ---- */
    private fun terima(badan: Badan, target: Double, h: LocalDate = hari) = Program(BerkasMenu.pasang(BerkasMenu.baca(BerkasMenu.buat(contohJson()))!!, h, badan, target, jatah(badan, target), 0))
    private fun contohJson() = berkas("contoh", "src/debug/assets/program.kunci").readBytes().let { Program.isi(it, Program.turunkan("UJICOBA", it)) }
    @Test fun `HP penerima dapat masakan yang sama dengan porsinya sendiri`() { val q = terima(lain, 56.0); val s = selaras(set(lain, 56.0), program = q); val a = selaras(); val j = s.jatah(t(1, 20))!!; assertEquals(jatah(lain, 56.0).kkal, j.kkal)
        (0L..27L).forEach { d -> val x = t(1, 18).plusDays(d); assertEquals("$x", a.rencana(x).makan.map { it.resep }, s.rencana(x).makan.map { it.resep }) }; val r = s.rata(t(1, 18)); dekat(r.first, j.kkal.toDouble(), 2.0); assertTrue("${r.second}", r.second >= j.protein * .97) }
    @Test fun `profil pertama di HP tanpa kode langsung berlaku hari itu`() { val s = selaras(set(lain, 56.0), program = terima(lain, 56.0)); assertEquals(jatah(lain, 56.0).kkal, s.jatah(hari)!!.kkal) }
    @Test fun `belanja di HP penerima lebih sedikit`() { val s = selaras(set(lain, 56.0), program = terima(lain, 56.0)); assertTrue(s.sebulan(0) < selaras().sebulan(1)) }
}
