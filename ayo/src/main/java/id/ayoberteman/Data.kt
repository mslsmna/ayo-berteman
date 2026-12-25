package id.ayoberteman

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Isi program: 8 minggu, 24 cerita, 8 teman. Sumbernya assets/isi.json. */
class Pilihan(val teks: String, val ramah: Boolean, val balasan: String)
class Adegan(val suasana: String, val narasi: String, val ucapan: String, val tanya: String, val pilihan: List<Pilihan>) {
    val benar: Pilihan get() = pilihan.first { it.ramah }
}
class Cerita(val id: String, val judul: String, val tempat: String, val teman: String, val misi: String, val adegan: List<Adegan>)
class Ucapan(val teks: String, val ramah: Boolean)
class Minggu(
    val skill: String, val tempat: String, val teman: String, val stiker: String, val namaStiker: String,
    val cerita: List<String>, val ucapan: List<Ucapan>, val susun: List<List<String>>,
    val peran: List<Pair<String, String>>, val misi: String, val saran: String,
)

object Isi {
    lateinit var teman: Map<String, String>; private set
    lateinit var cerita: Map<String, Cerita>; private set
    lateinit var minggu: List<Minggu>; private set
    val perasaan = listOf("happy" to "Senang", "sad" to "Sedih", "angry" to "Marah", "scared" to "Takut")
    val jumlahHari get() = minggu.size * 5

    fun muat(ctx: Context) {
        val j = JSONObject(ctx.assets.open("isi.json").bufferedReader().use { it.readText() })
        teman = j.getJSONObject("F").let { f -> f.keys().asSequence().associateWith { f.getJSONObject(it).getString("name") } }
        cerita = j.getJSONObject("STORIES").let { s ->
            s.keys().asSequence().associateWith { id ->
                val c = s.getJSONObject(id)
                Cerita(id, c.getString("title"), c.getString("place"), c.getString("f"), c.getString("mission"), c.getJSONArray("steps").objek { a ->
                    Adegan(a.optString("mood"), a.getString("narr"), a.optString("line"), a.getString("q"),
                        a.getJSONArray("opts").larik { o -> Pilihan(o.getString(0), o.getInt(1) == 1, o.getString(2)) })
                })
            }
        }
        minggu = j.getJSONArray("WEEKS").objek { w ->
            Minggu(
                w.getString("skill"), w.getString("place"), w.getString("f"), w.getJSONArray("sticker").getString(0), w.getJSONArray("sticker").getString(1),
                w.getJSONArray("stories").teks(), w.getJSONArray("kind").larik { Ucapan(it.getString(0), it.getInt(1) == 1) },
                w.getJSONArray("build").larik { it.teks() }, w.getJSONArray("role").larik { it.getString(0) to it.getString(1) },
                w.getString("weekMission"), w.getString("tip"),
            )
        }
    }
    private fun <T> JSONArray.objek(f: (JSONObject) -> T) = List(length()) { f(getJSONObject(it)) }
    private fun <T> JSONArray.larik(f: (JSONArray) -> T) = List(length()) { f(getJSONArray(it)) }
    private fun JSONArray.teks() = List(length()) { getString(it) }
}

/* ---- susunan latihan tiap hari ---- */
class AdeganCerita(val cerita: Cerita, val adegan: Adegan)

sealed interface Babak {
    class TanyaMisi(val hari: Int) : Babak
    data object Pembuka : Babak
    class Bercerita(val adegan: List<AdeganCerita>) : Babak
    class Tebak(val n: Int) : Babak
    class Ramah(val ucapan: List<Ucapan>) : Babak
    class Susun(val kalimat: List<List<String>>) : Babak
    class Ulang(val adegan: List<AdeganCerita>) : Babak
    class Napas(val n: Int) : Babak
    data object Bareng : Babak
    class Tantangan(val adegan: List<AdeganCerita>) : Babak
    data object Hadiah : Babak
    data object Menggambar : Babak
    class Tamat(val misi: String) : Babak
}

object Rencana {
    val namaHari = listOf("Cerita baru dan 4 permainan", "Cerita baru dan 4 permainan", "Cerita baru, napas tenang, dan permainan", "Latihan bareng dan 4 permainan", "Tantangan, permainan, dan hadiah")

    fun label(hari: Int) = "Minggu ${hari / 5 + 1}, hari ${hari % 5 + 1}"
    fun misi(hari: Int): String {
        val w = Isi.minggu[hari / 5]
        return if (hari % 5 < 3) Isi.cerita.getValue(w.cerita[hari % 5]).misi else w.misi
    }
    fun ceritaUtuh(id: String) = Isi.cerita.getValue(id).let { c -> Babak.Bercerita(c.adegan.map { AdeganCerita(c, it) }) }
    fun ucapanSampai(hari: Int) = Isi.minggu.take(hari / 5 + 1).flatMap { it.ucapan }
    fun susunSampai(hari: Int) = Isi.minggu.take(hari / 5 + 1).flatMap { it.susun }

    private fun ulang(hari: Int, n: Int, mingguIni: Boolean): Babak.Ulang {
        val w = hari / 5
        val kolam = (if (mingguIni) emptyList() else Isi.minggu.take(w).flatMap { it.cerita }).ifEmpty { Isi.minggu[w].cerita.take(maxOf(1, hari % 5)) }
        val hasil = kolam.shuffled().take(n).map { id -> Isi.cerita.getValue(id).let { AdeganCerita(it, it.adegan.random()) } }.toMutableList()
        while (hasil.size < n) Isi.cerita.getValue(kolam[0]).let { hasil += AdeganCerita(it, it.adegan[hasil.size % 2]) }
        return Babak.Ulang(hasil)
    }

    fun hari(i: Int, k: Kemajuan): List<Babak> {
        val w = Isi.minggu[i / 5]; val campur = ucapanSampai(i).shuffled().take(6)
        val awal = if (i > 0 && k.selesai.containsKey(i - 1) && !k.misi.containsKey(i - 1) && !k.selesai.containsKey(i)) listOf(Babak.TanyaMisi(i - 1)) else emptyList()
        return awal + when (i % 5) {
            0 -> listOf(Babak.Pembuka, ceritaUtuh(w.cerita[0]), Babak.Tebak(4), Babak.Ramah(w.ucapan.shuffled().take(4)), Babak.Susun(listOf(w.susun[0])))
            1 -> listOf(ceritaUtuh(w.cerita[1]), Babak.Ramah(w.ucapan.shuffled()), Babak.Tebak(4), ulang(i, 2, false))
            2 -> listOf(ceritaUtuh(w.cerita[2]), Babak.Susun(w.susun), Babak.Napas(4), ulang(i, 2, false), Babak.Tebak(4))
            3 -> listOf(Babak.Susun(w.susun), Babak.Bareng, Babak.Ramah(campur), ulang(i, 2, true), Babak.Tebak(4))
            else -> listOf(Babak.Tantangan(w.cerita.map { id -> Isi.cerita.getValue(id).let { AdeganCerita(it, it.adegan[1]) } }.shuffled()), Babak.Ramah(campur), Babak.Susun(susunSampai(i).shuffled().take(2)), Babak.Tebak(4), Babak.Hadiah)
        } + Babak.Tamat(misi(i))
    }
}
