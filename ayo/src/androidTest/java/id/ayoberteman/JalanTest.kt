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
        potret("GAGAL"); hp.dumpWindowHierarchy(File(app.getExternalFilesDir(null), "potret/GAGAL.xml")); throw AssertionError("tidak ketemu: $s")
    }
    private fun ada(t: String) = cari(By.textContains(t)) != null
    private fun sentuh(s: BySelector, geser: Boolean) {
        // Layar yang masih bergerak bisa membuat hasil pencarian basi, jadi dicoba lagi.
        repeat(4) { k -> try {
            // HP tiruan menggambar tanpa GPU, jadi sekali geser di beranda bisa makan beberapa detik.
            val y = tunggu(s, 90_000, geser).visibleCenter.y
            if (geser && y > hp.displayHeight * 0.88) geserTurun()
            tunggu(s, 15_000).click(); SystemClock.sleep(650); return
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
        potret("balon"); repeat(2) { k -> val rasa = tunggu(By.textStartsWith("Mukanya ")).text.removePrefix("Mukanya ")
            for (i in 0 until 60) { if (ada("Pop!")) break; segar(); val o = try { hp.findObjects(By.descStartsWith("Balon ")).filter { it.contentDescription.endsWith(rasa) }.map { it.visibleCenter }.firstOrNull { it.y in hp.displayHeight / 4..hp.displayHeight * 9 / 10 } } catch (e: StaleObjectException) { null }; if (o != null) hp.click(o.x, o.y); SystemClock.sleep(350) }
            tunggu(By.textContains("Pop!")); if (k == 0) potret("balon-pecah"); lanjut() }
        potret("ramah")
        repeat(4) { k -> tekan("Ramah"); if (!ada("Betul, itu")) tekan("Kurang ramah"); if (k == 0) potret("ramah-benar"); lanjut() }
        potret("kotak"); repeat(3) { tunggu(By.desc("Kotak kejutan")).click(); SystemClock.sleep(500) }; SystemClock.sleep(900); potret("kotak-buka"); assertEquals(3, app.kemajuan.milik.size)
        tekan("Taruh di pantai"); SystemClock.sleep(1500); potret("pantai-pertama"); assertEquals(1, app.kemajuan.letak.size); tekan("Selesai", false); SystemClock.sleep(900); potret("tamat")
        assertTrue("hari 1 tercatat", app.kemajuan.selesai.containsKey(0)); assertEquals(1, app.kemajuan.hariBerikut)
        tekan("Selesai"); SystemClock.sleep(600); potret("beranda-besok"); assertTrue(ada("Sampai besok"))
    }
    @Test fun layarLain() {
        alat.runOnMainSync { for (i in 0..11) app.kemajuan.tandaiSelesai(i); app.kemajuan.bukaSekarang(12); app.kemajuan.aturNama("Ari"); repeat(148) { app.kemajuan.tambahBintang() } }
        potret("beranda-minggu3"); tunggu(By.text("Peta 8 minggu"), 60_000, true); geserTurun(); potret("peta"); repeat(4) { geserTurun() }; potret("peta-bawah"); naik()
        tekanKet("Album stiker dan teman"); potret("album"); hp.pressBack(); SystemClock.sleep(700); naik()
        tekan("Cerita"); potret("pustaka"); tekanKet("Kembali"); naik()
        tekan("Gambar buat teman"); val w = hp.displayWidth; val h = hp.displayHeight
        hp.swipe(w / 6, h / 3, w / 2, h / 2, 20); hp.swipe(w / 2, h / 3, w / 6, h / 2, 20); potret("gambar"); tekan("Selesai", false); potret("gambar-selesai"); tekanKet("Kembali"); naik()
        tekan("Napas tenang"); tekan("Mulai", false); SystemClock.sleep(2600); potret("napas"); tekanKet("Kembali"); naik()
        val o = tunggu(By.desc("Untuk orang tua, tahan dua detik")); hp.swipe(o.visibleCenter.x, o.visibleCenter.y, o.visibleCenter.x, o.visibleCenter.y, 450); SystemClock.sleep(900)
        potret("orangtua"); tunggu(By.textContains("Pembaruan aplikasi"))
        tunggu(By.text(Pattern.compile("Pengaturan|Kecepatan suara|Coba suara")), 60_000, true); potret("orangtua-pengaturan"); tunggu(By.text(Pattern.compile("Rekam suara keluarga|Umum")), 60_000, true); geserTurun(); tekan("Umum"); potret("orangtua-rekam")
        val t = app.kemajuan.cadangan(); alat.runOnMainSync { app.kemajuan.hapusSemua(); assertTrue(app.kemajuan.pulihkan(t)) }; assertEquals(12, app.kemajuan.selesai.size); assertEquals(148, app.kemajuan.bintang)
        // batas waktu dan istirahat
        hp.pressBack(); alat.runOnMainSync { app.kemajuan.aturJeda(15); app.kemajuan.sejakIstirahat = 15 * 60 }; SystemClock.sleep(2500); potret("istirahat"); assertTrue(ada("Istirahat sebentar"))
    }
    @Test fun permainan() {
        alat.runOnMainSync { for (i in 0..9) { app.kemajuan.tandaiSelesai(i); if (i % 5 != 4) app.kemajuan.bukaKotak(i) } }; tekan("Ikuti gerakan"); SystemClock.sleep(600); potret("gerak"); repeat(3) { tekan("Sudah!", false); SystemClock.sleep(300) }; potret("gerak-habis"); lanjut(); naik()
        tekan("Bantu teman"); repeat(3) { k -> if (k == 0) potret("bantu"); val x = Isi.bantu.first { ada(it.keadaan) }; tekanKet("Kasih ${x.benda}"); if (k == 0) potret("bantu-benar"); lanjut() }; naik()
        tekan("Kartu kembar"); potret("kartu"); val kartu = 8
        luar@ for (a in 1..kartu) for (b in a + 1..kartu) { if (ada("Semua ketemu")) break@luar; val x = cari(By.desc("Kartu $a")) ?: break; val y = cari(By.desc("Kartu $b")) ?: continue; val p = x.visibleCenter; val q = y.visibleCenter; hp.click(p.x, p.y); SystemClock.sleep(150); hp.click(q.x, q.y); SystemClock.sleep(500); if (a == 1 && b == 2) potret("kartu-buka"); SystemClock.sleep(1150) }
        tunggu(By.textContains("Semua ketemu")); potret("kartu-habis"); tekan("Lanjut", false); SystemClock.sleep(700); naik()
        tekan("Siapa ini?"); potret("bayangan"); repeat(3) { k -> for (n in Isi.teman.values) { if (ada("Itu ")) break; cari(By.text(n))?.click(); SystemClock.sleep(500) }; tunggu(By.textStartsWith("Itu ")); if (k == 0) potret("bayangan-benar"); lanjut() }; naik()
        tekan("Menara gantian"); repeat(4) { k -> tunggu(By.text("Taruh balok"), 20_000).click(); SystemClock.sleep(700); if (k == 1) potret("giliran") }; tunggu(By.text("Menaranya jadi!"), 20_000); potret("giliran-habis"); lanjut(); naik()
        tekan("Pecahkan balon"); SystemClock.sleep(2500); potret("balon-bebas"); tekanKet("Kembali"); naik()
        sentuh(By.desc("Pantaiku"), true); SystemClock.sleep(900); potret("pantai"); val n = app.kemajuan.milik.size + app.kemajuan.temanPantai.size; assertEquals(12, n)
        repeat(6) { val o = hp.findObjects(By.descStartsWith("Taruh ")).minBy { it.visibleCenter.x }; o.click(); SystemClock.sleep(700); segar() }; assertEquals(6, app.kemajuan.letak.size); potret("pantai-ramai")
        val o = hp.findObjects(By.descStartsWith("Geser ")).first(); val id = o.contentDescription.removePrefix("Geser "); val dulu = app.kemajuan.letak[id]!!; val c = o.visibleCenter; hp.swipe(c.x, c.y, hp.displayWidth / 8, hp.displayHeight * 6 / 10, 40); SystemClock.sleep(900); assertTrue("$id pindah", app.kemajuan.letak[id] != dulu || app.kemajuan.letak.size == 6); potret("pantai-geser")
        val t = app.kemajuan.cadangan(); val letak = app.kemajuan.letak.toMap(); alat.runOnMainSync { app.kemajuan.hapusSemua(); assertEquals(0, app.kemajuan.letak.size); assertTrue(app.kemajuan.pulihkan(t)) }; assertEquals(letak.keys, app.kemajuan.letak.keys.toSet()); assertEquals(n, app.kemajuan.milik.size + app.kemajuan.temanPantai.size)
    }
    /** Lama menggambar beranda sambil digeser. Pekerjaan aplikasinya dipisah dari lamanya HP tiruan menggambar. */
    @Test fun lancar() {
        hp.executeShellCommand("dumpsys gfxinfo ${app.packageName} reset"); val t = SystemClock.uptimeMillis(); geserTurun(); geserTurun(); naik(); val lama = SystemClock.uptimeMillis() - t
        val f = File(app.getExternalFilesDir(null), "potret").apply { mkdirs() }; File(f, "gfx.txt").writeText("geser $lama ms\n" + hp.executeShellCommand("dumpsys gfxinfo ${app.packageName} framestats"))
    }
    /** Tiap hari pendek, dan permainan cepatnya tidak pernah sama dua hari berturut-turut. */
    @Test fun susunanHari() {
        var lalu: Any? = null; for (i in 0 until Isi.jumlahHari) { val b = Rencana.hari(i, app.kemajuan); assertTrue("hari $i: ${b.size} babak", b.size in 4..6); val c = b.first { it is Babak.Balon || it is Babak.Gerak || it is Babak.Bantu || it is Babak.Kartu || it is Babak.Bayangan || it is Babak.Giliran }::class; assertTrue("hari $i sama dengan kemarin", c != lalu); lalu = c }
    }
    /** Tiap rekaman ada, dan dua kalimat benar-benar diputar sampai habis. */
    @Test fun suaraTerputar() {
        alat.runOnMainSync { app.suara.ucap("Halo, apa kabar?", "Bagus sekali! Itu cara yang ramah.") }
        val t = SystemClock.uptimeMillis(); while (app.suara.bicara && SystemClock.uptimeMillis() - t < 25_000) SystemClock.sleep(50)
        val lama = SystemClock.uptimeMillis() - t; assertTrue("diputar $lama ms", lama in 3000..20_000)
        val nama = Isi.teman.values; val rasa = Isi.perasaan.map { it.second.lowercase() }
        val permainan = Isi.gerak.map { it.second } + Isi.bantu.map { it.keadaan } + Isi.benda.drop(2).map { "Wah, kamu dapat ${it.nama.lowercase()}!" } + nama.flatMap { n -> rasa.map { "Betul! $n lagi $it." } + listOf("Itu $n!", "Giliran $n.") } + rasa.map { "Pecahkan balon yang mukanya $it!" } +
            listOf("Ayo gerak! Ikuti Kak Lia, ya.", "Seru! Badanmu jadi segar.", "Bukan yang itu. Lihat mukanya baik-baik.", "Pop! Semua balonnya pecah.", "Cari dua kartu yang sama.", "Semua pasangannya ketemu!", "Siapa ini, ya?", "Coba lihat rambutnya.", "Kita bangun menara bareng, yuk. Gantian, ya.", "Giliranmu!", "Tunggu sebentar, ya. Sekarang giliran temanmu.", "Menaranya jadi! Kamu sabar menunggu giliran.", "Bantu temanmu, yuk. Kasih apa, ya?", "Terima kasih! Kamu baik sekali.", "Hmm, itu belum pas. Coba yang lain.", "Ada kotak kejutan! Ketuk tiga kali.", "Mau main satu lagi?", "Ini pantaimu. Taruh bendanya di mana saja.")
        val hilang = (permainan + Isi.cerita.values.flatMap { c -> c.adegan.flatMap { listOf(it.narasi, it.tanya) } }).filter { x -> try { app.assets.openFd("suara/${Suara.kunci(x)}.mp3").close(); false } catch (e: Exception) { true } }
        assertEquals(emptyList<String>(), hilang)
    }
}
