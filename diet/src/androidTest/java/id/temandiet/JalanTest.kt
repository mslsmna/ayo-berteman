package id.temandiet

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.io.File
import java.time.LocalDateTime
import java.util.regex.Pattern

/** Memakai aplikasi dengan program contoh: dari memasukkan kode sampai laporan PDF, sambil memotret tiap layar. */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class JalanTest {
    private val alat = InstrumentationRegistry.getInstrumentation()
    private val hp = UiDevice.getInstance(alat)
    private val app get() = alat.targetContext.applicationContext as Aplikasi
    private val c get() = app.milik!!.catatan
    private val map get() = File(app.getExternalFilesDir(null), "potret").apply { mkdirs() }

    private fun buka(waktu: LocalDateTime) {
        Configurator.getInstance().waitForIdleTimeout = 0; jam = { waktu }
        alat.targetContext.startActivity(Intent(alat.targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)); SystemClock.sleep(3500)
    }
    private fun siap(waktu: LocalDateTime, atur: () -> Unit = {}) { if (app.milik == null) alat.runOnMainSync { app.pakai(Program.buka(app, KODE)!!) }; jam = { waktu }; alat.runOnMainSync { c.hapusSemua(); atur() }; buka(waktu) }
    private fun potret(nama: String) { SystemClock.sleep(700); hp.takeScreenshot(File(map, "%02d-%s.png".format(++n, nama)), .6f, 90) }
    /** Susunan layar yang tersimpan di alat uji bisa ketinggalan, jadi dibuang dulu. */
    private fun segar() { if (android.os.Build.VERSION.SDK_INT >= 34) alat.uiAutomation.clearCache() }
    private fun cari(s: BySelector): UiObject2? = try { segar(); hp.findObject(s) } catch (e: StaleObjectException) { null }
    private fun turun() { hp.swipe(hp.displayWidth / 2, hp.displayHeight * 3 / 4, hp.displayWidth / 2, hp.displayHeight / 2, 90); SystemClock.sleep(600) }
    private fun tunggu(s: BySelector, geser: Boolean = true): UiObject2 {
        repeat(45) { k -> cari(s)?.let { return it }; if (geser && k > 3) turun() else SystemClock.sleep(500) }
        potret("GAGAL"); throw AssertionError("tidak ketemu: $s")
    }
    private fun sentuh(s: BySelector, geser: Boolean = true) = repeat(4) { k -> try { if (geser && tunggu(s).visibleCenter.y > hp.displayHeight * .82) turun(); tunggu(s).click(); SystemClock.sleep(700); return } catch (e: StaleObjectException) { if (k == 3) throw e } }
    private fun tekan(t: String, geser: Boolean = true) = sentuh(By.text(t), geser)
    /** Tombol di bilah bawah, bukan judul halaman dengan nama yang sama. */
    private fun tab(t: String) { segar(); val o = hp.findObjects(By.text(t)); (if (hp.displayWidth > hp.displayHeight) o.minBy { it.visibleCenter.x } else o.maxBy { it.visibleCenter.y }).click(); SystemClock.sleep(900) }
    /** Mengetik lewat papan ketik, seperti pemakai. */
    private fun isi(label: String, t: String) { sentuh(By.desc(label)); hp.executeShellCommand("input keyevent KEYCODE_MOVE_END" + " KEYCODE_DEL".repeat(12)); hp.executeShellCommand("input text $t"); SystemClock.sleep(900) }
    private fun ada(t: String) = cari(By.textContains(t)) != null
    private fun geserKe(x: Int) { hp.swipe(hp.displayWidth * 3 / 4, tunggu(By.text(Pattern.compile("Minggu ini|Belanja & stok|Latihan|Resep|Jadwal")), false).visibleCenter.y, hp.displayWidth * 3 / 4 - x, tunggu(By.text(Pattern.compile("Minggu ini|Belanja & stok|Latihan|Resep|Jadwal")), false).visibleCenter.y, 20); SystemClock.sleep(500) }

    @Test fun a_kode() {
        buka(SELASA); potret("kode")
        if (app.milik == null) {
            isi("Kode program", "SALAH-1234"); potret("kode-ketik"); tekan("Buka program", false); tunggu(By.textContains("nggak cocok"), false); potret("kode-salah")
            isi("Kode program", "uji-coba"); tekan("Buka program", false)
        }
        tunggu(By.text("Makan hari ini")); potret("hari")
    }
    @Test fun b_hariIni() {
        siap(SELASA); val f = app.milik!!.hitung; val menu = f.menuHariIni
        hp.findObjects(By.text(menu.makan[0].judul)).first().click(); SystemClock.sleep(800); assertEquals(setOf(0), c.log(hariIni()).makan)
        tunggu(By.text(ribuan(f.fase.kkal - menu.makan[0].kkal)), false); potret("hari-sarapan")
        turun(); potret("hari-tengah"); tekan("Tambah segelas"); tekan("Tambah segelas"); assertEquals(2, c.log(hariIni()).air); tekan("Kurangi"); assertEquals(1, c.log(hariIni()).air)
        tekan("Sudah latihan"); assertTrue(c.log(hariIni()).gerak); tekan("Jadwal hari ini"); turun(); turun(); potret("hari-bawah")
        alat.runOnMainSync { menu.makan.indices.forEach { c.centangMakan(it, true) } }; repeat(9) { hp.swipe(hp.displayWidth / 2, hp.displayHeight / 3, hp.displayWidth / 2, hp.displayHeight * 9 / 10, 12) }; potret("hari-habis")
    }
    @Test fun c_latihan() {
        siap(SELASA); tab("Latihan"); potret("latihan"); val p = app.milik!!.penghitung
        tekan("Mulai", false); SystemClock.sleep(3300); assertTrue("menghitung mundur dari 180, sekarang ${p.sisa}", p.jalan && p.sisa in 170..177)
        tekan("Lewati", false); assertEquals(1, p.ke); potret("latihan-jalan"); tekan("Jeda", false); val s = p.sisa; SystemClock.sleep(1500); assertEquals(s, p.sisa)
        alat.runOnMainSync { p.pindah(p.daftar.size - 2 - p.ke) }; SystemClock.sleep(300); tekan("Lewati", false); tekan("Lewati", false); potret("latihan-dilewati"); assertTrue(!c.log(hariIni()).gerak); tekan("Tetap centang selesai", false); assertTrue(c.log(hariIni()).gerak)
        tekan("Alat di rumah"); turun(); potret("alat")
    }
    @Test fun d_progres() {
        siap(SELASA); tab("Progres"); potret("progres"); isi("Berat pagi ini (kg)", "9"); tekan("Simpan", false); assertTrue(ada("antara 20 dan 400"))
        isi("Berat pagi ini (kg)", "98,6"); potret("progres-ketik"); tekan("Simpan", false); assertEquals(98.6, c.beratKini, .001); assertTrue(ada("Turun 1,4 kg")); potret("progres-dicatat"); turun(); turun(); potret("progres-grafik"); repeat(3) { turun() }; potret("progres-bawah")
        tab("Catat"); potret("catat"); tekan("Lingkar pinggang", false); isi("Lingkar pinggang (cm)", "101"); potret("catat-isi"); hp.findObjects(By.text("Simpan")).maxBy { it.visibleCenter.y }.click(); SystemClock.sleep(900); assertEquals(101.0, c.pinggang.single().nilai, .001)
    }
    @Test fun e_program() {
        siap(SELASA); tab("Program"); potret("minggu-ini"); val m = app.milik!!
        tekan("Persiapan Minggu", false); potret("persiapan"); repeat(3) { turun() }; potret("persiapan-bawah"); repeat(9) { hp.swipe(hp.displayWidth / 2, hp.displayHeight / 3, hp.displayWidth / 2, hp.displayHeight * 9 / 10, 12) }; SystemClock.sleep(600)
        tekan("Belanja & stok", false); potret("belanja"); val d = m.program.putaran[0].daftar[0]; val b = d.barang[0]; tekan(d.judul); turun(); potret("belanja-daftar")
        val lama = m.hitung.belanjaSebulan; isi("Harga ${b.nama} per ${b.satuan}", "99000"); potret("belanja-ketik"); hp.pressBack(); SystemClock.sleep(900); assertEquals(99_000, m.hitung.harga(b)); assertTrue(m.hitung.belanjaSebulan != lama); tekan("${b.nama} · ${b.jumlah}"); assertTrue(c.cek(d.kunci + 0))
        for ((k, _) in SUB.drop(3)) { alat.runOnMainSync { c.hapusCek("r_") }; siapSub(k); potret(k); turun(); turun(); potret("$k-bawah") }
        siapSub("resep"); tekan(m.program.lauk[0].judul); turun(); potret("resep-buka")
    }
    private fun siapSub(k: String) { val nama = SUB.first { it.first == k }.second; repeat(9) { hp.swipe(hp.displayWidth / 2, hp.displayHeight / 3, hp.displayWidth / 2, hp.displayHeight * 9 / 10, 12) }; SystemClock.sleep(500)
        repeat(6) { val o = cari(By.text(nama).selected(false)) ?: hp.findObjects(By.text(nama)).minByOrNull { it.visibleCenter.y }; if (o != null && o.visibleCenter.y < hp.displayHeight / 2) { o.click(); SystemClock.sleep(900); return }; geserKe(hp.displayWidth / 3) } }
    @Test fun f_lain() {
        siap(SELASA) { c.catatBerat("78"); c.aturOnline("contoh1", "60", hariIni()) }; tunggu(By.textContains("Fase 3")); tunggu(By.text("Waktunya pesan online")); potret("fase3")
        sentuh(By.desc("Pengaturan"), false); potret("pengaturan"); tekan("Gelap"); potret("gelap"); repeat(3) { turun() }; potret("pengaturan-bawah"); hp.pressBack(); SystemClock.sleep(800); potret("gelap-hari"); tab("Progres"); potret("gelap-progres"); tab("Latihan"); potret("gelap-latihan")
        siap(LocalDateTime.of(2026, 12, 18, 8, 0)); assertTrue(ada("3 hari lagi")); potret("sebelum-mulai")
    }
    @Test fun g_laporan() {
        siap(SELASA) { for (i in 14L downTo 0) { jam = { SELASA.minusDays(i) }; c.catatBerat(koma(100 - (14 - i) * .13)); c.aturAir((i % 9).toInt()); c.centangMakan(0, true); if (i % 7 == 0L) c.catatPinggang(koma(102 - (14 - i) * .1)) } }
        val f = File(map, "laporan.pdf"); alat.runOnMainSync { f.outputStream().use { Laporan(app, app.milik!!).tulis(it) } }
        PdfRenderer(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)).use { r -> assertTrue(r.pageCount in 1..3); repeat(r.pageCount) { i -> r.openPage(i).use { h -> val g = Bitmap.createBitmap(h.width * 2, h.height * 2, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }; h.render(g, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY); File(map, "%02d-laporan.png".format(++n)).outputStream().use { g.compress(Bitmap.CompressFormat.PNG, 90, it) } } } }
        tab("Progres"); potret("progres-dua-minggu")
    }
    companion object { private const val KODE = "UJICOBA"; private val SELASA = LocalDateTime.of(2027, 1, 5, 12, 30); private var n = 0 }
}
