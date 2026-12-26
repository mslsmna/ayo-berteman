package id.ayoberteman

import android.content.Intent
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
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.regex.Pattern

/** Menyentuh layar seperti anak dan orang tua, sambil memotret tiap layar. */
@RunWith(AndroidJUnit4::class)
class JalanTest {
    private val alat = InstrumentationRegistry.getInstrumentation()
    private val hp = UiDevice.getInstance(alat)
    private val app get() = alat.targetContext.applicationContext as Aplikasi
    private var n = 0

    @Before fun buka() {
        Configurator.getInstance().waitForIdleTimeout = 0
        alat.runOnMainSync { app.kemajuan.hapusSemua(); app.kemajuan.aturNama(""); app.kemajuan.aturBatas(0); app.kemajuan.aturJeda(0) }
        alat.targetContext.startActivity(Intent(alat.targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        tunggu(By.text("Main bebas").pkg(app.packageName), 40_000, geser = true); naik()
    }
    private fun potret(nama: String) { SystemClock.sleep(700); val f = File(app.getExternalFilesDir(null), "potret").apply { mkdirs() }; hp.takeScreenshot(File(f, "%02d-%s.png".format(++n, nama)), 0.6f, 90) }
    /** Susunan layar yang tersimpan di alat uji bisa ketinggalan, jadi dibuang dulu. */
    private fun segar() { if (android.os.Build.VERSION.SDK_INT >= 34) alat.uiAutomation.clearCache() }
    private fun cari(s: BySelector): UiObject2? = try { segar(); hp.findObject(s) } catch (e: StaleObjectException) { null }
    private fun geserTurun() { hp.swipe(hp.displayWidth * 3 / 4, hp.displayHeight * 3 / 4, hp.displayWidth * 3 / 4, hp.displayHeight / 2, 90); SystemClock.sleep(600) }
    private fun naik() { repeat(6) { hp.swipe(hp.displayWidth * 3 / 4, hp.displayHeight * 2 / 5, hp.displayWidth * 3 / 4, hp.displayHeight * 9 / 10, 12) }; SystemClock.sleep(600) }
    private fun tunggu(s: BySelector, ms: Long = 8000, geser: Boolean = false): UiObject2 {
        val t = SystemClock.uptimeMillis(); var g = 0
        while (SystemClock.uptimeMillis() - t < ms) { cari(s)?.let { return it }; SystemClock.sleep(200); if (geser && SystemClock.uptimeMillis() - t > 1200 && g++ < 60) geserTurun() }
        potret("GAGAL"); throw AssertionError("tidak ketemu: $s")
    }
    private fun ada(t: String) = cari(By.textContains(t)) != null
    private fun sentuh(s: BySelector, geser: Boolean) {
        // Layar yang masih bergerak bisa membuat hasil pencarian basi, jadi dicoba lagi.
        repeat(4) { k -> try {
            val y = tunggu(s, 20_000, geser).visibleCenter.y
            if (geser && y > hp.displayHeight * 0.88) geserTurun()
            tunggu(s, 6000).click(); SystemClock.sleep(650); return
        } catch (e: StaleObjectException) { if (k == 3) throw e; SystemClock.sleep(400) } }
    }
    private fun tekan(t: String, geser: Boolean = true) = sentuh(By.text(t), geser)
    private fun tekanKet(t: String) { tunggu(By.desc(t)).click(); SystemClock.sleep(900) }
    private fun lanjut() { SystemClock.sleep(900); sentuh(By.text(Pattern.compile("Berikutnya|Lanjut")), true); SystemClock.sleep(400) }

    @Test fun jelajah() {
        potret("beranda"); tekan("Main", false); potret("pembuka"); assertTrue("suara pembuka terdengar", app.suara.bicara)
        tekan("Ayo mulai"); potret("cerita")
        val c = Isi.cerita.getValue(Isi.minggu[0].cerita[0])
        tekan(c.adegan[0].pilihan.first { !it.ramah }.teks); potret("cerita-salah")
        c.adegan.forEachIndexed { i, a -> tekan(a.benar.teks); if (i == 0) potret("cerita-benar"); tekan("Aku udah bilang!"); lanjut() }
        potret("tebak")
        repeat(4) { k -> for (p in listOf("Senang", "Sedih", "Marah", "Takut")) { if (ada("Betul!")) break; tekan(p) }; if (k == 0) potret("tebak-benar"); lanjut() }
        potret("ramah")
        repeat(4) { k -> tekan("Ramah"); if (!ada("Betul, itu")) tekan("Kurang ramah"); if (k == 0) potret("ramah-benar"); lanjut() }
        potret("susun"); val kata = Isi.minggu[0].susun[0]
        kata.forEach { w -> val o = hp.findObjects(By.text(w)).maxBy { it.visibleCenter.y }; o.click(); SystemClock.sleep(500) }
        potret("susun-jadi"); lanjut(); potret("tamat")
        assertTrue("hari 1 tercatat", app.kemajuan.selesai.containsKey(0)); assertEquals(1, app.kemajuan.hariBerikut)
        tekan("Selesai"); SystemClock.sleep(600); potret("beranda-besok"); assertTrue(ada("Sampai besok"))
    }
    @Test fun layarLain() {
        alat.runOnMainSync { for (i in 0..11) app.kemajuan.tandaiSelesai(i); app.kemajuan.bukaSekarang(12); app.kemajuan.aturNama("Ari"); repeat(148) { app.kemajuan.tambahBintang() } }
        potret("beranda-minggu3"); tunggu(By.text("Peta 8 minggu"), 60_000, true); geserTurun(); potret("peta"); repeat(4) { geserTurun() }; potret("peta-bawah"); naik()
        tekanKet("Album stiker dan teman"); potret("album"); hp.pressBack(); SystemClock.sleep(700)
        tekan("Cerita"); potret("pustaka"); tekanKet("Kembali")
        tekan("Gambar buat teman"); val w = hp.displayWidth; val h = hp.displayHeight
        hp.swipe(w / 6, h / 3, w / 2, h / 2, 20); hp.swipe(w / 2, h / 3, w / 6, h / 2, 20); potret("gambar"); tekan("Selesai", false); potret("gambar-selesai"); tekanKet("Kembali")
        tekan("Napas tenang"); tekan("Mulai", false); SystemClock.sleep(2600); potret("napas"); tekanKet("Kembali"); naik()
        val o = tunggu(By.desc("Untuk orang tua, tahan dua detik")); hp.swipe(o.visibleCenter.x, o.visibleCenter.y, o.visibleCenter.x, o.visibleCenter.y, 450); SystemClock.sleep(900)
        potret("orangtua"); tunggu(By.textContains("Pembaruan aplikasi"))
        tunggu(By.text(Pattern.compile("Pengaturan|Kecepatan suara|Coba suara")), 60_000, true); potret("orangtua-pengaturan"); tunggu(By.text(Pattern.compile("Rekam suara keluarga|Umum")), 60_000, true); geserTurun(); tekan("Umum"); potret("orangtua-rekam")
        val t = app.kemajuan.cadangan(); alat.runOnMainSync { app.kemajuan.hapusSemua(); assertTrue(app.kemajuan.pulihkan(t)) }; assertEquals(12, app.kemajuan.selesai.size); assertEquals(148, app.kemajuan.bintang)
        // batas waktu dan istirahat
        hp.pressBack(); alat.runOnMainSync { app.kemajuan.aturJeda(15); app.kemajuan.sejakIstirahat = 15 * 60 }; SystemClock.sleep(2500); potret("istirahat"); assertTrue(ada("Istirahat sebentar"))
    }
    /** Tiap rekaman ada, dan dua kalimat benar-benar diputar sampai habis. */
    @Test fun suaraTerputar() {
        alat.runOnMainSync { app.suara.ucap("Halo, apa kabar?", "Bagus sekali! Itu cara yang ramah.") }
        val t = SystemClock.uptimeMillis(); while (app.suara.bicara && SystemClock.uptimeMillis() - t < 25_000) SystemClock.sleep(50)
        val lama = SystemClock.uptimeMillis() - t; assertTrue("diputar $lama ms", lama in 3000..20_000)
        val hilang = Isi.cerita.values.flatMap { c -> c.adegan.flatMap { listOf(it.narasi, it.tanya) } }.filter { x -> try { app.assets.openFd("suara/${Suara.kunci(x)}.mp3").close(); false } catch (e: Exception) { true } }
        assertEquals(emptyList<String>(), hilang)
    }
}
