package id.temandiet

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Rincian resep: tiap bahan punya takaran sendiri dan langkahnya lengkap, sampai cara mencicip di akhir.
 * Resep bukan data pribadi, jadi berkasnya terbuka (assets/resep-rinci.json) dan dicocokkan ke program lewat judul.
 * Tiap baris rincian menunjuk baris bahan asli lewat awalannya ("a"), supaya letak bahan dan bahan pengganti tetap ikut.
 */
object Rinci {
    @Volatile private var isi: Map<String, JSONObject>? = null

    fun muat(ctx: Context) { if (isi != null) return
        isi = try { JSONArray(ctx.assets.open("resep-rinci.json").bufferedReader().use { it.readText() }).obj { it }.associateBy { kunci(it.getString("judul")) } } catch (e: Exception) { emptyMap() } }

    /** "Sambal Rica Dasar (batch 2 minggu)" dan "Sambal Rica Dasar" dianggap resep yang sama. */
    fun kunci(judul: String) = judul.lowercase().substringBefore('(').filter { it.isLetter() }

    fun terapkan(r: Resep): Resep { val o = isi?.get(kunci(r.judul)) ?: return r; return try { gabung(r, o) } catch (e: Exception) { r } }

    private fun polos(t: String) = t.lowercase().replace(Regex("^\\+ \\d+ \\S+ "), "").trim()

    private fun gabung(r: Resep, o: JSONObject): Resep {
        val buang = o.optJSONArray("buang")?.teks().orEmpty().map { it.lowercase() }
        val adaLetak = r.tempat.isNotEmpty()
        val bahan = mutableListOf<String>(); val cara = mutableListOf<String>(); val butuh = mutableListOf<List<List<String>>>(); val letak = StringBuilder(); val dipakai = mutableSetOf<Int>()
        fun tambah(t: String, c: String, i: Int?, pilah: Boolean = true) { bahan += t; cara += c; if (adaLetak) letak.append(i?.let { r.tempat.getOrNull(it) } ?: 's')
            butuh += i?.let { r.butuh.getOrElse(it) { emptyList() } }?.let { if (pilah) saring(it, t) else it } ?: emptyList() }
        o.getJSONArray("bahan").obj { it }.forEach { b ->
            val a = b.optJSONArray("a")?.teks().orEmpty()
            val i = a.firstNotNullOfOrNull { p -> r.bahan.indices.firstOrNull { polos(r.bahan[it]).startsWith(polos(p)) } }
            if (i != null) dipakai += i
            val t = b.optString("t").ifEmpty { i?.let { r.bahan[it] } ?: "" }
            if (t.isNotEmpty()) tambah(t, b.optString("c"), i)
        }
        // Baris asli yang belum disebut tetap tampil apa adanya, kecuali yang memang dibuang (misalnya bahan yang nggak ada di Morotai).
        r.bahan.forEachIndexed { i, x -> if (i !in dipakai && buang.none { x.lowercase().startsWith(it) }) tambah(x, "", i, pilah = false) }
        val langkah = o.optJSONArray("langkah")?.teks()?.takeIf { it.isNotEmpty() } ?: r.langkah
        val gizi = o.optJSONArray("mac")?.let { m -> List(m.length()) { m.getInt(it) } }?.takeIf { it.size == 4 } ?: r.gizi
        return Resep(r.judul, r.porsi, o.optString("waktu").ifEmpty { r.waktu }, bahan, langkah, r.pasangan, r.simpan, r.catatan, gizi, butuh, r.kelompok, r.utama, letak.toString(), r.isi, r.gram, cara)
    }

    /** Baris "Bawang merah" cuma ikut kelompok barang bawang merah, bukan bawang putih yang tadinya satu baris. */
    private fun saring(g: List<List<String>>, t: String): List<List<String>> { val n = pisahTakaran(t).first.lowercase().substringBefore(',').trim()
        return g.filter { k -> k.any { val x = it.lowercase(); n.contains(x) || x.contains(n) } }.ifEmpty { g } }
}
