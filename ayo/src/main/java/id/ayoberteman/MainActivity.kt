package id.ayoberteman

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.bersama.Pembaruan
import kotlinx.coroutines.delay

class Aplikasi : Application() {
    lateinit var kemajuan: Kemajuan; private set
    lateinit var suara: Suara; private set
    lateinit var bunyi: Bunyi; private set
    override fun onCreate() {
        super.onCreate()
        Isi.muat(this); kemajuan = Kemajuan(this); suara = Suara(this, kemajuan); bunyi = Bunyi(this, kemajuan)
        Pembaruan.siapkan(this, BuildConfig.REPO, BuildConfig.SALURAN, BuildConfig.VERSION_CODE)
    }
}

class MainActivity : ComponentActivity() {
    private val app get() = application as Aplikasi
    override fun onCreate(b: Bundle?) {
        super.onCreate(b); enableEdgeToEdge()
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        setContent {
            BoxWithConstraints {
                val u = if (minOf(maxWidth, maxHeight) < 600.dp && maxWidth < 840.dp) Ukuran.HP else if (maxWidth > maxHeight && maxWidth >= 840.dp) Ukuran.LEBAR else Ukuran.TEGAK
                CompositionLocalProvider(LokalSuara provides app.suara, LokalKemajuan provides app.kemajuan, LokalBunyi provides app.bunyi) { Tema(u) { Utama() } }
            }
        }
    }
    override fun onStart() { super.onStart(); Pembaruan.layarTerbuka = true; app.suara.kembali(); app.bunyi.kembali(); Pembaruan.periksa(this) }
    override fun onStop() { super.onStop(); Pembaruan.layarTerbuka = false; app.kemajuan.simpanWaktu(); app.suara.tinggalkan(); app.bunyi.tinggalkan(); Pembaruan.pasangKalauSiap(this) }
}

/* ---- pindah layar ---- */
sealed interface Layar {
    data object Beranda : Layar
    class Latihan(val judul: String, val hari: Int, val babak: List<Babak>, val bebas: Boolean, val asal: Layar = Beranda) : Layar
    data object Album : Layar
    data object Pustaka : Layar
    data object Pantai : Layar
    data object Peta : Layar
    data object Kelas : Layar
    data object OrangTua : Layar
    data object Rumah : Layar
}
enum class Pagar { ISTIRAHAT, SELESAI }

@Composable
fun Utama() {
    val k = LokalKemajuan.current; val s = LokalSuara.current
    var layar by remember { mutableStateOf<Layar>(if (k.kelas == 0) Layar.Kelas else Layar.Beranda) }
    var pagar by remember { mutableStateOf<Pagar?>(null) }
    var sisa by remember { mutableIntStateOf(0) }
    /** Letak terakhir di pulau, supaya sesudah bermain kembali ke tempat yang sama. */
    val jejak = remember { JejakPulau() }
    fun ke(l: Layar) { s.berhentiRekam(); s.diam(); layar = l }
    fun mulaiHari(i: Int) = ke(Layar.Latihan(Rencana.label(i), i, Rencana.hari(i, k), false))
    fun mulaiBebas(judul: String, babak: List<Babak>, asal: Layar = Layar.Beranda) = ke(Layar.Latihan(judul, minOf(k.hariBerikut, Isi.jumlahHari - 1), babak, true, asal))

    LaunchedEffect(Unit) {
        while (true) {
            if (Pembaruan.layarTerbuka) {
                if (k.cekTanggal() && pagar == Pagar.SELESAI) { pagar = null; ke(Layar.Beranda) }
                if (pagar == Pagar.ISTIRAHAT) { if (sisa > 0) sisa-- }
                else if (pagar == null && layar !is Layar.OrangTua) {
                    if (k.detik >= k.batasDetik) { s.diam(); pagar = Pagar.SELESAI; s.ucap("Selesai untuk hari ini. Sampai besok!") }
                    else {
                        k.detak()
                        if (k.jeda > 0 && k.sejakIstirahat >= k.jeda * 60) { sisa = 120; pagar = Pagar.ISTIRAHAT; s.ucap("Istirahat sebentar, yuk. Matamu juga perlu istirahat.") }
                    }
                }
            }
            delay(1000)
        }
    }
    BackHandler(pagar != null || layar !is Layar.Beranda) { if (pagar == null) { val l = layar; ke(if (l is Layar.Latihan) l.asal else Layar.Beranda) } }

    val b = LokalBunyi.current; LaunchedEffect(s.bicara) { b.mengecil(s.bicara) }; LaunchedEffect(layar, k.musik) { if (layar !is Layar.Latihan) b.musik(if (layar is Layar.OrangTua || layar is Layar.Kelas) null else "musik_pulau", .3f) }
    Box(Modifier.fillMaxSize().background(LokalWarna.current.halaman)) {
        when (val l = layar) {
            Layar.Beranda -> LayarBeranda(jejak, ::mulaiHari, ::mulaiBebas, { ke(Layar.Pustaka) }, { ke(Layar.Album) }, { ke(Layar.Pantai) }, { ke(Layar.Peta) }, { ke(Layar.Kelas) }, { ke(Layar.OrangTua) }) { ke(Layar.Rumah) }
            Layar.Peta -> LayarPeta({ ke(Layar.Beranda) }, ::mulaiHari)
            Layar.Kelas -> LayarKelas { ke(Layar.Beranda) }
            is Layar.Latihan -> LayarLatihan(l, pagar != null, { judul, babak -> mulaiBebas(judul, babak) }) { ke(l.asal) }
            Layar.Pantai -> LayarPantai("Selesai") { ke(Layar.Beranda) }
            Layar.Album -> LayarAlbum { ke(Layar.Beranda) }
            Layar.Pustaka -> LayarPustaka({ ke(Layar.Beranda) }) { c -> mulaiBebas(c.judul, listOf(Rencana.ceritaUtuh(c.id)), Layar.Pustaka) }
            Layar.OrangTua -> LayarOrangTua { ke(Layar.Beranda) }
            Layar.Rumah -> LayarRumah { ke(Layar.Beranda) }
        }
        when (pagar) {
            Pagar.ISTIRAHAT -> LayarIstirahat(sisa) { k.sejakIstirahat = 0; k.simpanWaktu(); s.diam(); pagar = null }
            Pagar.SELESAI -> LayarHabis { pagar = null; ke(Layar.OrangTua) }
            null -> {}
        }
    }
}
