package id.temandiet

import android.content.Intent
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime

/** Uji naik versi: isi() dijalankan di versi lama, cek() di versi baru yang dipasang menimpa. */
@RunWith(AndroidJUnit4::class)
class NaikTest {
    private val alat = InstrumentationRegistry.getInstrumentation()
    private val hp = UiDevice.getInstance(alat)
    private val app get() = alat.targetContext.applicationContext as Aplikasi
    private val map get() = File(app.getExternalFilesDir(null), "naik").apply { mkdirs() }
    private fun buka() { Configurator.getInstance().waitForIdleTimeout = 0; jam = { WAKTU }; alat.targetContext.startActivity(Intent(alat.targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)); SystemClock.sleep(4000) }
    private fun potret(nama: String) { SystemClock.sleep(800); hp.takeScreenshot(File(map, "$nama.png"), .6f, 90) }
    private fun cari(s: BySelector): UiObject2? { if (android.os.Build.VERSION.SDK_INT >= 34) alat.uiAutomation.clearCache(); return hp.findObject(s) }
    private fun tunggu(s: BySelector): UiObject2 { repeat(30) { cari(s)?.let { return it }; SystemClock.sleep(500) }; potret("GAGAL"); throw AssertionError("tidak ketemu: $s") }
    private fun isiKolom(label: String, t: String) { tunggu(By.desc(label)).click(); SystemClock.sleep(500); hp.executeShellCommand("input keyevent KEYCODE_MOVE_END" + " KEYCODE_DEL".repeat(12)); hp.executeShellCommand("input text $t"); SystemClock.sleep(800) }
    private fun tab(t: String) { if (android.os.Build.VERSION.SDK_INT >= 34) alat.uiAutomation.clearCache(); hp.findObjects(By.text(t)).maxBy { it.visibleCenter.y }.click(); SystemClock.sleep(1200) }

    /** Isi 14 hari menu, keadaan tiap barang stok, dan daftar belanjanya. Harus sama persis sebelum dan sesudah pembaruan. */
    private fun rangkum(): String { val h = app.milik!!.hitung; val a = h.adaptif; return ((0L..13L).map { d -> a.menu(hariIni().plusDays(d)).makan.joinToString(" | ") } + a.kalauAda.flatMap { v -> v.jenis.barang.map { "${it.nama} ${a.ada(it.nama)}" } } + a.paket().map { p -> p.ruang.joinToString { it.kunci } } + "${a.berubah} ${h.belanjaSebulan}").joinToString("\n") }
    private fun stok(nama: String, ya: Boolean) { val c = app.milik!!.catatan; val v = app.milik!!.hitung.adaptif.kalauAda.first { v -> v.jenis.barang.any { it.nama == nama } }; alat.runOnMainSync { c.aturCek(v.kunci(nama), ya) } }
    private fun geser() { hp.swipe(hp.displayWidth / 2, hp.displayHeight * 3 / 4, hp.displayWidth / 2, hp.displayHeight / 4, 90); SystemClock.sleep(900) }

