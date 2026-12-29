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
import java.time.LocalDateTime

/** Uji naik versi: isi() dijalankan di versi lama, cek() di versi baru yang dipasang menimpa. Cuma memakai yang ada di dua-duanya. */
@RunWith(AndroidJUnit4::class)
class NaikTest {
    private val alat = InstrumentationRegistry.getInstrumentation()
    private val hp = UiDevice.getInstance(alat)
    private val app get() = alat.targetContext.applicationContext as Aplikasi
    private val map get() = File(app.getExternalFilesDir(null), "naik").apply { mkdirs() }
    private fun buka() { Configurator.getInstance().waitForIdleTimeout = 0; jam = { WAKTU }; alat.targetContext.startActivity(Intent(alat.targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)); SystemClock.sleep(4000) }
    private fun potret(nama: String) { SystemClock.sleep(800); hp.takeScreenshot(File(map, "$nama.png"), 1f, 90) }
    private fun cari(s: BySelector): UiObject2? { if (android.os.Build.VERSION.SDK_INT >= 34) alat.uiAutomation.clearCache(); return hp.findObject(s) }
    private fun tunggu(s: BySelector): UiObject2 { repeat(30) { cari(s)?.let { return it }; SystemClock.sleep(500) }; potret("GAGAL"); throw AssertionError("tidak ketemu: $s") }
    private fun isiKolom(label: String, t: String) { tunggu(By.desc(label)).click(); SystemClock.sleep(500); hp.executeShellCommand("input keyevent KEYCODE_MOVE_END" + " KEYCODE_DEL".repeat(12)); hp.executeShellCommand("input text $t"); SystemClock.sleep(800) }
    private fun tab(t: String) { if (android.os.Build.VERSION.SDK_INT >= 34) alat.uiAutomation.clearCache(); hp.findObjects(By.text(t)).maxBy { it.visibleCenter.y }.click(); SystemClock.sleep(1200) }

    /** Menu 14 hari, keadaan stok, isi plastik, dan perkiraan belanja. Harus sama persis sebelum dan sesudah pembaruan. */
    private fun rangkum(): String { val h = app.milik!!.hitung; val a = h.adaptif
        return ((0L..13L).map { d -> a.menu(hariIni().plusDays(d)).makan.joinToString(" | ") { "${it.label} ${it.judul} ${it.kkal} ${it.protein} ${it.karbo} ${it.lemak} ${it.resep} ${it.pokok} ${it.sayur} ${it.bekal} ${it.pengganti}" } } +
            a.kalauAda.flatMap { v -> v.jenis.barang.map { "${it.nama} ${a.ada(it.nama)}" } } + a.paket().map { p -> p.ruang.joinToString { it.kunci } } + a.jadwal.map { v -> "${v.tanggal} ${v.jenis.barang.joinToString { "${it.nama} ${it.jumlah}" }}" } + "${a.berubah} ${h.belanjaSebulan} ${h.fase.kkal}").joinToString("\n") }
    private fun stok(nama: String, ya: Boolean) { val c = app.milik!!.catatan; val v = app.milik!!.hitung.adaptif.kalauAda.first { v -> v.jenis.barang.any { it.nama == nama } }; alat.runOnMainSync { c.aturCek(v.kunci(nama), ya) } }

    @Test fun isi() {
        buka(); isiKolom("Kode program", "uji-coba"); hp.pressBack(); SystemClock.sleep(500); tunggu(By.text("Buka program")).click(); repeat(60) { if (app.milik == null) SystemClock.sleep(500) }
        assertNotNull("program terbuka", app.milik); val c = app.milik!!.catatan; val h = app.milik!!.hitung
        alat.runOnMainSync { c.centangMakan(0, true, h.menuHariIni.makan[0]) }
        tab("Progres"); tunggu(By.text("Timbang")).click(); SystemClock.sleep(1200); isiKolom("Berat dalam kg", "98,6"); tunggu(By.text("Simpan")).click(); SystemClock.sleep(1200)
        val b = app.milik!!.program.belanja.first().barang.first(); alat.runOnMainSync { c.aturHarga(b.nama, "99000"); c.aturTema("terang"); c.aturAir(6); Pengingat.atur(app, "malam", true) }
        for (x in listOf("Tahu", "Teri kering")) stok(x, true); for (x in listOf("Daun pandan", "Ikan roa")) stok(x, false)
        alat.runOnMainSync { h.adaptif.jadwal.filter { it.tanggal!! <= hariIni() }.forEach { v -> v.jenis.barang.forEach { if (it.nama != "Kol") c.aturCek(v.kunci(it.nama), true) } } }
        SystemClock.sleep(1500); buka(); potret("lama-1-hari"); tab("Dapur"); potret("lama-2-menu")
        assertEquals(98.6, c.beratKini, .001); assertEquals(99_000, h.harga(b)); File(map, "rangkum-lama.txt").writeText(rangkum()); File(map, "harap.txt").writeText("${b.nama}\n${c.log(hariIni()).makan.joinToString(",")}\n${c.berat.size}")
    }

    @Test fun cek() {
        val harap = File(map, "harap.txt").readLines(); assertNotNull("program masih terbuka tanpa kode", app.milik); buka(); potret("baru-1-hari"); assertNull("layar kode tidak muncul", cari(By.text("Buka program")))
        val c = app.milik!!.catatan; val h = app.milik!!.hitung; val b = app.milik!!.program.belanja.flatMap { it.barang }.first { it.nama == harap[0] }
        assertEquals(98.6, c.beratKini, .001); assertEquals(harap[2].toInt(), c.berat.size); assertEquals(harap[1], c.log(hariIni()).makan.joinToString(",")); assertEquals(6, c.log(hariIni()).air); assertEquals(99_000, h.harga(b)); assertEquals("terang", c.tema); assertTrue("pengingat malam", "malam" in Pengingat.pilihan)
        File(map, "rangkum-baru.txt").writeText(rangkum()); assertEquals("menu, stok, dan belanja tidak berubah", File(map, "rangkum-lama.txt").readText(), rangkum())
        tab("Dapur"); potret("baru-2-menu"); tab("Progres"); tunggu(By.textContains("98")); potret("baru-3-progres")
        tunggu(By.desc("Lainnya")).click(); SystemClock.sleep(1200); tunggu(By.text("Profil")).click(); SystemClock.sleep(1500); tunggu(By.text("98,6")); potret("baru-4-profil")
    }
    companion object { private val WAKTU = LocalDateTime.of(2027, 1, 5, 12, 30) }
}
