package id.ayoberteman

import android.content.Intent
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Uji naik versi: isi() di versi lama, cek() di versi baru yang dipasang menimpa tanpa hapus. */
@RunWith(AndroidJUnit4::class)
class NaikAyoTest {
    private val alat = InstrumentationRegistry.getInstrumentation()
    private val hp = UiDevice.getInstance(alat)
    private val app get() = alat.targetContext.applicationContext as Aplikasi
    private val map get() = File(app.getExternalFilesDir(null), "naik").apply { mkdirs() }
    private fun buka() { alat.targetContext.startActivity(Intent(alat.targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)); SystemClock.sleep(6000) }
    private fun potret(nama: String) { SystemClock.sleep(800); hp.takeScreenshot(File(map, "$nama.png"), .6f, 90) }
    private fun ringkas(): String { val k = app.kemajuan
        return listOf("kelas=${k.kelasPakai}", "nama=${k.nama}", "bintang=${k.bintang}", "tabungan=${k.tabungan}", "selesai=${k.selesai.keys.sorted()}", "koleksi=${k.koleksi.sorted()}", "hewanPilih=${k.hewanPilih}", "lintasan=${k.lintasan}").joinToString("\n") }

    @Test fun isi() {
        buka(); potret("lama-1")
        alat.runOnMainSync { val k = app.kemajuan; k.pilihKelas(2); k.aturNama("Uji"); for (i in 0 until 3) { k.tandaiSelesai(i); k.bukaKotak(i) }; repeat(7) { k.tambahBintang() }; k.tabung(25); k.pilihHewan("bebek") }
        SystemClock.sleep(1500); buka(); potret("lama-2-terisi")
        File(map, "harap.txt").writeText(ringkas())
    }

    @Test fun cek() {
        val harap = File(map, "harap.txt").readText()
        buka(); potret("baru-1-buka")
        assertEquals(harap, ringkas())
    }
}