    @Test fun isi() {
        buka(); potret("lama-1-kode")
        if (app.milik == null) { isiKolom("Kode program", "uji-coba"); hp.pressBack(); SystemClock.sleep(500); tunggu(By.text("Buka program")).click(); repeat(60) { if (app.milik == null) SystemClock.sleep(500) } }
        assertNotNull("program terbuka", app.milik); potret("lama-2-hari")
        val c = app.milik!!.catatan; val h = app.milik!!.hitung
        // Centang makan lewat tombol di layar, kalau ada; kalau tidak, lewat catatan.
        val tombol = cari(By.text("Sudah dimakan")); if (tombol != null) { tombol.click(); SystemClock.sleep(1200) } else alat.runOnMainSync { c.centangMakan(0, true, h.menuHariIni.makan[0]) }
        // Timbang lewat layar Progres.
        tab("Progres"); tunggu(By.text("Timbang")).click(); SystemClock.sleep(1200); isiKolom("Berat dalam kg", "98,6"); tunggu(By.text("Simpan")).click(); SystemClock.sleep(1200); potret("lama-3-progres")
        val b = app.milik!!.program.belanja.first().barang.first()
        alat.runOnMainSync { c.aturHarga(b.nama, "99000"); c.aturTema("terang"); c.aturAir(6); Pengingat.atur(app, "malam", true) }
        // Centang stok rumah di halaman lama: yang ada, yang pernah ada lalu habis, dan sisanya tidak disentuh.
        for (x in listOf("Tahu", "Yogurt tawar", "Teri kering")) stok(x, true); for (x in listOf("Daun pandan", "Ikan roa")) stok(x, false)
        alat.runOnMainSync { val a = h.adaptif; a.jadwal.filter { it.tanggal!! <= hariIni() }.forEach { v -> v.jenis.barang.forEach { if (it.nama != "Kol") c.aturCek(v.kunci(it.nama), true) } } }
        SystemClock.sleep(1500); buka(); potret("lama-4-sesudah-isi")
        tab("Dapur"); tunggu(By.desc("Jumat 8 Jan")).click(); SystemClock.sleep(1200); potret("lama-5-menu"); geser(); potret("lama-6-menu-bawah"); tunggu(By.text("Belanja")).click(); SystemClock.sleep(1200); repeat(6) { if (cari(By.text("Kalau lagi ada")) == null) geser() }; potret("lama-7-belanja"); tunggu(By.text("Kalau lagi ada")).click(); SystemClock.sleep(1200); potret("lama-8-kalau-lagi-ada")
        assertEquals(98.6, c.beratKini, .001); assertTrue(c.log(hariIni()).makan.isNotEmpty()); assertEquals(99_000, h.harga(b)); assertEquals("terang", c.tema); assertEquals(6, c.log(hariIni()).air)
        File(map, "rangkum-lama.txt").writeText(rangkum()); File(map, "harap.txt").writeText("${b.nama}\n${c.log(hariIni()).makan.joinToString(",")}\n${c.berat.size}")
    }

    @Test fun cek() {
        val harap = File(map, "harap.txt").readLines()
        assertNotNull("program masih terbuka tanpa kode", app.milik); buka(); potret("baru-1-buka")
        assertNull("layar kode tidak muncul", cari(By.text("Buka program")))
        val c = app.milik!!.catatan; val h = app.milik!!.hitung; val b = app.milik!!.program.belanja.flatMap { it.barang }.first { it.nama == harap[0] }
        assertEquals(98.6, c.beratKini, .001); assertEquals(harap[2].toInt(), c.berat.size)
        assertEquals(harap[1], c.log(hariIni()).makan.joinToString(","))
        assertEquals(6, c.log(hariIni()).air); assertEquals(99_000, h.harga(b)); assertEquals("terang", c.tema); assertTrue("pengingat malam", "malam" in Pengingat.pilihan)
        File(map, "rangkum-baru.txt").writeText(rangkum()); assertEquals("menu, stok, dan belanja tidak berubah", File(map, "rangkum-lama.txt").readText(), rangkum())
        val r = app.milik!!.program.semuaResep.first { it.judul.startsWith("Ayam Rica") }; assertTrue("resep tetap dirinci", r.langkah.any { it.startsWith("Cicipi") })
        tab("Progres"); tunggu(By.textContains("98")); potret("baru-2-progres")
        tab("Dapur"); tunggu(By.desc("Jumat 8 Jan")).click(); SystemClock.sleep(1200); potret("baru-3-menu"); geser(); potret("baru-4-menu-bawah")
        val a = h.adaptif; val asal = rangkum(); tunggu(By.desc("Ganti Yogurt tawar")).click(); SystemClock.sleep(1200); potret("baru-5-diganti"); assertTrue("yogurt habis", !a.ada("Yogurt tawar"))
        tunggu(By.desc("Yogurt tawar sudah ada")).click(); SystemClock.sleep(1200); assertEquals("balik persis", asal, rangkum())
        tunggu(By.desc("Ganti Daging sapi cincang")).click(); SystemClock.sleep(1200); potret("baru-6-lauk-diganti"); tunggu(By.desc("Daging sapi cincang sudah ada")).click(); SystemClock.sleep(1200); potret("baru-7-balik"); assertEquals("lauk balik persis", asal, rangkum())
    }
    companion object { private val WAKTU = LocalDateTime.of(2027, 1, 5, 12, 30) }
}
