package id.ayoberteman

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/** Isi program: 8 minggu tiap kelas, 48 cerita, 8 teman, 30 hewan. Sumbernya assets/isi.json. */
class Pilihan(val teks: String, val ramah: Boolean, val balasan: String)
class Adegan(val suasana: String, val narasi: String, val ucapan: String, val tanya: String, val pilihan: List<Pilihan>) {
    val benar: Pilihan get() = pilihan.first { it.ramah }
}
class Cerita(val id: String, val judul: String, val tempat: String, val teman: String, val misi: String, val adegan: List<Adegan>)
class Ucapan(val teks: String, val ramah: Boolean)
class Benda(val id: String, val nama: String)
class Hewan(val id: String, val nama: String, val kaki: Int, val tempat: String, val fakta: String, val petunjuk: List<String>)
/** Makanan di meja mukbang. rasa: p pedas, d dingin, k kriuk, m manis, s kuah, b bau. */
class Makanan(val id: String, val nama: String, val rasa: String)
class Fakta(val teks: String, val betul: Boolean, val jelas: String)
class Bantuan(val teman: String, val keadaan: String, val benda: String, val lain: List<String>)
class Minggu(
    val skill: String, val tempat: String, val teman: String, val stiker: String, val namaStiker: String,
    val cerita: List<String>, val ucapan: List<Ucapan>, val susun: List<List<String>>,
    val peran: List<Pair<String, String>>, val misi: String, val saran: String,
)

object Isi {
    lateinit var teman: Map<String, String>; private set
    lateinit var cerita: Map<String, Cerita>; private set
    /** Program tiap kelas: kelas 1 cerita dasar, kelas 3 cerita yang lebih rumit, kelas 2 campurannya. */
    private lateinit var perKelas: List<List<Minggu>>
    private var kelas by mutableIntStateOf(1)
    val minggu: List<Minggu> get() = perKelas[kelas - 1]
    fun aturKelas(k: Int) { kelas = k.coerceIn(1, 3) }
    lateinit var hewan: List<Hewan>; private set
    lateinit var fakta: List<Fakta>; private set
    fun hewan(id: String) = hewan.first { it.id == id }
    /** Isi kotak kejutan. Dua yang pertama sudah ada di pantai sejak awal. */
    lateinit var benda: List<Benda>; private set
    lateinit var gerak: List<Pair<String, String>>; private set
    lateinit var bantu: List<Bantuan>; private set
    lateinit var tamu: List<Tamu>; private set
    lateinit var makanan: List<Makanan>; private set
    fun makanan(id: String) = makanan.first { it.id == id }
    /** Ucapan hewan waktu mukbang. */
    lateinit var ucapan: Map<String, String>; private set
    /** Tangga misi: di rumah, di sekolah tanpa ngobrol, satu kalimat, lalu main bareng. */
    lateinit var tangga: List<List<String>>; private set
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
        hewan = j.getJSONArray("HEWAN").larik { Hewan(it.getString(0), it.getString(1), it.getInt(2), it.getString(3), it.getString(4), it.getJSONArray(5).teks()) }
        fakta = j.getJSONArray("FAKTA").larik { Fakta(it.getString(0), it.getInt(1) == 1, it.getString(2)) }
        tamu = j.getJSONArray("TAMU").larik { Tamu(it.getString(0), it.getString(1), it.getString(2), it.getString(3)) }
        makanan = j.getJSONArray("MAKANAN").larik { Makanan(it.getString(0), it.getString(1), it.getString(2)) }; ucapan = j.getJSONObject("UCAPAN").let { o -> o.keys().asSequence().associateWith { o.getString(it) } }; tangga = j.getJSONArray("TANGGA").larik { it.teks() }
        val satu = j.getJSONArray("WEEKS").objek { w ->
            Minggu(
                w.getString("skill"), w.getString("place"), w.getString("f"), w.getJSONArray("sticker").getString(0), w.getJSONArray("sticker").getString(1),
                w.getJSONArray("stories").teks(), w.getJSONArray("kind").larik { Ucapan(it.getString(0), it.getInt(1) == 1) },
                w.getJSONArray("build").larik { it.teks() }, w.getJSONArray("role").larik { it.getString(0) to it.getString(1) },
                w.getString("weekMission"), w.getString("tip"),
            )
        }
        val tiga = j.getJSONArray("KELAS3").objek { w -> Triple(w.getJSONArray("stories").teks(), w.getJSONArray("kind").larik { Ucapan(it.getString(0), it.getInt(1) == 1) }, w.getJSONArray("build").larik { it.teks() }) }
        fun ganti(m: Minggu, cerita: List<String>, ucapan: List<Ucapan>, susun: List<List<String>>) = Minggu(m.skill, m.tempat, m.teman, m.stiker, m.namaStiker, cerita, ucapan, susun, m.peran, m.misi, m.saran)
        perKelas = listOf(satu, satu.mapIndexed { i, m -> tiga[i].let { (c, u, s) -> ganti(m, m.cerita.take(2) + c[0], m.ucapan + u, m.susun + s.take(1)) } }, satu.mapIndexed { i, m -> tiga[i].let { (c, u, s) -> ganti(m, c, u, s) } })
    }
    private fun <T> JSONArray.objek(f: (JSONObject) -> T) = List(length()) { f(getJSONObject(it)) }
    private fun <T> JSONArray.larik(f: (JSONArray) -> T) = List(length()) { f(getJSONArray(it)) }
    private fun JSONArray.teks() = List(length()) { getString(it) }
}

