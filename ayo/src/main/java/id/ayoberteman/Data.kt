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
class Benda(val id: String, val nama: String)
class Bantuan(val teman: String, val keadaan: String, val benda: String, val lain: List<String>)
class Minggu(
    val skill: String, val tempat: String, val teman: String, val stiker: String, val namaStiker: String,
    val cerita: List<String>, val ucapan: List<Ucapan>, val susun: List<List<String>>,
    val peran: List<Pair<String, String>>, val misi: String, val saran: String,
)

object Isi {
    lateinit var teman: Map<String, String>; private set
    lateinit var cerita: Map<String, Cerita>; private set
    lateinit var minggu: List<Minggu>; private set
    /** Isi kotak kejutan. Dua yang pertama sudah ada di pantai sejak awal. */
    lateinit var benda: List<Benda>; private set
    lateinit var gerak: List<Pair<String, String>>; private set
    lateinit var bantu: List<Bantuan>; private set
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
        benda = j.getJSONArray("BENDA").larik { Benda(it.getString(0), it.getString(1)) }
        gerak = j.getJSONArray("GERAK").larik { it.getString(0) to it.getString(1) }
        bantu = j.getJSONArray("BANTU").larik { Bantuan(it.getString(0), it.getString(1), it.getString(2), it.getJSONArray(3).teks()) }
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
    class Gerak(val gerakan: List<Pair<String, String>>) : Babak
    class Balon(val rasa: List<String>) : Babak
    class Kartu(val pasang: List<Pair<String, String>>) : Babak
    class Bayangan(val orang: List<String>) : Babak
    class Giliran(val teman: String) : Babak
    class Bantu(val isi: List<Bantuan>) : Babak
    data object Hadiah : Babak
    class Kejutan(val hari: Int) : Babak
    data object Menggambar : Babak
    class Tamat(val misi: String) : Babak
}

object Rencana {
    val namaHari = listOf("Cerita baru dan 2 permainan", "Cerita baru dan 2 permainan", "Cerita baru, permainan, dan napas tenang", "Permainan dan latihan bareng", "Tantangan, permainan, dan stiker")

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

    /* Permainan cepat: hampir tanpa membaca, tiap hari beda. Dipakai juga di Main bebas. */
    val cepat = listOf("balon" to "Pecahkan balon", "gerak" to "Ikuti gerakan", "bantu" to "Bantu teman", "kartu" to "Kartu kembar", "bayangan" to "Siapa ini?", "giliran" to "Menara gantian")
    fun mainCepat(id: String, hari: Int): Babak { val orang = Isi.teman.keys.shuffled(); val rasa = Isi.perasaan.map { it.first }.shuffled()
        return when (id) {
            "balon" -> Babak.Balon(rasa.take(2)); "gerak" -> Babak.Gerak(Isi.gerak.shuffled().take(3)); "bantu" -> Babak.Bantu(Isi.bantu.shuffled().distinctBy { it.teman }.take(3))
            "kartu" -> Babak.Kartu(orang.take(if (hari < 10) 3 else 4).mapIndexed { n, o -> o to rasa[n % rasa.size] }); "bayangan" -> Babak.Bayangan(orang.take(3)); else -> Babak.Giliran(Isi.minggu[hari / 5].teman)
        } }
    /** Permainan hari ke-i. Pergeserannya membuat dua hari berurutan tidak pernah dapat permainan yang sama. */
    private fun giliranCepat(i: Int) = mainCepat(cepat[(i + i / cepat.size) % cepat.size].first, i)
    private fun giliranKata(i: Int): Babak = when ((i + i / 3) % 3) { 0 -> Babak.Ramah(Isi.minggu[i / 5].ucapan.shuffled().take(4)); 1 -> Babak.Susun(listOf(susunSampai(i).takeLast(4).random())); else -> Babak.Tebak(3) }

    /** Satu hari sekitar lima menit: cerita, satu atau dua permainan, lalu kejutan. Urutannya berubah tiap hari. */
    fun hari(i: Int, k: Kemajuan): List<Babak> {
        val w = Isi.minggu[i / 5]; val baru = !k.selesai.containsKey(i)
        val awal = if (i > 0 && baru && k.selesai.containsKey(i - 1) && !k.misi.containsKey(i - 1)) listOf(Babak.TanyaMisi(i - 1)) else emptyList()
        return awal + when (i % 5) {
            0 -> listOf(Babak.Pembuka, ceritaUtuh(w.cerita[0]), giliranCepat(i), giliranKata(i))
            1 -> listOf(giliranCepat(i), ceritaUtuh(w.cerita[1]), giliranKata(i))
            2 -> listOf(ceritaUtuh(w.cerita[2]), giliranCepat(i), Babak.Napas(3))
            3 -> listOf(giliranCepat(i), Babak.Bareng, ulang(i, 2, true))
            else -> listOf(Babak.Tantangan(w.cerita.map { id -> Isi.cerita.getValue(id).let { AdeganCerita(it, it.adegan[1]) } }.shuffled()), giliranCepat(i), Babak.Hadiah)
        } + (if (baru && i % 5 != 4) listOf(Babak.Kejutan(i)) else emptyList()) + Babak.Tamat(misi(i))
    }
}
