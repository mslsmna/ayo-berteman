package id.ayoberteman

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import androidx.compose.runtime.staticCompositionLocalOf

val LokalBunyi = staticCompositionLocalOf<Bunyi> { error("Bunyi belum dipasang") }

/** Bunyi pendek dan musik latar untuk permainan. Suara orang tetap lewat Suara, dan musiknya mengecil waktu ada yang bicara. */
class Bunyi(private val ctx: Context, private val k: Kemajuan) {
    private val sifat = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private val kolam = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(sifat).build()
    private val nomor = (ctx.assets.list("bunyi") ?: emptyArray()).filter { !it.startsWith("musik") }.associate { f -> f.removeSuffix(".ogg") to try { ctx.assets.openFd("bunyi/$f").use { kolam.load(it, 1) } } catch (e: Exception) { 0 } }
    private var pemutar: MediaPlayer? = null; private var judul: String? = null; private var keras = 0f; private var kecil = false

    fun main(nama: String, keras: Float = 1f, laju: Float = 1f) { if (k.bunyi) nomor[nama]?.takeIf { it > 0 }?.let { kolam.play(it, keras, keras, 1, 0, laju) } }
    /** Mengganti musik latar. Null berarti sunyi. */
    fun musik(nama: String?, volume: Float = .4f) {
        val baru = nama.takeIf { k.musik }; keras = volume; if (baru == judul) { atur(); return }
        lepas(); judul = baru ?: return
        try { val p = MediaPlayer(); pemutar = p; p.setAudioAttributes(sifat); ctx.assets.openFd("bunyi/$baru.ogg").use { p.setDataSource(it.fileDescriptor, it.startOffset, it.length) }; p.isLooping = true; p.setOnPreparedListener { if (pemutar === it) { atur(); it.start() } }; p.prepareAsync() } catch (e: Exception) { lepas() }
    }
    fun mengecil(ya: Boolean) { kecil = ya; atur() }
    private fun atur() { val v = keras * if (kecil) .28f else 1f; try { pemutar?.setVolume(v, v) } catch (e: IllegalStateException) {} }
    private fun lepas() { try { pemutar?.release() } catch (e: Exception) {}; pemutar = null; judul = null }
    fun tinggalkan() { try { pemutar?.pause() } catch (e: IllegalStateException) {}; kolam.autoPause() }
    fun kembali() { try { pemutar?.start() } catch (e: IllegalStateException) {}; kolam.autoResume() }
}