/* ---- susunan latihan tiap hari ---- */
/** Teman yang datang ke pulau hari ini, membawa cerita, tebak-tebakan, atau permainan. */
class Tamu(val teman: String, val ajakan: String, val jenis: String, val isi: String)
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
    class Tebakan(val hewan: List<Hewan>) : Babak
    class Faktakah(val isi: List<Fakta>) : Babak
    class Berhitung(val banyak: Int) : Babak
    class Video(val klip: List<Klip>) : Babak
    data object Balapan : Babak
    data object Hadiah : Babak
    class Kejutan(val hari: Int) : Babak
    data object Menggambar : Babak
    class Pamit(val tamu: Tamu) : Babak
    class Lari(val berdua: Boolean) : Babak
    /** gambar: mulai dari menggambar makanannya sendiri. */
    class Mukbang(val gambar: Boolean) : Babak
    data object Konser : Babak
    data object Jualan : Babak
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
    fun bertamu(t: Tamu, hari: Int, kelas: Int) = listOf(if (t.jenis == "cerita") ceritaUtuh(t.isi) else main(t.isi, hari, kelas), Babak.Pamit(t))
    fun ucapanSampai(hari: Int) = Isi.minggu.take(hari / 5 + 1).flatMap { it.ucapan }
    fun susunSampai(hari: Int) = Isi.minggu.take(hari / 5 + 1).flatMap { it.susun }

    private fun ulang(hari: Int, n: Int, mingguIni: Boolean): Babak.Ulang {
        val w = hari / 5
        val kolam = (if (mingguIni) emptyList() else Isi.minggu.take(w).flatMap { it.cerita }).ifEmpty { Isi.minggu[w].cerita.take(maxOf(1, hari % 5)) }
        val hasil = kolam.shuffled().take(n).map { id -> Isi.cerita.getValue(id).let { AdeganCerita(it, it.adegan.random()) } }.toMutableList()
        while (hasil.size < n) Isi.cerita.getValue(kolam[0]).let { hasil += AdeganCerita(it, it.adegan[hasil.size % 2]) }
        return Babak.Ulang(hasil)
    }

    /* Permainan. Dipakai di latihan harian dan di Main bebas. */
    val permainan = listOf("mukbang" to "Mukbang hewan", "lari" to "Lari, ada buaya!", "berdua" to "Lari berdua", "gambar" to "Gambar makanan", "jualan" to "Jaga warung", "konser" to "Bikin lagu", "tebak" to "Tebak hewan", "hitung" to "Berhitung", "video" to "Video hewan", "fakta" to "Fakta atau bohong", "balapan" to "Balapan berdua", "kartu" to "Kartu kembar", "giliran" to "Menara gantian", "gerak" to "Ikuti gerakan", "bantu" to "Bantu teman", "balon" to "Pecahkan balon", "bayangan" to "Siapa ini?")
    fun main(id: String, hari: Int, kelas: Int): Babak { val orang = Isi.teman.keys.shuffled(); val rasa = Isi.perasaan.map { it.first }.shuffled()
        return when (id) {
            "mukbang" -> Babak.Mukbang(false); "gambar" -> Babak.Mukbang(true); "konser" -> Babak.Konser; "jualan" -> Babak.Jualan; "lari" -> Babak.Lari(false); "berdua" -> Babak.Lari(true)
            "balon" -> Babak.Balon(rasa.take(2)); "gerak" -> Babak.Gerak(Isi.gerak.shuffled().take(3)); "bantu" -> Babak.Bantu(Isi.bantu.shuffled().distinctBy { it.teman }.take(3))
            "tebak" -> Babak.Tebakan(Isi.hewan.shuffled().take(3)); "fakta" -> Babak.Faktakah(Isi.fakta.shuffled().take(5)); "hitung" -> Babak.Berhitung(5); "video" -> Babak.Video(Klip.acak(kelas)); "balapan" -> Babak.Balapan
            "kartu" -> Babak.Kartu(orang.take(minOf(6, (if (hari < 10) 2 else 3) + kelas)).mapIndexed { n, o -> o to rasa[n % rasa.size] }); "bayangan" -> Babak.Bayangan(orang.take(3)); else -> Babak.Giliran(Isi.minggu[hari / 5].teman)
        } }
    /* Urutan putarannya sembilan, dan permainan yang sama selalu berjarak empat, jadi dua hari berurutan tidak pernah sama. */
    private val putaran = listOf(
        listOf("balon", "hitung", "gerak", "tebak", "bantu", "kartu", "video", "bayangan", "giliran"),
        listOf("hitung", "tebak", "video", "kartu", "hitung", "fakta", "bantu", "giliran", "gerak"),
        listOf("hitung", "tebak", "video", "fakta", "hitung", "tebak", "video", "kartu", "giliran"))
    private fun giliranMain(i: Int, ke: Int, kelas: Int) = main(putaran[kelas - 1].let { it[(2 * i + ke) % it.size] }, i, kelas)

    /** Satu hari sekitar tujuh menit, dan selalu dibuka dengan main. Ceritanya satu dan pendek, terselip di antara dua permainan. */
    fun hari(i: Int, k: Kemajuan): List<Babak> {
        val w = Isi.minggu[i / 5]; val baru = !k.selesai.containsKey(i); val kelas = k.kelasPakai
        val tanya = if (i > 0 && baru && k.selesai.containsKey(i - 1) && !k.misi.containsKey(i - 1)) listOf(Babak.TanyaMisi(i - 1)) else emptyList()
        return when (i % 5) {
            0 -> listOf(Babak.Mukbang(false)) + tanya + ceritaUtuh(w.cerita[0]) + Babak.Lari(false)
            1 -> listOf(Babak.Lari(false)) + tanya + ceritaUtuh(w.cerita[1]) + Babak.Jualan
            2 -> listOf(Babak.Mukbang(true)) + tanya + ceritaUtuh(w.cerita[2]) + giliranMain(i, 0, kelas)
            3 -> listOf(Babak.Lari(true)) + tanya + ulang(i, 1, true) + Babak.Mukbang(false)
            else -> listOf(Babak.Lari(false)) + tanya + Babak.Tantangan(w.cerita.map { id -> Isi.cerita.getValue(id).let { AdeganCerita(it, it.adegan[1]) } }.shuffled()) + Babak.Mukbang(true) + Babak.Hadiah
        } + (if (baru && i % 5 != 4) listOf(Babak.Kejutan(i)) else emptyList()) + Babak.Tamat(misi(i))
    }
}
