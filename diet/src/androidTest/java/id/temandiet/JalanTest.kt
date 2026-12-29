package id.temandiet

import android.content.Intent
import android.graphics.Bitmap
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
    private fun siap(waktu: LocalDateTime, tema: String = "gelap", atur: () -> Unit = {}) { if (app.milik == null) alat.runOnMainSync { app.pakai(Program.buka(app, KODE)!!) }; jam = { waktu }; alat.runOnMainSync { c.hapusSemua(); c.aturTema(tema); atur() }; buka(waktu) }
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
    private fun isi(label: String, t: String) { sentuh(By.desc(label)); hp.executeShellCommand("input keyevent KEYCODE_MOVE_END" + " KEYCODE_DEL".repeat(12) + " KEYCODE_FORWARD_DEL".repeat(12)); hp.executeShellCommand("input text $t"); SystemClock.sleep(900) }
    /** Papan ketik ditutup kalau memang lagi terbuka, supaya halamannya tidak ikut mundur. */
    private fun tutupKetik() { if ("mInputShown=true" in hp.executeShellCommand("dumpsys input_method")) { hp.pressBack(); SystemClock.sleep(900) } }
    private fun ada(t: String) = cari(By.textContains(t)) != null
    private fun ket(t: String, geser: Boolean = true) = sentuh(By.descContains(t), geser)
    private fun naik() { repeat(8) { hp.swipe(hp.displayWidth / 2, hp.displayHeight / 3, hp.displayWidth / 2, hp.displayHeight * 9 / 10, 12) }; SystemClock.sleep(600) }
    private fun kembali() { hp.pressBack(); SystemClock.sleep(900) }

    /** HP baru tanpa kode: profil dulu, lalu menunya dari berkas yang diketuk di aplikasi pesan. Kode baru dimasukkan belakangan, dan catatannya tetap ada. */
    @Test fun a_tanpaKode() {
        buka(SELASA); potret("buka-pertama"); assertTrue("masih kosong", app.milik == null)
        tekan("Isi profil", false); SystemClock.sleep(700); isi("Tinggi (cm)", "158"); isi("Berat (kg)", "61"); isi("Umur", "27"); isi("Target (kg)", "55"); tutupKetik(); tekan("Perempuan"); SystemClock.sleep(700); potret("isi-profil"); tekan("Udang"); tekan("Udang"); turun(); turun(); potret("isi-profil-bawah"); tekan("Simpan")
        tunggu(By.text("Tinggal menunya"), false); potret("tunggu-menu"); bukaBerkas("bukan-menu.txt", "halo"); tunggu(By.textContains("bukan menu dari Rantang"), false); potret("berkas-salah")
        val asal = Program.isi(app.assets.open("program.kunci").use { it.readBytes() }, Program.turunkan(KODE, app.assets.open("program.kunci").use { it.readBytes() })); bukaBerkas("menu-rantang.txt", BerkasMenu.buat(asal))
        tunggu(By.desc("Rincian dan resep"), false); potret("tanpa-kode-hari"); val m = app.milik!!; assertTrue(m.program.tanpaKode); assertTrue("tab latihan nggak ada", cari(By.text("Latihan")) == null); assertEquals(jatah(Badan(158.0, 61.0, 27, false), 55.0).kkal, m.hitung.fase.kkal)
        ket("Rincian dan resep", false); SystemClock.sleep(800); potret("tanpa-kode-takaran"); kembali(); tab("Dapur"); potret("tanpa-kode-menu"); tekan("Belanja", false); SystemClock.sleep(700); potret("tanpa-kode-belanja"); tab("Progres"); SystemClock.sleep(900); potret("tanpa-kode-progres"); alat.runOnMainSync { c.catatBerat("60,4") }
        ket("Lainnya", false); SystemClock.sleep(700); potret("tanpa-kode-lainnya"); assertTrue("jadwal nggak ada", !ada("Jadwal harian")); tekan("Berkas menu"); potret("berkas-menu"); tekan("Aku punya kode program", false); SystemClock.sleep(700); potret("kode")
        isi("Kode program", "SALAH-1234"); tekan("Buka program", false); tunggu(By.textContains("nggak cocok"), false); potret("kode-salah"); isi("Kode program", "uji-coba"); tekan("Buka program", false)
        tunggu(By.desc("Rincian dan resep"), false); assertTrue(!app.milik!!.program.tanpaKode); assertEquals("catatannya tetap ada", 60.4, c.beratKini, .001); assertEquals(158.0, c.profilKini.badan.tinggi, .001); potret("terang-hari")
    }
    /** Seperti berkas yang diketuk di aplikasi pesan. */
    private fun bukaBerkas(nama: String, isi: String) { val f = File(File(app.cacheDir, "kirim").apply { mkdirs() }, nama); f.writeText(isi)
        app.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(androidx.core.content.FileProvider.getUriForFile(app, app.packageName + ".berkas", f), "text/plain").setPackage(app.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)); SystemClock.sleep(2500) }
    @Test fun b_hariIni() {
        val pagi = LocalDateTime.of(2027, 1, 5, 6, 0); siap(pagi); val h = app.milik!!.hitung; val f = h.fase; val log = { c.log(hariIni()) }; val harian = Harian(h); fun kini() = Harian.sekarang(harian.tugas(), jam().toLocalTime().let { it.hour + it.minute / 60f })!!
        // Pagi: timbang dulu, lalu sarapan. Sesudah dicentang, tugas berikutnya naik sendiri.
        assertEquals(Jenis.TIMBANG, kini().jenis); potret("hari-timbang"); tekan("Lewati hari ini", false); SystemClock.sleep(900); assertEquals(Jenis.MAKAN, kini().jenis); potret("hari-sarapan"); val menu = h.menuHariIni; tekan("Sudah dimakan", false); assertEquals(setOf(0), log().makan); SystemClock.sleep(2500); tunggu(By.text(ribuan(f.kkal - menu.makan[0].kkal)), false); potret("hari-berikutnya")
        // Siang: tukar menu dan rincian.
        buka(SELASA); assertEquals(2, kini().ke)
        potret("hari-siang"); ket("Tukar menu", false); tunggu(By.text("Tukar dengan"), false); potret("tukar"); val baru = h.adaptif.pilihan(hariIni(), 2).first().second.nama; tekan(baru, false); SystemClock.sleep(800); assertEquals(baru, h.menuHariIni.makan[2].nama)
        ket("Rincian dan resep", false); SystemClock.sleep(800); potret("rincian"); kembali(); turun(); potret("hari-daftar"); ket("Air: 0", true); val gelas = log().air; assertTrue("air $gelas", gelas > 0); ket("Tambah segelas"); assertEquals(minOf(gelas + 1, Catatan.AIR_MAKS), log().air); naik(); ket("Centang ${h.menuHariIni.makan[1].nama}"); assertTrue(1 in log().makan)
        // Belanja dan isi plastik bisa ditandai beres langsung dari daftar, dan dibatalkan lagi.
        val beres = { j: Jenis -> harian.tugas().first { it.jenis == j }.selesai }; for ((nama, j) in listOf("Belanja" to Jenis.BELANJA, "Isi plastik lauk" to Jenis.SIAPKAN)) { ket("Centang $nama"); assertTrue("$nama dicentang", beres(j)); if (j == Jenis.BELANJA) potret("hari-belanja-beres"); ket("Centang $nama"); assertTrue("$nama dibatalkan", !beres(j)) }
        // Snack: pilihan dari stok rumah ada di lembar tukar, dan memilihnya menandai barangnya ada.
        for (j in 13..18) { buka(LocalDateTime.of(2027, 1, 5, j, 30)); val x = kini(); if (x.jenis != Jenis.MAKAN || !h.menuHariIni.makan[x.ke].jenis.startsWith("snack")) continue
            val st = h.adaptif.pilihanStok(hariIni(), x.ke); if (st.isEmpty()) break; ket("Tukar menu", false); tunggu(By.text("Tukar dengan"), false); repeat(2) { turun() }; potret("tukar-stok"); val s = st.first(); tekan(s.makan.nama); SystemClock.sleep(900)
            assertEquals(s.makan.nama, h.menuHariIni.makan[x.ke].nama); s.perlu.forEach { assertTrue("$it ditandai ada", h.adaptif.ada(it)) }; potret("tukar-stok-jadi"); break }
        // Malam: masak lewat panduan, baru tombolnya berubah jadi sudah dimakan.
        buka(LocalDateTime.of(2027, 1, 5, 19, 0)); val malam = kini(); assertTrue("malam ${malam.judul}", malam.masak); potret("hari-masak"); tekan("Masak, ${malam.menit} menit", false); SystemClock.sleep(900); repeat(12) { cari(By.text("Langkah berikutnya"))?.click(); SystemClock.sleep(500) }; tekan("Selesai", false); SystemClock.sleep(900); potret("hari-matang"); tekan("Sudah dimakan", false); assertTrue(malam.ke in log().makan)
        // Pengingat: izinnya sudah ada, alarmnya terpasang, dan tombol di pemberitahuannya langsung mencentang.
        hp.executeShellCommand("pm grant ${app.packageName} android.permission.POST_NOTIFICATIONS"); buka(LocalDateTime.of(2027, 1, 5, 21, 0)); val m = harian.tugas().firstOrNull { it.jenis == Jenis.MALAM }
        if (m != null) { tunggu(By.text(m.judul), false); potret("hari-malam"); tekan("Ingatkan aku tiap malam", false); assertTrue("malam" in Pengingat.pilihan); val (kapan, x) = Pengingat.berikut(h, jam().minusHours(3))!!; assertEquals(Jenis.MALAM, x.jenis); assertEquals(m.jam.toInt(), kapan.hour)
            alat.runOnMainSync { Pengingat.tampil(app, m) }; hp.openNotification(); SystemClock.sleep(1500); potret("pemberitahuan"); assertTrue("pemberitahuan tampil", ada(m.judul)); (cari(By.text("Sudah")) ?: cari(By.text("SUDAH")))?.click(); SystemClock.sleep(1500); hp.pressBack(); SystemClock.sleep(600); assertTrue("dicentang dari pemberitahuan", harian.tugas().first { it.jenis == Jenis.MALAM }.selesai) }
        alat.runOnMainSync { h.menuHariIni.makan.forEachIndexed { i, x -> c.centangMakan(i, true, x) }; c.aturGerak(true); c.aturAir(10) }; buka(LocalDateTime.of(2027, 1, 5, 22, 0)); potret("hari-habis"); alat.runOnMainSync { Pengingat.atur(app, "malam", false) }
        siap(LocalDateTime.of(2026, 12, 20, 18, 0)); val awal = kini(); potret("malam-sebelum-mulai"); assertTrue("sebelum mulai ${awal.jenis}", awal.jenis in listOf(Jenis.BEKAL, Jenis.BELANJA, Jenis.SIAPKAN, Jenis.MALAM))
    }
    @Test fun c_dapur() {
        siap(SELASA); val m = app.milik!!; val a = m.hitung.adaptif; tab("Dapur"); potret("menu"); tekan(m.hitung.menuHariIni.makan.last().nama); SystemClock.sleep(700); potret("menu-buka"); tekan("Lihat resep", false); SystemClock.sleep(900); potret("resep-bahan"); tekan("Mulai masak"); potret("masak"); tekan("Langkah berikutnya", false); potret("masak-dua"); ket("Tutup", false); kembali()
        // Stok rumah diganti langsung dari menu: sekali ketuk jadi penggantinya, sekali lagi balik persis.
        naik(); alat.runOnMainSync { a.stokRumah.forEach { a.aturStok(it, true) } }; val hariStok = (0L..6L).map { hariIni().plusDays(it) }.maxBy { d -> a.menu(d).makan.indices.sumOf { a.stokMakan(d, it).size } }
        val tglStok = "${hariStok.hari} ${hariStok.dayOfMonth} ${hariStok.bulan}"; val yHari = tunggu(By.desc("Selasa 5 Jan"), false).visibleCenter.y; for (k in 0 until 4) { if (cari(By.desc(tglStok)) != null) break; hp.swipe(hp.displayWidth * 3 / 4, yHari, hp.displayWidth / 3, yHari, 60); SystemClock.sleep(900) }
        ket(tglStok, false); SystemClock.sleep(900); turun(); potret("menu-stok"); val kali = a.menu(hariStok).makan.indices.first { a.stokMakan(hariStok, it).isNotEmpty() }
        for (s in a.stokMakan(hariStok, kali)) { val asal = a.menu(hariStok).makan[kali]; ket(if (s.mengganti) "Ganti ${s.nama}" else "${s.nama} habis"); SystemClock.sleep(900); assertTrue("${s.nama} habis", !a.ada(s.nama)); potret("menu-stok-ganti"); assertTrue(s.nama in a.stokHabis)
            Regex("menunya jadi (.*)\\.$").find(s.ket)?.let { assertEquals(it.groupValues[1], a.menu(hariStok).makan[kali].nama.replaceFirstChar { x -> x.lowercase() }) }; ket("${s.nama} sudah ada"); SystemClock.sleep(900); assertEquals(asal, a.menu(hariStok).makan[kali]) }
        val hilang = a.stokMakan(hariStok, kali).last().nama; ket(if (a.stokMakan(hariStok, kali).last().mengganti) "Ganti $hilang" else "$hilang habis"); tekan("Belanja", false); SystemClock.sleep(700); tunggu(By.text("Habis di rumah")); turun(); potret("belanja-habis"); ket("$hilang sudah ada"); assertTrue(a.ada(hilang)); naik(); tekan("Menu", false); SystemClock.sleep(700)
        tekan("Resep", false); SystemClock.sleep(700); potret("resep"); tekan("Udang", false); potret("resep-udang")
        // Satu resep lengkap dari atas sampai bawah, lalu langkah cek rasanya.
        tekan("Semua", false); tekan("Ayam rica oven"); tunggu(By.text("Mulai masak")); potret("rinci-1"); repeat(4) { turun(); turun(); potret("rinci-${it + 2}") }; naik(); tekan("Mulai masak"); repeat(6) { tekan("Langkah berikutnya", false) }; potret("rinci-cicip"); ket("Tutup", false); kembali(); naik(); tekan("Udang", false)
        // Tiap minuman dan sambal dibuka satu per satu: susunannya beda dengan lauk.
        val pita = tunggu(By.text("Udang"), false).visibleCenter.y; fun geserPita(kiri: Boolean) { val l = hp.displayWidth; hp.swipe(if (kiri) l * 3 / 4 else l / 3, pita, if (kiri) l / 3 else l * 3 / 4, pita, 60); SystemClock.sleep(1200) }
        for ((jenis, isi) in listOf("Minuman" to m.program.minuman, "Sambal" to m.program.sambal)) { SystemClock.sleep(900); for (k in 0 until 6) { if (cari(By.text(jenis)) != null || cari(By.text("Sambal")) != null) break; geserPita(true) }; tekan(jenis, false); SystemClock.sleep(600)
            for (r in isi) { tekan(kalimat(r.judul)); tunggu(By.text("Mulai masak")); if (r === isi[0]) potret("resep-${jenis.lowercase()}"); kembali(); naik() } }
        SystemClock.sleep(900); for (k in 0 until 6) { if (cari(By.text("Semua")) != null) break; geserPita(false) }
        tekan("Belanja", false); SystemClock.sleep(700); potret("belanja"); assertTrue("halaman stok sudah dilepas", cari(By.text(a.kalauAda.first().jenis.nama)) == null); val v = a.jadwal.last { it.jenis.id == "dua" && it.tanggal!! <= hariIni() }; val t = v.tanggal!!; tekan("${t.hari} ${t.dayOfMonth} ${t.bulan}"); potret("belanja-daftar")
        // Yang tidak dicentang dianggap tidak ada, dan menunya langsung ikut.
        val semula = a.berubah; alat.runOnMainSync { v.jenis.barang.filter { it.nama !in listOf("Tuna", "Telur", "Cakalang") }.forEach { c.aturCek(v.kunci(it.nama), true) } }; assertTrue(a.berubah > semula); SystemClock.sleep(700); tunggu(By.textContains("menu menyesuaikan"), false); potret("belanja-dicentang")
        val b = v.jenis.barang[0]; ket("Harga, pengganti, dan cara simpan ${b.tampil}"); SystemClock.sleep(900); val lama = m.hitung.belanjaSebulan; isi("Harga per ${b.satuan} (Rp)", "99000"); potret("belanja-harga"); assertEquals(99_000, m.hitung.harga(b)); assertTrue(m.hitung.belanjaSebulan != lama); kembali(); kembali(); SystemClock.sleep(600); naik(); tekan("${a.berubah} menu menyesuaikan", false); SystemClock.sleep(1200); potret("menu-menyesuaikan"); tekan("Belanja", false); SystemClock.sleep(700); potret("belanja-kurang"); repeat(4) { turun() }; potret("belanja-bawah")
        tekan("Resep", false); tekan("Semua", false); potret("resep-kurang"); tekan("Siapkan", false); SystemClock.sleep(700); potret("siapkan"); val pl = a.paket(); assertTrue("plastik ${pl.size}", pl.isNotEmpty() && pl.all { it.ruang.size in 1..2 }); tekan("Isi plastik lauk"); SystemClock.sleep(900); potret("plastik"); tekan("Bumbu kuning dasar"); tunggu(By.text("Mulai masak")); potret("plastik-bumbu"); kembali(); naik(); turun(); potret("plastik-isi"); alat.runOnMainSync { pl.first().ruang.forEach { c.aturCek(it.kunci, true) } }; SystemClock.sleep(700); potret("plastik-dicentang"); repeat(6) { turun() }; potret("plastik-bawah"); kembali(); SystemClock.sleep(700); naik(); potret("siapkan-terisi"); repeat(4) { turun() }; potret("siapkan-bawah"); tekan("Malam hari, 3 menit"); potret("malam"); kembali()
        tekan("Belanja", false); SystemClock.sleep(700); naik(); val s = a.jadwal.first { it.jenis.id == "bln" }; val u = s.tanggal!!; tekan("${u.hari} ${u.dayOfMonth} ${u.bulan}"); SystemClock.sleep(700); tunggu(By.text("Centang semua"), false); hp.findObjects(By.text("Centang semua")).first().click(); SystemClock.sleep(900); potret("centang-semua"); assertTrue(s.jenis.barang.all { c.cek(s.kunci(it.nama)) })
        alat.runOnMainSync { c.centangSemua(v.jenis.barang.map { v.kunci(it.nama) }, true) }; assertEquals(semula, a.berubah)
    }
    @Test fun d_latihan() {
        siap(SELASA.minusDays(1)); tab("Latihan"); SystemClock.sleep(900); potret("latihan"); val p = app.milik!!.penghitung
        ket("Mulai", false); SystemClock.sleep(3300); assertTrue("menghitung mundur dari 180, sekarang ${p.sisa}", p.jalan && p.sisa in 160..177)
        ket("Lewati", false); assertEquals(1, p.ke); SystemClock.sleep(1500); potret("latihan-jalan"); ket("Jeda", false); val s = p.sisa; SystemClock.sleep(1500); assertEquals(s, p.sisa)
        alat.runOnMainSync { p.pindah(1) }; SystemClock.sleep(600); potret("latihan-istirahat"); alat.runOnMainSync { p.pindah(p.daftar.size - 1 - p.ke) }; SystemClock.sleep(500); ket("Lewati", false); potret("latihan-dilewati"); assertTrue(p.selesai && !c.log(hariIni()).gerak); tekan("Tetap centang", false); assertTrue(c.log(hariIni()).gerak)
        repeat(3) { turun() }; potret("latihan-bawah"); tekan("Semua latihan ${app.milik!!.hitung.fase.nama.lowercase()}"); potret("semua-latihan")
        tekan(app.milik!!.program.latihan.getValue(app.milik!!.hitung.fase.nama).a[0].nama.replace(Regex("\\s*\\(.*\\)"), "")); SystemClock.sleep(1300); potret("gerakan"); repeat(2) { turun() }; potret("gerakan-bawah"); kembali(); tekan("Lainnya", false); potret("semua-latihan-lain")
    }
    @Test fun e_progres() {
        siap(SELASA); tab("Progres"); SystemClock.sleep(900); potret("progres"); tekan("Timbang", false); SystemClock.sleep(1200); potret("timbang")
        isi("Berat dalam kg", "9"); tekan("Simpan", false); assertTrue(ada("Cek lagi")); isi("Berat dalam kg", "98,6"); potret("timbang-ketik"); tekan("Simpan", false); SystemClock.sleep(900); assertEquals(98.6, c.beratKini, .001); assertTrue(ada("Turun 1,4 kg"))
        tekan("Timbang", false); SystemClock.sleep(1200); val y = tunggu(By.text("Simpan"), false).visibleBounds.top - (hp.displayHeight * .075).toInt(); hp.swipe(hp.displayWidth / 2, y, hp.displayWidth / 2 + hp.displayWidth / 8, y, 60); SystemClock.sleep(1500); potret("timbang-geser"); tekan("Simpan", false); SystemClock.sleep(900); assertTrue("digeser jadi ${c.beratKini}", c.beratKini < 98.55)
        tekan("Timbang", false); SystemClock.sleep(1200); tekan("Pinggang", false); isi("Pinggang dalam cm", "101"); tekan("Simpan", false); SystemClock.sleep(900); assertEquals(101.0, c.pinggang.single().nilai, .001); repeat(3) { turun() }; potret("progres-bawah"); tekan("Riwayat timbangan"); potret("riwayat")
    }
    @Test fun f_lain() {
        siap(SELASA, "terang") { c.catatBerat("78"); c.aturOnline("contoh1", "60", hariIni()) }; tunggu(By.textContains("Pesan biji selasih")); potret("pesan"); tekan("Pesan biji selasih"); SystemClock.sleep(900); potret("pesan-buka"); kembali(); naik()
        ket("Lainnya", false); potret("lainnya"); tekan("Pengingat"); potret("pengingat"); kembali(); naik(); for (x in listOf("Jadwal harian", "Aturan", "Fase", "Kalau ada acara", "Kebiasaan", "Tips rasa", "Cadangan", "Tentang Rantang", "Pembaruan aplikasi")) { tekan(x); potret(x.lowercase().replace(' ', '-')); kembali() }
        kembali(); tab("Dapur"); potret("terang-menu"); tekan("Resep", false); SystemClock.sleep(600); potret("terang-resep"); tekan("Belanja", false); SystemClock.sleep(600); potret("terang-belanja"); tab("Progres"); SystemClock.sleep(900); potret("terang-progres"); tab("Latihan"); SystemClock.sleep(900); potret("terang-latihan")
        siap(LocalDateTime.of(2026, 12, 18, 8, 0)); tunggu(By.text("Mulai 3 hari lagi")); potret("sebelum-mulai")
        // Lewat tengah malam selagi aplikasinya terbuka, di tiap tab.
        for ((i, x) in listOf("Latihan", "Progres", "Hari ini").withIndex()) { tab(x); jam = { LocalDateTime.of(2026, 12, 19 + i, 0, 1) }; SystemClock.sleep(4500) }; tunggu(By.text("Senin 21 Des"), false); potret("ganti-hari")
    }
    @Test fun g_laporan() {
        val akhir = SELASA.plusDays(45)
        siap(akhir) { for (i in 58L downTo 0) { jam = { akhir.minusDays(i) }; val n = 58 - i; if (i % 2 == 0L) c.catatBerat(koma(100 - n * .11 + if (i % 4 == 0L) .4 else 0.0)); c.aturAir((i * 7 % 6).toInt() + 5); app.milik!!.hitung.menuHariIni.makan.forEachIndexed { k, x -> if ((i + k) % 7 != 0L) c.centangMakan(k, true, x) }; c.aturGerak(i % 3 != 0L); if (i % 7 == 0L) c.catatPinggang(koma(102 - n * .09)) } }
        val f = File(map, "laporan.pdf"); alat.runOnMainSync { f.outputStream().use { Laporan(app, app.milik!!).tulis(it) } }
        PdfRenderer(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)).use { r -> assertTrue("${r.pageCount} halaman", r.pageCount in 3..4); for (i in 0 until r.pageCount) r.openPage(i).use { p -> val b = Bitmap.createBitmap(p.width * 2, p.height * 2, Bitmap.Config.ARGB_8888).apply { eraseColor(-1) }; p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY); File(map, "laporan-${i + 1}.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 90, it) } } }
        tab("Progres"); SystemClock.sleep(1200); potret("progres-dua-bulan"); turun(); turun(); potret("progres-dua-bulan-bawah"); tab("Latihan"); potret("latihan-seminggu"); tab("Hari ini"); potret("hari-dua-bulan")
    }
    /** Profil diubah, dilihat dulu bedanya, lalu disimpan. Sesudah itu semua angkanya ikut, dan bisa dikembalikan. */
    @Test fun h_profil() {
        siap(SELASA, "terang"); val h = app.milik!!.hitung; val dulu = h.fase.kkal; val besok = hariIni().plusDays(1); ket("Lainnya", false); potret("lainnya-kamu"); tekan("Profil"); SystemClock.sleep(700); potret("profil"); val asal = c.profilKini
        isi("Berat (kg)", "88"); isi("Umur", "40"); tutupKetik(); potret("profil-diketik"); tekan("Lihat yang berubah"); SystemClock.sleep(1500); potret("yang-berubah"); assertTrue("belum tersimpan", c.setelan.isEmpty()); turun(); turun(); potret("yang-berubah-bawah"); tekan("Batal"); SystemClock.sleep(900); assertTrue(c.setelan.isEmpty()); naik(); tunggu(By.text("175"), false)
        isi("Berat (kg)", "88"); isi("Umur", "40"); tutupKetik(); tekan("Lihat yang berubah"); SystemClock.sleep(1500); tekan("Simpan"); SystemClock.sleep(900); assertEquals(88.0, c.profilKini.badan.berat, .001); assertEquals(40, c.profilKini.badan.umur); val baru = h.selaras.jatah(besok)!!.kkal; assertTrue("$dulu jadi $baru", baru < dulu); naik(); potret("profil-tersimpan"); assertEquals("hari ini belum berubah", dulu, h.fase.kkal)
        jam = { SELASA.plusDays(1) }; buka(SELASA.plusDays(1)); assertEquals(baru, h.fase.kkal); potret("hari-porsi-baru"); ket("Rincian dan resep", false); SystemClock.sleep(800); potret("rincian-porsi-baru"); kembali(); tab("Dapur"); potret("menu-porsi-baru"); alat.runOnMainSync { c.simpanProfil(asal) }; assertEquals(dulu, h.selaras.jatah(hariIni().plusDays(1))!!.kkal)
    }
    /** Budget yang muat, yang nggak muat, lalu barang yang diganti waktu belanja. */
    @Test fun i_budget() {
        siap(SELASA, "terang"); val h = app.milik!!.hitung; val s = { h.selaras }; val b = s().pilihanBulan().first(); val semula = s().bulan(b).nilai.biaya; val rendah = h.coba(c.keadaan.dengan(s().mulai(b), 100_000)).bulan(b).hasil!!.terendah; val muat = (semula + rendah) / 2 / 10_000 * 10_000
        tab("Dapur"); tekan("Belanja", false); SystemClock.sleep(700); potret("belanja-budget"); tekan("Atur budget"); SystemClock.sleep(1200); potret("budget"); isi("Budget sebulan (Rp)", "$muat"); SystemClock.sleep(2500); tutupKetik(); potret("budget-muat"); assertEquals(muat, s().budget(b)); assertTrue("belanja ${s().bulan(b).nilai.biaya} budget $muat", s().bulan(b).nilai.biaya <= muat); turun(); turun(); potret("budget-muat-bawah"); naik()
        isi("Budget sebulan (Rp)", "500000"); SystemClock.sleep(2500); tutupKetik(); tunggu(By.textContains("belum cukup")); potret("budget-kurang"); tekan("Pakai ${rupiah(rendah)}"); SystemClock.sleep(1800); assertEquals(rendah, s().budget(b)); naik(); potret("budget-terendah"); kembali()
        val a = h.adaptif; val k = a.jadwal.first { it.tanggal!! >= hariIni() && s().penggantiBarang(it.jenis.barang[0].nama, it.tanggal!!).isNotEmpty() }; val x = k.jenis.barang[0]; val t = k.tanggal!!; val ke = s().penggantiBarang(x.nama, t).first().nama; tekan("Buka daftar belanja"); SystemClock.sleep(900); ket("Harga, pengganti, dan cara simpan ${x.nama}"); SystemClock.sleep(1200); potret("pengganti")
        val lembar = tunggu(By.text("Kalau nggak dapat, ganti dengan"), false); (lembar.parent?.findObject(By.text(ke)) ?: hp.findObjects(By.text(ke)).last()).click(); SystemClock.sleep(900); potret("pengganti-dipilih"); tunggu(By.textContains("gantinya ${kalimat(x.nama).lowercase()}"), false); assertEquals(ke, c.gantiBarang(k.kunci(x.nama))); kembali(); SystemClock.sleep(600); potret("belanja-diganti"); assertTrue(ada("ganti ${kalimat(x.nama).lowercase()}"))
    }
    /** Berkas menu siap dikirim: lembar pilihan aplikasinya muncul, dan isinya bisa dibaca lagi. */
    @Test fun j_kirim() {
        siap(SELASA, "terang"); ket("Lainnya", false); tekan("Menu buat HP lain"); SystemClock.sleep(700); potret("kirim-menu"); turun(); turun(); potret("kirim-menu-bawah"); naik(); tekan("Kirim berkas menu"); SystemClock.sleep(2500); potret("kirim-lewat"); val f = File(app.cacheDir, "kirim/menu-rantang.txt"); assertTrue(BerkasMenu.baca(f.readText()) != null); hp.pressBack(); SystemClock.sleep(900)
        bukaBerkas("menu-rantang.txt", f.readText()); tunggu(By.textContains("memakai kode program"), false); potret("berkas-di-hp-kode"); assertTrue(!app.milik!!.program.tanpaKode)
    }
    companion object { private const val KODE = "UJICOBA"; private val SELASA = LocalDateTime.of(2027, 1, 5, 12, 30); private var n = 0 }
}
