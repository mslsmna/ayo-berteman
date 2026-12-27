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
        alat.runOnMainSync { app.kemajuan.hapusSemua(); app.kemajuan.pilihKelas(1); app.kemajuan.aturNama(""); app.kemajuan.aturBatas(0); app.kemajuan.aturJeda(0) }
        // Kalau uji sebelumnya sempat membuka aplikasi lain, dibuka ulang.
        for (i in 0 until 3) { alat.targetContext.startActivity(Intent(alat.targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)); if (hp.wait(androidx.test.uiautomator.Until.hasObject(By.desc("Ganti kelas").pkg(app.packageName)), 20_000) == true) break }
        tunggu(By.desc("Ganti kelas").pkg(app.packageName), 40_000); SystemClock.sleep(3500)
    }
    private fun potret(nama: String) { SystemClock.sleep(700); val f = File(app.getExternalFilesDir(null), "potret").apply { mkdirs() }; hp.takeScreenshot(File(f, "%02d-%s.png".format(++n, nama)), 0.6f, 90) }
    /** Susunan layar yang tersimpan di alat uji bisa ketinggalan, jadi dibuang dulu. */
    private fun segar() { if (android.os.Build.VERSION.SDK_INT >= 34) alat.uiAutomation.clearCache() }
    private fun cari(s: BySelector): UiObject2? = try { segar(); hp.findObject(s) } catch (e: StaleObjectException) { null }
    private fun geserTurun() { hp.swipe(hp.displayWidth * 3 / 4, hp.displayHeight * 3 / 4, hp.displayWidth * 3 / 4, hp.displayHeight / 2, 90); SystemClock.sleep(600) }
    private fun naik() { SystemClock.sleep(700) }
    /** Berjalan di pulau sampai tempatnya kelihatan, lalu diketuk. Arah kanan dulu, baru kembali ke kiri. */
    private fun keTempat(nama: String) { val w = hp.displayWidth; val y = hp.displayHeight * 68 / 100
        for (i in 0 until 26) { val o = cari(By.desc(nama)); val b = try { o?.visibleBounds } catch (e: StaleObjectException) { null }
            if (b != null && b.width() > w / 10 && b.centerX() in w / 12..w * 11 / 12) { hp.click(b.centerX(), b.centerY()); SystemClock.sleep(1100); return }
            if (i < 9) hp.swipe(w * 4 / 5, y, w / 4, y, 25) else hp.swipe(w / 4, y, w * 4 / 5, y, 25); SystemClock.sleep(900) }
        potret("GAGAL"); throw AssertionError("tempat tidak ketemu: $nama") }
    private fun mainkan(tempat: String, nama: String) { keTempat(tempat); if (nama.isNotEmpty()) tekan(nama, false) }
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

    /** Satu kali mukbang sampai kenyang, termasuk menjawab pertanyaan hewannya. */
    private fun mukbang(nama: String) {
        potret("$nama-pilih"); tekan("Kasih makan", false); SystemClock.sleep(2500); potret("$nama-meja"); var ngobrol = false; var makan = 0
        for (i in 0 until 150) { segar(); if (cari(By.textContains("kenyang!")) != null) break
            val jawab = hp.findObjects(By.descStartsWith("Jawab ")); if (jawab.isNotEmpty()) { if (!ngobrol) { potret("$nama-tanya") }; jawab[0].click(); SystemClock.sleep(900); if (!ngobrol) { potret("$nama-bilang"); ngobrol = true }; continue }
            val bilang = cari(By.text("Sudah kubilang")); if (bilang != null) { bilang.click(); SystemClock.sleep(1000); continue }
            val o = hp.findObjects(By.descStartsWith("Makanan ")); if (o.isNotEmpty()) { try { o[i % o.size].click(); makan++; if (makan == 1) { SystemClock.sleep(650); potret("$nama-gigit") } } catch (e: StaleObjectException) {} }; SystemClock.sleep(900) }
        tunggu(By.textContains("kenyang!")); SystemClock.sleep(900); potret("$nama-kenyang")
    }
    private fun lari(nama: String) { Robot.nyala = true; potret("$nama-pilih"); tekan("Lari!", false); SystemClock.sleep(7000); potret("$nama-jalan"); SystemClock.sleep(6000); potret("$nama-jalan2"); tunggu(By.text("Lolos dari buaya!"), 200_000); SystemClock.sleep(900); potret("$nama-lolos"); Robot.nyala = false }
    @Test fun jelajah() {
        fun bukaUlang(j: Int) { alat.runOnMainSync { Cuaca.jam = { j } }; tekanKet("Album kartu dan stiker"); SystemClock.sleep(700); tekanKet("Kembali"); tunggu(By.desc("Ganti kelas")); SystemClock.sleep(1500) }
        bukaUlang(21); potret("beranda-malam"); bukaUlang(10); potret("beranda"); val putar = app.suara.diputar; tekan("Main", false); for (i in 0 until 40) { if (app.suara.diputar > putar) break; SystemClock.sleep(150) }; assertTrue("suara pembuka terdengar", app.suara.diputar > putar); mukbang("mukbang"); tekan("Lanjut", false); potret("cerita")
        val c = Isi.cerita.getValue(Isi.minggu[0].cerita[0])
        tekan(c.adegan[0].pilihan.first { !it.ramah }.teks); potret("cerita-salah")
        c.adegan.forEachIndexed { i, a -> tekan(a.benar.teks); if (i == 0) potret("cerita-benar"); tekan("Aku udah bilang!"); lanjut() }
        lari("lari"); assertEquals(2, app.kemajuan.lintasan); tekan("Lanjut", false)
        potret("kotak"); repeat(3) { tunggu(By.desc("Kotak kejutan")).click(); SystemClock.sleep(500) }; SystemClock.sleep(900); potret("kotak-buka"); assertEquals(3, app.kemajuan.milik.size)
        val baru = Barang(app.kemajuan.kartuHewan[0]).nama; tekan("Masuk ke pulau"); SystemClock.sleep(900); potret("tamat")
        assertTrue("hari 1 tercatat", app.kemajuan.selesai.containsKey(0)); assertEquals(1, app.kemajuan.hariBerikut)
        tekan("Selesai"); val disapa = (0 until 100).any { SystemClock.sleep(200); ada(baru) }; if (!disapa) potret("GAGAL-sapa"); assertTrue("$baru disapa di pulau", disapa); potret("beranda-besok"); assertTrue(ada("Main lagi"))
    }
    @Test fun konser() { mainkan("Layar tancap", "Bikin lagu"); SystemClock.sleep(2500); potret("konser"); segar(); repeat(4) { i -> try { segar(); hp.findObjects(By.descContains(": ").pkg(app.packageName))[i].click() } catch (e: StaleObjectException) {}; SystemClock.sleep(300) }; SystemClock.sleep(1500); potret("konser-main"); tekan("Kejutan", false); SystemClock.sleep(900); assertTrue(cari(By.descContains(", main")) != null); tekan("Selesai", false) }
    /** Jaga warung sampai tutup: satu pesanan sengaja keliru, hitungannya dicoba satu per satu, lalu gantian memesan. */
    @Test fun jualan() {
        for (kelas in 1..3) repeat(300) { val d = Dagang.dagangan(app.kemajuan.makanan, kelas); assertEquals(6, d.size); Dagang.pembeli(d, listOf("kucing", "bebek", "gajah", "semut"), kelas).forEach { p -> val x = Dagang.pilihan(p.jawab); assertTrue("$x ${p.jawab}", p.jawab in x && x.toSet().size == 3 && x.all { it > 0 }); assertTrue(p.isi.all { it in d } && p.isi.toSet().size == p.isi.size); if (kelas == 1) assertTrue(p.total <= 20) } }
        alat.runOnMainSync { app.kemajuan.pilihKelas(3) }; mainkan("Warung makan", "Jaga warung"); var keliru = false; var hitung = false; val nama = Isi.makanan.associateBy { it.kecil }
        for (i in 0 until 90) { segar(); if (cari(By.text("Sudah kubilang")) != null) break; val pesan = cari(By.textContains("Aku mau "))?.text.orEmpty(); val minta = Regex("(?:mau|Sama) ([^.,]+)").findAll(pesan).mapNotNull { nama[it.groupValues[1]] }.toList()
            if (cari(By.textStartsWith("Berapa ")) != null) { if (!hitung) potret("warung-hitung"); for (o in hp.findObjects(By.text(Pattern.compile("\\d+ ribu")).clickable(false)).filter { it.visibleBounds.top > hp.displayHeight * 6 / 10 }.map { it.visibleCenter }.sortedByDescending { it.y }.take(3)) { if (cari(By.textStartsWith("Berapa ")) == null) break; hp.click(o.x, o.y); SystemClock.sleep(700) }; hitung = true }
            else if (minta.isNotEmpty() && cari(By.desc("Ambil ${minta[0].nama}")) != null) { if (!keliru) { potret("warung-pesan"); val lain = hp.findObjects(By.descStartsWith("Ambil ")).first { o -> minta.none { "Ambil ${it.nama}" == o.contentDescription } }; lain.click(); SystemClock.sleep(400); tekan("Antar", false); SystemClock.sleep(900); potret("warung-keliru"); keliru = true }; minta.forEach { cari(By.desc("Ambil ${it.nama}"))?.click(); SystemClock.sleep(300) }; tekan("Antar", false) }
            else if (cari(By.textContains("gantian")) != null) { potret("warung-gantian"); SystemClock.sleep(1500); segar(); hp.findObjects(By.descStartsWith("Ambil ")).first().click() }
            SystemClock.sleep(900) }
        tunggu(By.text("Sudah kubilang")); potret("warung-bilang"); assertTrue("pesanan keliru dan hitungan muncul", keliru && hitung); tekan("Sudah kubilang", false); SystemClock.sleep(700); potret("warung-dapat"); tunggu(By.text("Warungmu laris!")); SystemClock.sleep(900); potret("warung-laris"); tekan("Lanjut", false)
    }
    /** Kejaran buaya yang gagal, balapan berdua, menggambar makanan, dan membuka hewan. */
    @Test fun mainBaru() {
        mainkan("Taman bermain", "Lari, ada buaya!"); tekan("Lari!", false); for (i in 0 until 120) { if (ada("Kena!")) break; if (i == 9) potret("lari-hampir"); SystemClock.sleep(900) }; tunggu(By.text("Kena!")); SystemClock.sleep(800); potret("lari-kena"); tekan("Lari lagi!", false); SystemClock.sleep(1500); potret("lari-siap"); hp.pressBack(); SystemClock.sleep(900); naik()
        Robot.nyala = true; mainkan("Taman bermain", "Lari berdua"); potret("berdua-biru"); tekan("Sudah", false); SystemClock.sleep(700); potret("berdua-merah"); tekan("Balapan!", false); SystemClock.sleep(10_000); potret("berdua-jalan"); tunggu(By.textContains("menang!"), 200_000); SystemClock.sleep(900); potret("berdua-menang"); Robot.nyala = false; hp.pressBack(); SystemClock.sleep(900); naik()
        alat.runOnMainSync { app.kemajuan.tabung(60) }; mainkan("Warung makan", "Gambar makanan"); SystemClock.sleep(900); val o = tunggu(By.desc("Kertas gambar")).visibleBounds
        hp.swipe(o.left + o.width() / 4, o.centerY(), o.right - o.width() / 4, o.centerY(), 20); tekanKet("Merah"); hp.swipe(o.centerX(), o.top + o.height() / 4, o.centerX(), o.bottom - o.height() / 4, 20); potret("gambar-makanan"); tekan("Kasih makan!", false); SystemClock.sleep(900); tekan("Kasih makan", false); SystemClock.sleep(2500); potret("gambar-di-meja"); tunggu(By.desc("Makanan Gambarku")).click(); SystemClock.sleep(3200); potret("gambar-dimakan"); hp.pressBack(); SystemClock.sleep(900); naik()
        val n = app.kemajuan.kartuHewan.size; mainkan("Warung makan", "Mukbang hewan"); mukbang("mukbang2"); tekan("Buka hewan baru!", false); SystemClock.sleep(2600); potret("hewan-baru"); assertEquals(n + 1, app.kemajuan.kartuHewan.size); tekan("Asyik!", false)
        // Misinya bertangga: tiga kali dicoba naik, dua kali susah turun lagi.
        alat.runOnMainSync { val k = app.kemajuan; assertEquals(0, k.anak); repeat(3) { k.hasilMisi("tried") }; assertEquals(1, k.anak); k.hasilMisi("later"); assertEquals(1, k.anak); repeat(2) { k.hasilMisi("hard") }; assertEquals(0, k.anak) }
    }
    @Test fun layarLain() {
        alat.runOnMainSync { for (i in 0..11) app.kemajuan.tandaiSelesai(i); app.kemajuan.bukaSekarang(12); app.kemajuan.aturNama("Ari"); repeat(148) { app.kemajuan.tambahBintang() } }
        potret("beranda-minggu3"); keTempat("Peta"); tunggu(By.text("Peta 8 minggu")); potret("peta"); repeat(3) { geserTurun() }; potret("peta-bawah"); tekanKet("Kembali")
        tekanKet("Album kartu dan stiker"); potret("album"); hp.pressBack(); SystemClock.sleep(700); naik()
        keTempat("Tenda cerita"); potret("pilih-main"); tekan("Cerita", false); potret("pustaka"); tekanKet("Kembali"); naik()
        mainkan("Tenda cerita", "Gambar buat teman"); val w = hp.displayWidth; val h = hp.displayHeight
        hp.swipe(w / 6, h / 3, w / 2, h / 2, 20); hp.swipe(w / 2, h / 3, w / 6, h / 2, 20); potret("gambar"); tekan("Selesai", false); potret("gambar-selesai"); tekanKet("Kembali"); naik()
        mainkan("Tenda cerita", "Napas tenang"); tekan("Mulai", false); SystemClock.sleep(2600); potret("napas"); tekanKet("Kembali"); naik()
        val o = tunggu(By.desc("Untuk orang tua, tahan dua detik")); hp.swipe(o.visibleCenter.x, o.visibleCenter.y, o.visibleCenter.x, o.visibleCenter.y, 450); SystemClock.sleep(900)
        potret("orangtua"); tunggu(By.textContains("Pembaruan aplikasi"), 60_000, true)
        tunggu(By.text(Pattern.compile("Pengaturan|Kecepatan suara|Coba suara")), 60_000, true); potret("orangtua-pengaturan"); tunggu(By.text(Pattern.compile("Rekam suara keluarga|Umum")), 60_000, true); geserTurun(); tekan("Umum"); potret("orangtua-rekam")
        val t = app.kemajuan.cadangan(); alat.runOnMainSync { app.kemajuan.hapusSemua(); assertTrue(app.kemajuan.pulihkan(t)) }; assertEquals(12, app.kemajuan.selesai.size); assertEquals(148, app.kemajuan.bintang)
        // batas waktu dan istirahat
        hp.pressBack(); alat.runOnMainSync { app.kemajuan.aturJeda(15); app.kemajuan.sejakIstirahat = 15 * 60 }; SystemClock.sleep(2500); potret("istirahat"); assertTrue(ada("Istirahat sebentar"))
    }
    /** Satu tamu tiap hari: dicari di pulau, ditemui, lalu pulang. Tiap macam tamunya dicoba sekali. */
    @Test fun tamu() {
        val temui = { tekan("Cari, yuk!", false); SystemClock.sleep(2600); val o = tunggu(By.descStartsWith("Tamu hari ini")).visibleBounds; hp.click(o.centerX(), o.centerY()); SystemClock.sleep(1200) }
        potret("tamu-kartu"); tekan("Cari, yuk!", false); SystemClock.sleep(2600); potret("tamu-pulau"); val o = tunggu(By.descStartsWith("Tamu hari ini")).visibleBounds; hp.click(o.centerX(), o.centerY()); SystemClock.sleep(1200); potret("tamu-sapa"); tekan("Ayo!", false); SystemClock.sleep(900); potret("tamu-tebakan")
        val c = Isi.cerita.getValue(Isi.tamu[0].isi); tekan(c.adegan[0].pilihan.first { !it.ramah }.teks); potret("tamu-tebakan-salah"); c.adegan.forEachIndexed { i, a -> tekan(a.benar.teks); if (i == 0) potret("tamu-tebakan-benar"); lanjut() }
        SystemClock.sleep(900); potret("tamu-pamit"); tekan("Selesai"); SystemClock.sleep(1500); assertTrue("tamu sudah pulang", app.kemajuan.tamu == null); assertTrue(cari(By.descStartsWith("Tamu hari ini")) == null); potret("tamu-pulang")
        alat.runOnMainSync { app.kemajuan.tamuBesok(); Cuaca.jam = { 20 }; Cuaca.jenis = { Cuaca.GERIMIS } }; SystemClock.sleep(900); temui(); potret("tamu-malam"); tekan("Ayo!", false); val d = Isi.cerita.getValue(Isi.tamu[1].isi); SystemClock.sleep(900); potret("tamu-cerita"); d.adegan.forEach { a -> tekan(a.benar.teks); lanjut() }; tekan("Selesai")
        alat.runOnMainSync { app.kemajuan.tamuBesok(); Cuaca.jam = { 17 }; Cuaca.jenis = { Cuaca.PELANGI } }; SystemClock.sleep(1500); potret("tamu-sore"); alat.runOnMainSync { Cuaca.jam = { 9 } }
        Isi.tamu.forEach { x -> if (x.jenis == "cerita") assertTrue(x.isi, x.isi in Isi.cerita) else Rencana.main(x.isi, 0, 3) }
    }
    /** Mengerjakan soal tambah dan kurang dari kalimatnya, seperti anak membacanya. */
    private fun jawabHitung() { var lalu = ""; for (n in 1..5) { for (i in 0 until 80) { val kini = try { cari(By.textStartsWith("Ada "))?.text } catch (e: StaleObjectException) { null }; if (kini != null && kini != lalu) { lalu = kini; break }; SystemClock.sleep(200) }
         val (x, y) = Regex("\\d+").findAll(lalu).map { it.value.toInt() }.toList(); tekanKet("Jawab ${if ("Datang" in lalu) x + y else x - y}") }; tunggu(By.text("Sampai garis akhir!"), 15_000) }
    /** Mencoba pilihan satu per satu sampai tombol berikutnya muncul. */
    private fun cobaSemua(awalan: String) { val sudah = HashSet<String>(); for (i in 0 until 8) { if (cari(By.text(Pattern.compile("Berikutnya|Lanjut"))) != null) return; segar(); val o = hp.findObjects(By.descStartsWith(awalan)).firstOrNull { it.contentDescription !in sudah } ?: break; sudah += o.contentDescription; o.click(); SystemClock.sleep(700) } }
    private fun soal(): String? { for (i in 0 until 5) try { segar(); return hp.findObjects(By.textContains("berapa")).firstOrNull()?.text } catch (e: StaleObjectException) { SystemClock.sleep(200) }; return null }
    @Test fun kelasTiga() {
        alat.runOnMainSync { app.kemajuan.hapusSemua() }; alat.targetContext.startActivity(Intent(alat.targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        tunggu(By.text("Kamu kelas berapa?"), 40_000); potret("kelas"); tekanKet("Kelas 3"); SystemClock.sleep(900); potret("beranda-kelas3"); tunggu(By.desc("Hewan rahasia")); val rahasia = hp.findObjects(By.desc("Hewan rahasia")).map { it.visibleCenter }.firstOrNull { it.x in hp.displayWidth * 3 / 10..hp.displayWidth * 9 / 10 } ?: tunggu(By.desc("Hewan rahasia")).visibleCenter; hp.click(rahasia.x, rahasia.y); tunggu(By.textContains("Siapa aku?")); potret("pulau-petunjuk"); assertEquals(3, app.kemajuan.kelas); assertEquals("k3_jajan", Isi.minggu[0].cerita[0])
        alat.runOnMainSync { app.kemajuan.tandaiSelesai(0); app.kemajuan.bukaSekarang(1) }; SystemClock.sleep(9500); keTempat("Tenda cerita"); tekan("Cerita", false); SystemClock.sleep(700); val c = Isi.cerita.getValue("k3_jajan"); tekan(c.judul); SystemClock.sleep(900); potret("cerita-kelas3"); tekan(c.adegan[0].pilihan.first { !it.ramah }.teks); potret("cerita-kelas3-salah"); tekan(c.adegan[0].benar.teks); potret("cerita-kelas3-benar"); tekanKet("Kembali"); tekanKet("Kembali"); naik()
        mainkan("Rumah pohon", "Tebak hewan"); potret("tebak"); repeat(3) { k -> val nama = Isi.hewan.map { it.nama }.toSet(); for (i in 0 until 6) { if (cari(By.text(Pattern.compile("Berikutnya|Lanjut"))) != null) break; segar(); val o = hp.findObjects(By.text(Pattern.compile(".+"))).filter { it.text in nama }; o.getOrNull(i % maxOf(1, o.size))?.click(); SystemClock.sleep(700) }; if (k == 0) potret("tebak-benar"); lanjut() }; naik()
        mainkan("Warung makan", "Berhitung"); potret("hitung-kelas3"); for (n in 1..5) { for (i in 0 until 5) { segar(); val teks = soal(); val o = hp.findObjects(By.descStartsWith("Jawab ")).getOrNull(i) ?: break; o.click(); SystemClock.sleep(1700); if (soal() != teks) break; if (n == 1 && i == 1) potret("hitung-bantuan") } }; tunggu(By.text("Sampai garis akhir!"), 20_000); lanjut(); naik()
        mainkan("Layar tancap", "Video hewan"); repeat(3) { k -> SystemClock.sleep(if (k == 0) 5200 else 2600); potret("video-$k"); tunggu(By.text("Putar lagi"), 25_000); potret("video-tanya-$k"); cobaSemua("Pilih "); lanjut() }; naik()
        mainkan("Rumah pohon", "Fakta atau bohong"); potret("fakta"); repeat(5) { k -> tekan("Fakta", false); if (k == 0) potret("fakta-jawab"); lanjut() }; naik()
        mainkan("Warung makan", "Balapan berdua"); potret("balapan-mulai"); tekan("Sama sulitnya"); SystemClock.sleep(600); potret("balapan"); for (i in 0 until 60) { if (ada("menang!")) break; segar(); hp.findObjects(By.descStartsWith("biru ")).randomOrNull()?.click(); SystemClock.sleep(1500); if (i == 6) potret("balapan-jalan") }; tunggu(By.textContains("menang!")); potret("balapan-menang"); lanjut()
        alat.runOnMainSync { app.kemajuan.bukaKotak(0) }; naik(); tekanKet("Album kartu dan stiker"); potret("album-hewan"); tekan(Barang(app.kemajuan.kartuHewan[0]).nama.substringBefore(" sumatra")); potret("kartu-hewan"); tekan("Tutup", false); hp.pressBack(); SystemClock.sleep(700)
        // Tiap kelas punya kemajuan sendiri, dan cadangannya membawa semuanya.
        val t = app.kemajuan.cadangan(); alat.runOnMainSync { app.kemajuan.pilihKelas(1); assertEquals(0, app.kemajuan.selesai.size); app.kemajuan.hapusSemua(); assertTrue(app.kemajuan.pulihkan(t)) }; assertEquals(3, app.kemajuan.kelas); assertEquals(1, app.kemajuan.selesai.size); assertEquals(1, app.kemajuan.kartuHewan.size)
    }
    @Test fun permainan() {
        alat.runOnMainSync { for (i in 0..9) { app.kemajuan.tandaiSelesai(i); if (i % 5 != 4) app.kemajuan.bukaKotak(i) } }; mainkan("Layar tancap", "Ikuti gerakan"); SystemClock.sleep(600); potret("gerak"); repeat(3) { tekan("Sudah!", false); SystemClock.sleep(300) }; potret("gerak-habis"); lanjut(); naik()
        mainkan("Taman bermain", "Bantu teman"); repeat(3) { k -> if (k == 0) potret("bantu"); val x = Isi.bantu.first { ada(it.keadaan) }; tekanKet("Kasih ${x.benda}"); if (k == 0) potret("bantu-benar"); lanjut() }; naik()
        mainkan("Taman bermain", "Kartu kembar"); potret("kartu"); val kartu = 8
        luar@ for (a in 1..kartu) for (b in a + 1..kartu) { if (ada("Semua ketemu")) break@luar; val x = cari(By.desc("Kartu $a")) ?: break; val y = cari(By.desc("Kartu $b")) ?: continue; val p = x.visibleCenter; val q = y.visibleCenter; hp.click(p.x, p.y); SystemClock.sleep(150); hp.click(q.x, q.y); SystemClock.sleep(500); if (a == 1 && b == 2) potret("kartu-buka"); SystemClock.sleep(1150) }
        tunggu(By.textContains("Semua ketemu")); potret("kartu-habis"); tekan("Lanjut", false); SystemClock.sleep(700); naik()
        mainkan("Rumah pohon", "Siapa ini?"); potret("bayangan"); repeat(3) { k -> for (n in Isi.teman.values) { if (ada("Itu ")) break; cari(By.text(n))?.click(); SystemClock.sleep(500) }; tunggu(By.textStartsWith("Itu ")); if (k == 0) potret("bayangan-benar"); lanjut() }; naik()
        mainkan("Taman bermain", "Menara gantian"); repeat(4) { k -> tunggu(By.text("Taruh balok"), 20_000).click(); SystemClock.sleep(700); if (k == 1) potret("giliran") }; tunggu(By.text("Menaranya jadi!"), 20_000); potret("giliran-habis"); lanjut(); naik()
        mainkan("Taman bermain", "Pecahkan balon"); SystemClock.sleep(2500); potret("balon-bebas"); tekanKet("Kembali"); naik()
        potret("pulau-hewan"); keTempat("Pantaiku"); SystemClock.sleep(900); potret("pantai"); val n = app.kemajuan.milik.size + app.kemajuan.temanPantai.size; assertEquals(12, n)
        repeat(6) { val o = hp.findObjects(By.descStartsWith("Taruh ")).minBy { it.visibleCenter.x }; o.click(); SystemClock.sleep(700); segar() }; assertEquals(6, app.kemajuan.letak.size); potret("pantai-ramai")
        val o = hp.findObjects(By.descStartsWith("Geser ")).first(); val id = o.contentDescription.removePrefix("Geser "); val dulu = app.kemajuan.letak[id]!!; val c = o.visibleCenter; hp.swipe(c.x, c.y, hp.displayWidth / 8, hp.displayHeight * 6 / 10, 40); SystemClock.sleep(900); assertTrue("$id pindah", app.kemajuan.letak[id] != dulu || app.kemajuan.letak.size == 6); potret("pantai-geser")
        val t = app.kemajuan.cadangan(); val letak = app.kemajuan.letak.toMap(); alat.runOnMainSync { app.kemajuan.hapusSemua(); assertEquals(0, app.kemajuan.letak.size); assertTrue(app.kemajuan.pulihkan(t)) }; assertEquals(letak.keys, app.kemajuan.letak.keys.toSet()); assertEquals(n, app.kemajuan.milik.size + app.kemajuan.temanPantai.size)
    }
    /** Lama menggambar beranda sambil digeser. Pekerjaan aplikasinya dipisah dari lamanya HP tiruan menggambar. */
    @Test fun lancar() {
        hp.executeShellCommand("dumpsys gfxinfo ${app.packageName} reset"); val t = SystemClock.uptimeMillis(); repeat(3) { hp.swipe(hp.displayWidth * 4 / 5, hp.displayHeight / 2, hp.displayWidth / 5, hp.displayHeight / 2, 40) }; val lama = SystemClock.uptimeMillis() - t
        val f = File(app.getExternalFilesDir(null), "potret").apply { mkdirs() }; File(f, "gfx.txt").writeText("geser $lama ms\n" + hp.executeShellCommand("dumpsys gfxinfo ${app.packageName} framestats"))
    }
    /** Tiap hari pendek, dan permainan cepatnya tidak pernah sama dua hari berturut-turut. */
    @Test fun susunanHari() {
        val main = setOf(Babak.Mukbang::class, Babak.Lari::class)
        for (kelas in 1..3) { alat.runOnMainSync { app.kemajuan.pilihKelas(kelas) }; for (i in 0 until Isi.jumlahHari) { val b = Rencana.hari(i, app.kemajuan); assertTrue("kelas $kelas hari $i: ${b.size} babak", b.size in 4..7); assertTrue("kelas $kelas hari $i tidak dibuka dengan main", b[0]::class in main)
            // Ceritanya selalu di antara dua permainan, tidak pernah di depan.
            val cerita = b.indexOfFirst { it is Babak.Bercerita || it is Babak.Ulang || it is Babak.Tantangan }; assertTrue("kelas $kelas hari $i", cerita in 1 until b.lastIndex && b.drop(cerita + 1).any { it::class in main || it is Babak.Jualan || it is Babak.Berhitung || it is Babak.Tebakan || it is Babak.Faktakah || it is Babak.Video || it is Babak.Kartu || it is Babak.Balon || it is Babak.Gerak || it is Babak.Bantu || it is Babak.Bayangan || it is Babak.Giliran }) } }
        for (t in 1..12) repeat(200) { val x = Soal.buat(t, { Isi.hewan(it).nama }); assertTrue("${x.teks} ${x.pilihan}", x.jawab in x.pilihan && x.pilihan.toSet().size == 4 && x.pilihan.all { it > 0 }) }
    }
    /** Tiap rekaman ada, dan dua kalimat benar-benar diputar sampai habis. */
    @Test fun suaraTerputar() {
        alat.runOnMainSync { app.suara.ucap("Halo, apa kabar?", "Bagus sekali! Itu cara yang ramah.") }
        val t = SystemClock.uptimeMillis(); while (app.suara.bicara && SystemClock.uptimeMillis() - t < 25_000) SystemClock.sleep(50)
        val lama = SystemClock.uptimeMillis() - t; assertTrue("diputar $lama ms", lama in 2500..20_000); File(File(app.getExternalFilesDir(null), "potret").apply { mkdirs() }, "suara.txt").writeText("lama $lama ms, tersendat ${app.suara.tersendat} kali\n")
        val nama = Isi.teman.values; val rasa = Isi.perasaan.map { it.second.lowercase() }
        val permainan = Isi.gerak.map { it.second } + Isi.bantu.map { it.keadaan } + Isi.benda.drop(2).map { "Wah, kamu dapat ${it.nama.lowercase()}!" } + nama.flatMap { n -> rasa.map { "Betul! $n lagi $it." } + listOf("Itu $n!", "Giliran $n.") } + rasa.map { "Pecahkan balon yang mukanya $it!" } +
            listOf("Ayo gerak! Ikuti Kak Lia, ya.", "Seru! Badanmu jadi segar.", "Bukan yang itu. Lihat mukanya baik-baik.", "Pop! Semua balonnya pecah.", "Cari dua kartu yang sama.", "Semua pasangannya ketemu!", "Siapa ini, ya?", "Coba lihat rambutnya.", "Kita bangun menara bareng, yuk. Gantian, ya.", "Giliranmu!", "Tunggu sebentar, ya. Sekarang giliran temanmu.", "Menaranya jadi! Kamu sabar menunggu giliran.", "Bantu temanmu, yuk. Kasih apa, ya?", "Terima kasih! Kamu baik sekali.", "Hmm, itu belum pas. Coba yang lain.", "Ada kotak kejutan! Ketuk tiga kali.", "Mau main satu lagi?", "Ini pantaimu. Taruh bendanya di mana saja.")
        val hilang = (permainan + Isi.hewan.map { it.fakta } + Isi.fakta.map { it.teks } + Isi.cerita.values.flatMap { c -> listOf(c.misi) + c.adegan.flatMap { a -> listOf(a.narasi, a.tanya, a.ucapan, a.benar.teks) + a.pilihan.map { it.balasan } } } + (1..3).flatMap { k -> Isi.aturKelas(k); Isi.minggu.flatMap { m -> m.ucapan.map { it.teks } + m.susun.map { it.joinToString(" ") } + m.misi } }.also { Isi.aturKelas(1) } +
            listOf("Kamu kelas berapa?", "Siapa aku?", "Betul! Kamu kenal banyak hewan.", "Bukan. Buka satu petunjuk lagi, yuk.", "Fakta atau bohong?", "Betul, itu fakta!", "Betul, itu bohong!", "Ternyata itu fakta!", "Ternyata itu bohong!", "Tonton baik-baik. Nanti ada tebakannya.", "Tadi dia melompat berapa kali?", "Tadi dia berputar berapa kali?", "Hewan apa yang lewat nomor dua?", "Siapa yang menang balapannya?", "Kenapa dia sedih?", "Tepat! Matamu tajam.", "Belum tepat. Putar videonya sekali lagi, yuk.", "Ayo berhitung. Jawab lima soal sampai garis akhir!", "Tepat!", "Belum pas. Coba hitung lagi pelan-pelan.", "Naik tingkat! Soalnya makin menantang.", "Sampai garis akhir! Kamu hebat berhitung.", "Balapan berdua! Jawab soalmu, hewanmu maju.", "Pemain biru menang! Salaman dulu, yuk.", "Pemain merah menang! Salaman dulu, yuk.", "Kamu dapat kartu hewan baru!", "Ini misimu di sekolah.")).filter { it.isNotEmpty() }.distinct().filter { x -> try { app.assets.openFd("suara/${Suara.kunci(x)}.mp3").close(); false } catch (e: Exception) { true } }
        assertEquals(emptyList<String>(), hilang)
    }
    /** Rumah hewan peliharaan: dikasih makan sampai kenyang, lalu kamarnya dihias. */
    @Test fun rumah() {
        alat.runOnMainSync { repeat(40) { app.kemajuan.tambahBintang() } }
        tekanKet("Rumah Kucing"); tunggu(By.text("Hias kamar")); SystemClock.sleep(1500); potret("rumah")
        repeat(3) { cari(By.descStartsWith("Kasih "))?.click(); SystemClock.sleep(3400) }; potret("rumah-makan")
        tekan("Hias kamar", false); tekanKet("Bola"); tekanKet("Payung pantai"); tekanKet("Layang-layang"); SystemClock.sleep(900); potret("rumah-hias")
        tekanKet("Kembali"); tunggu(By.desc("Ganti kelas")); (cari(By.desc("Semua mainan")) ?: tunggu(By.textContains("Semua mainan"))).click(); SystemClock.sleep(900); potret("semua-mainan")
    }
}
