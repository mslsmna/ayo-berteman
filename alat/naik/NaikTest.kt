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
        SystemClock.sleep(1500); buka(); potret("lama-4-sesudah-isi")
        assertEquals(98.6, c.beratKini, .001); assertTrue(c.log(hariIni()).makan.isNotEmpty()); assertEquals(99_000, h.harga(b)); assertEquals("terang", c.tema); assertEquals(6, c.log(hariIni()).air)
        File(map, "harap.txt").writeText("${b.nama}\n${c.log(hariIni()).makan.joinToString(",")}\n${c.berat.size}")
    }

    @Test fun cek() {
        val harap = File(map, "harap.txt").readLines()
        assertNotNull("program masih terbuka tanpa kode", app.milik); buka(); potret("baru-1-buka")
        assertNull("layar kode tidak muncul", cari(By.text("Buka program")))
        val c = app.milik!!.catatan; val h = app.milik!!.hitung; val b = app.milik!!.program.belanja.flatMap { it.barang }.first { it.nama == harap[0] }
        assertEquals(98.6, c.beratKini, .001); assertEquals(harap[2].toInt(), c.berat.size)
        assertEquals(harap[1], c.log(hariIni()).makan.joinToString(","))
        assertEquals(6, c.log(hariIni()).air); assertEquals(99_000, h.harga(b)); assertEquals("terang", c.tema); assertTrue("pengingat malam", "malam" in Pengingat.pilihan)
        val r = app.milik!!.program.semuaResep.first { it.judul.startsWith("Ayam Rica") }; assertTrue("resep dirinci: ${r.bahan}", r.bahan.any { it.startsWith("Garam") } && r.bahan.any { it.startsWith("Bawang") || it.startsWith("Serai") }); assertTrue("ada langkah cicip", r.langkah.any { it.startsWith("Cicipi") })
        tab("Progres"); tunggu(By.textContains("98")); potret("baru-2-progres")
        tab("Dapur"); SystemClock.sleep(1200); potret("baru-3-menu")
    }
    companion object { private val WAKTU = LocalDateTime.of(2027, 1, 5, 12, 30) }
}
