package id.ayoberteman

import android.graphics.Bitmap
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.geometry.Offset
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Memakai aplikasi seperti anak dan orang tua, sambil memotret tiap layar. */
@RunWith(AndroidJUnit4::class)
class JalanTest {
    @get:Rule val r = createAndroidComposeRule<MainActivity>()
    private val app get() = r.activity.application as Aplikasi
    private var n = 0

    private fun potret(nama: String) {
        r.mainClock.advanceTimeBy(400); Thread.sleep(350)
        val b = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val f = File(r.activity.getExternalFilesDir(null), "potret").apply { mkdirs() }
        File(f, "%02d-%s.png".format(++n, nama)).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
    private fun tekan(t: String, sebagian: Boolean = false) {
        val x = r.onAllNodesWithText(t, substring = sebagian).onFirst()
        try { x.performScrollTo() } catch (e: AssertionError) {}
        x.performClick(); maju()
    }
    private fun maju(ms: Long = 500) { r.mainClock.advanceTimeBy(ms) }
    private fun ada(t: String) = r.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test fun jelajah() {
        r.mainClock.autoAdvance = false
        r.runOnUiThread { app.kemajuan.hapusSemua(); app.kemajuan.aturBatas(0); app.kemajuan.aturJeda(0) }
        maju(800); potret("beranda")
        tekan("Main"); maju(); potret("pembuka"); assertTrue(app.suara.bicara)
        tekan("Ayo mulai"); potret("cerita")
        // cerita pertama: pilih yang salah dulu, lalu yang ramah
        val c = Isi.cerita.getValue(Isi.minggu[0].cerita[0])
        tekan(c.adegan[0].pilihan.first { !it.ramah }.teks); maju(800); potret("cerita-salah")
        c.adegan.forEachIndexed { i, a -> tekan(a.benar.teks); maju(800); if (i == 0) potret("cerita-benar"); tekan("Aku udah bilang!"); tekan("Lanjut"); maju() }
        potret("tebak")
        for (k in 0 until 4) { listOf("Senang", "Sedih", "Marah", "Takut").forEach { if (!ada("Berikutnya") && !ada("Lanjut")) { tekan(it); maju() } }; if (k == 0) potret("tebak-benar"); if (ada("Berikutnya")) tekan("Berikutnya") else tekan("Lanjut"); maju() }
        potret("ramah")
        for (k in 0 until 4) { tekan("Ramah"); maju(); if (!ada("Berikutnya") && !ada("Lanjut")) { tekan("Kurang ramah"); maju() }; if (k == 0) potret("ramah-benar"); if (ada("Berikutnya")) tekan("Berikutnya") else tekan("Lanjut"); maju() }
        potret("susun")
        Isi.minggu[0].susun[0].forEach { tekan(it) }; maju(); potret("susun-jadi"); tekan("Lanjut"); maju(800); potret("tamat")
        assertTrue(app.kemajuan.selesai.containsKey(0)); assertEquals(1, app.kemajuan.hariBerikut)
        tekan("Selesai"); maju(800); potret("beranda-besok"); assertTrue(ada("Sampai besok"))

        // hari-hari berikutnya dan layar lain
        r.runOnUiThread { for (i in 0..11) app.kemajuan.tandaiSelesai(i); app.kemajuan.bukaSekarang(12); app.kemajuan.aturNama("Ari") }
        maju(800); potret("beranda-minggu3")
        tekan("Peta 8 minggu"); r.onAllNodesWithText("Minggu 1").onFirst().performScrollTo(); maju(); potret("peta")
        r.onNodeWithContentDescription("Album stiker dan teman").performScrollTo().performClick(); maju(800); potret("album"); kembali()
        tekan("Cerita"); maju(800); potret("pustaka"); kembali()
        tekan("Gambar buat teman"); maju(800)
        r.onAllNodes(hasText("Kuas besar")).onFirst().performClick(); maju()
        potret("gambar"); tekan("Selesai"); maju(); potret("gambar-selesai"); kembali()
        tekan("Napas tenang"); maju(800); tekan("Mulai"); maju(3000); potret("napas"); kembali()
        orangTua(); maju(800); potret("orangtua")
        r.onAllNodesWithText("Pengaturan").onFirst().performScrollTo(); maju(); potret("orangtua-pengaturan")
        r.onAllNodesWithText("Rekam suara keluarga").onFirst().performScrollTo(); maju(); tekan("Umum"); maju(); potret("orangtua-rekam")
        // cadangan bolak-balik
        r.runOnUiThread { val t = app.kemajuan.cadangan(); app.kemajuan.hapusSemua(); assertTrue(app.kemajuan.pulihkan(t)); assertEquals(12, app.kemajuan.selesai.size) }
    }
    private fun kembali() { r.onNodeWithContentDescription("Kembali").performClick(); maju(800) }
    private fun orangTua() { r.onNodeWithContentDescription("Untuk orang tua, tahan dua detik").performScrollTo().performTouchInput { down(center) }; maju(2000); r.waitForIdle(); r.onAllNodesWithText("Untuk orang tua").fetchSemanticsNodes().also { assertTrue("menu orang tua terbuka", it.isNotEmpty()) } }

    /** Tiap kalimat harus benar-benar bisa diputar sampai habis di Android. */
    @Test fun suaraTerputar() {
        val k = listOf("Halo, apa kabar?", "Bagus sekali! Itu cara yang ramah."); r.runOnUiThread { app.suara.ucap(*k.toTypedArray()) }
        val t = System.currentTimeMillis(); while (app.suara.bicara && System.currentTimeMillis() - t < 20_000) Thread.sleep(50)
        val lama = System.currentTimeMillis() - t; assertTrue("dua kalimat selesai diputar dalam $lama ms", lama in 2500..19_000)
        val kosong = Isi.cerita.values.flatMap { c -> c.adegan.flatMap { listOf(it.narasi, it.tanya) } }.filter { x -> try { app.assets.openFd("suara/${Suara.kunci(x)}.mp3").close(); false } catch (e: Exception) { true } }
        assertEquals(emptyList<String>(), kosong)
    }
}
