package id.temandiet

import org.json.JSONArray
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Satu bahan pasar: cara belinya, harga perkiraannya, dan gizinya per 100 g mentah yang sudah dibersihkan (kkal, protein, karbo, lemak).
 * `isi` gram dalam satu satuan jual, `langkah` pembelian terkecil, `bersih` bagian yang bisa dimakan, `gantinya` bahan lain yang bisa digantikan di resep yang sama.
 * `lama` berarti sudah ada di program sebelum 1.16, jadi harganya memakai harga di program.
 */
class Bahan(val nama: String, val kelompok: String, val satuan: String, val isi: Int, val langkah: Double, val harga: Int, val bersih: Double, val gizi: List<Double>, val kadang: Boolean, val lama: Boolean, val gantinya: List<String>, val cara: String)
class Beli(val banyak: Double, val harga: Int)

/** Kata yang cuma menjelaskan barang, jadi "Ayam fillet dada beku" di program sama dengan "Ayam fillet" di sini. */
private val PENJELAS = setOf("dada", "beku", "kemasan", "plain", "segar", "tawar", "uht", "ayam", "kampung", "merah", "besar")

/** Daftar bahan bawaan aplikasi, dimuat sekali sebelum programnya dibuka. */
object Pasar { @Volatile var daftar = DaftarBahan("[]"); private set
    fun muat(ctx: android.content.Context) { if (daftar.semua.isEmpty()) daftar = DaftarBahan(ctx.assets.open("bahan.json").bufferedReader().use { it.readText() }) } }

/** Daftar bahan terbuka (assets/bahan.json). Isinya bukan data pribadi, dan semua harganya perkiraan sampai diubah pemakai. */
class DaftarBahan(isi: String) {
    val semua: List<Bahan> = JSONArray(isi).let { a -> List(a.length()) { i -> a.getJSONObject(i).let { o ->
        Bahan(o.getString("nama"), o.getString("kelompok"), o.getString("satuan"), o.getInt("isi"), o.getDouble("langkah"), o.getInt("harga"), o.getDouble("bersih"), o.getJSONArray("gizi").let { g -> List(g.length()) { g.getDouble(it) } },
            o.optBoolean("kadang"), o.optBoolean("lama"), o.optJSONArray("gantinya")?.let { g -> List(g.length()) { g.getString(it) } }.orEmpty(), o.optString("cara")) } } }

    private fun kata(t: String) = t.lowercase().replace(Regex("\\(.*?\\)"), "").trim().split(Regex("\\s+"))
    /** Nama terpanjang yang cocok, asal kata sisanya cuma penjelas. "Jeruk nipis" bukan "Jeruk". */
    fun cari(nama: String): Bahan? = synchronized(ketemu) { if (nama in ketemu) ketemu[nama] else { val k = kata(nama); semua.zip(kataSemua).filter { (_, x) -> k.size >= x.size && k.subList(0, x.size) == x && k.drop(x.size).all { it in PENJELAS } }.map { it.first }.maxByOrNull { it.nama.length }.also { ketemu[nama] = it } } }
    private val kataSemua = semua.map { kata(it.nama) }
    /** Hasil pencarian diingat, karena hitungan budget menanyakan nama yang sama ribuan kali. */
    private val ketemu = HashMap<String, Bahan?>()

    /** Berapa gram pengganti yang setara: lauk menurut protein, sayur sama berat, sisanya menurut kalori. Dibulatkan ke 10 g. */
    fun setara(dari: Bahan, ke: Bahan, gram: Int): Int = when (dari.kelompok) { "laut", "lauk" -> gram * dari.gizi[1] / ke.gizi[1]; "hijau", "sayur" -> gram.toDouble(); else -> gram * dari.gizi[0] / ke.gizi[0] }.let { (it / 10).roundToInt() * 10 }

    /** Lauk cuma diganti yang cocok dengan resepnya. Bahan lain diganti yang sekelompok. */
    fun pengganti(nama: String, boleh: (String) -> Boolean = { true }): List<Bahan> { val a = cari(nama) ?: return emptyList()
        return semua.filter { it !== a && boleh(it.nama) && if (a.kelompok == "laut" || a.kelompok == "lauk") a.nama in it.gantinya else it.kelompok == a.kelompok } }

    /** Belanja untuk sekian gram bersih, dibulatkan naik ke ukuran jualnya. */
    fun beli(b: Bahan, gram: Double, harga: Int = b.harga): Beli { val n = ceil(gram / (b.isi * b.bersih) / b.langkah - 1e-9).coerceAtLeast(0.0) * b.langkah; return Beli(n, (n * harga).roundToInt()) }
}
