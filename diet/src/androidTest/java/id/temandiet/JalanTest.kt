package id.temandiet

import android.content.Intent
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
    private fun ket(t: String, geser: Boolean = true) = sentuh(By.descContains(t), geser)
    private fun naik() { repeat(8) { hp.swipe(hp.displayWidth / 2, hp.displayHeight / 3, hp.displayWidth / 2, hp.displayHeight * 9 / 10, 12) }; SystemClock.sleep(600) }
    private fun kembali() { hp.pressBack(); SystemClock.sleep(900) }

    @Test fun a_kode() {
        buka(SELASA); potret("kode")
        if (app.milik == null) {
            isi("Kode program", "SALAH-1234"); tekan("Buka program", false); tunggu(By.textContains("nggak cocok"), false); potret("kode-salah")
            isi("Kode program", "uji-coba"); tekan("Buka program", false)
        }
        tunggu(By.text("Sudah dimakan")); potret("hari")
    }
    @Test fun b_hariIni() {
        siap(SELASA); val f = app.milik!!.hitung; val menu = f.menuHariIni; val log = { c.log(hariIni()) }
        tekan("Sudah dimakan"); assertEquals(setOf(0), log().makan); tunggu(By.text(ribuan(f.fase.kkal - menu.makan[0].kkal)), false); potret("hari-sarapan")
        ket("Makan malam", false); SystemClock.sleep(500); potret("hari-pilih-malam"); tekan("Sudah dimakan"); assertEquals(setOf(0, 4), log().makan); ket("Sarapan", false); tekan("Batalkan"); assertEquals(setOf(4), log().makan)
        ket("Gelas 3"); assertEquals(3, log().air); ket("Gelas 3"); assertEquals(2, log().air); turun(); potret("hari-bawah")
        alat.runOnMainSync { menu.makan.indices.forEach { c.centangMakan(it, true) }; c.aturGerak(true); c.aturAir(10) }; naik(); potret("hari-habis")
        tab("Dapur"); potret("menu"); ket("Makan siang"); potret("menu-buka"); kembali()
    }
    @Test fun c_latihan() {
        siap(SELASA); tab("Latihan"); potret("latihan"); val p = app.milik!!.penghitung
        tekan("Mulai", false); SystemClock.sleep(3300); assertTrue("menghitung mundur dari 180, sekarang ${p.sisa}", p.jalan && p.sisa in 165..177)
        tekan("Lewati", false); assertEquals(1, p.ke); potret("latihan-jalan"); tekan("Jeda", false); val s = p.sisa; SystemClock.sleep(1500); assertEquals(s, p.sisa)
        alat.runOnMainSync { p.pindah(p.daftar.size - 1 - p.ke) }; SystemClock.sleep(500); tekan("Lewati", false); potret("latihan-dilewati"); assertTrue(p.selesai && !c.log(hariIni()).gerak); tekan("Tetap centang", false); assertTrue(c.log(hariIni()).gerak)
        repeat(3) { turun() }; potret("latihan-bawah"); tekan("Semua latihan dan caranya"); potret("semua-latihan"); tekan("Lainnya", false); potret("semua-latihan-lain"); kembali()
    }
    @Test fun d_progres() {
        siap(SELASA); tab("Progres"); potret("progres"); hp.findObjects(By.text("Catat")).minBy { it.visibleCenter.y }.click(); SystemClock.sleep(1200); potret("catat")
        isi("Berat dalam kg", "9"); tekan("Simpan", false); assertTrue(ada("Cek lagi")); isi("Berat dalam kg", "98,6"); potret("catat-ketik"); tekan("Simpan", false); assertEquals(98.6, c.beratKini, .001); assertTrue(ada("turun 1,4 kg"))
        tab("Catat"); repeat(3) { sentuh(By.desc("Kurangi"), false) }; tekan("Simpan", false); assertEquals(98.3, c.beratKini, .001)
        tab("Catat"); tekan("Air", false); sentuh(By.desc("Tambah"), false); potret("catat-air"); assertEquals(1, c.log(hariIni()).air); tekan("Selesai", false)
        tab("Catat"); tekan("Pinggang", false); isi("Pinggang dalam cm", "101"); tekan("Simpan", false); assertEquals(101.0, c.pinggang.single().nilai, .001); repeat(3) { turun() }; potret("progres-bawah"); tekan("Riwayat"); potret("riwayat"); kembali()
    }
    @Test fun e_dapur() {
        siap(SELASA); tab("Dapur"); val m = app.milik!!
        tekan("Resep", false); potret("resep"); tekan("Udang", false); potret("resep-udang"); val r = m.program.lauk.first { "Udang" in it.judul }; tekan(kalimat(r.judul)); potret("resep-bahan"); tekan("Masak", false); tekan("Lanjut", false); potret("resep-masak"); kembali()
        tekan("Belanja", false); potret("belanja"); val g = m.program.putaran[0]; val d = g.daftar[0]; val b = d.barang[0]; tekan(d.judul); potret("belanja-daftar"); tekan(b.nama); assertTrue(c.cek(d.kunci + 0))
        val lama = m.hitung.belanjaSebulan; hp.findObjects(By.text(ribuan(m.hitung.biaya(b)))).first().click(); SystemClock.sleep(1200); isi("Harga per ${b.satuan}", "99000"); potret("belanja-harga"); assertEquals(99_000, m.hitung.harga(b)); assertTrue(m.hitung.belanjaSebulan != lama); kembali(); kembali()
        repeat(6) { turun() }; tekan("Sesampai di rumah"); potret("pulang"); kembali(); kembali(); repeat(2) { turun() }; potret("belanja-bawah"); naik()
        tekan("Siapkan", false); potret("siapkan"); repeat(3) { turun() }; potret("siapkan-bawah"); tekan("Tiap malam"); potret("malam"); kembali()
    }
    @Test fun f_lain() {
        siap(SELASA) { c.catatBerat("78"); c.aturOnline("contoh1", "60", hariIni()) }; tunggu(By.textContains("Pesan biji selasih")); potret("pesan"); tekan("Pesan biji selasih"); potret("pesan-buka"); kembali(); naik()
        sentuh(By.desc("Lainnya"), false); potret("lainnya"); for (x in listOf("Jadwal harian", "Aturan", "Fase", "Kalau ada acara", "Kebiasaan")) { tekan(x); potret(x.lowercase().replace(' ', '-')); kembali() }
        tekan("Gelap"); repeat(3) { turun() }; potret("lainnya-bawah"); for (x in listOf("Pembaruan aplikasi", "Cadangan", "Profil dan tentang")) { tekan(x); potret(x.lowercase().replace(' ', '-')); kembali() }
        kembali(); potret("gelap-hari"); tab("Dapur"); potret("gelap-menu"); tekan("Resep", false); potret("gelap-resep"); tab("Progres"); potret("gelap-progres"); tab("Latihan"); potret("gelap-latihan")
        siap(LocalDateTime.of(2026, 12, 18, 8, 0)); tunggu(By.text("3 hari lagi mulai")); potret("sebelum-mulai")
    }
    @Test fun g_laporan() {
        siap(SELASA) { for (i in 14L downTo 0) { jam = { SELASA.minusDays(i) }; c.catatBerat(koma(100 - (14 - i) * .13)); c.aturAir((i % 9).toInt() + 2); repeat((i % 6).toInt()) { k -> c.centangMakan(k, true) }; c.aturGerak(i % 3 != 0L); if (i % 7 == 0L) c.catatPinggang(koma(102 - (14 - i) * .1)) } }
        val f = File(map, "laporan.pdf"); alat.runOnMainSync { f.outputStream().use { Laporan(app, app.milik!!).tulis(it) } }
        PdfRenderer(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)).use { r -> assertTrue(r.pageCount in 1..3) }
        tab("Progres"); turun(); turun(); potret("progres-dua-minggu"); tekan("Riwayat"); potret("riwayat-penuh"); tab("Latihan"); potret("latihan-seminggu")
    }
    companion object { private const val KODE = "UJICOBA"; private val SELASA = LocalDateTime.of(2027, 1, 5, 12, 30); private var n = 0 }
}
