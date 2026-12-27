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
        val baru = Resep(r.judul, r.porsi, o.optString("waktu").ifEmpty { r.waktu }, bahan, langkah, r.pasangan, r.simpan, r.catatan, gizi, butuh, r.kelompok, r.utama, letak.toString(), r.isi, r.gram, cara)
        return Resep(r.judul, r.porsi, baru.waktu, bahan, langkah, r.pasangan, r.simpan, r.catatan, gizi, butuh, r.kelompok, r.utama, baru.tempat, sesuaikan(r.isi, baru), r.gram, cara)
    }

    private val GRAM_KOTAK = mapOf("sambal rica" to 20, "sambal tomat" to 25, "bumbu kuning" to 30)
    /** Jumlah kotak sambal dan bumbu beku di resep: {"sambal rica" ke 3}. */
    private fun kotak(r: Resep): Map<String, Int> = r.bahan.mapNotNull { b -> val x = b.lowercase(); val polos = x.removePrefix("+ ").replace(Regex("^\\d+ kotak "), "")
        val jenis = GRAM_KOTAK.keys.firstOrNull { polos.startsWith(it) } ?: return@mapNotNull null; Regex("(\\d+) kotak").find(x)?.groupValues?.get(1)?.toInt()?.let { jenis to it } }.toMap()

    /** Tulisan lama di bagian terkunci (isi plastik, wadah bumbu) disamakan dengan jumlah kotak di resep yang dirinci. */
    fun sesuaikan(t: String, r: Resep): String { val k = kotak(r); if (k.isEmpty() || t.isEmpty()) return t
        var s = Regex("(\\d+) kotak (es )?(sambal rica|sambal tomat|bumbu kuning)", RegexOption.IGNORE_CASE).replace(t) { m -> k[m.groupValues[3].lowercase()]?.let { "$it kotak ${m.groupValues[2]}${m.groupValues[3]}" } ?: m.value }
        if (k.size == 1) { val (jenis, n) = k.entries.first(); s = Regex("(sambal|bumbu)( \\(kotak es\\))? (\\d+) g", RegexOption.IGNORE_CASE).replace(s) { m -> "${m.groupValues[1]}${m.groupValues[2]} ${n * GRAM_KOTAK.getValue(jenis)} g" } }
        return s }

    /** Baris wadah bumbu yang menyebut nama resep ikut disamakan dengan resep itu. */
    fun sesuaikan(p: Poin, resep: List<Resep>): Poin { val r = resep.firstOrNull { x -> val j = kalimat(x.judul).lowercase(); j.length > 4 && (j in p.pendek.lowercase() || j in p.lengkap.lowercase()) } ?: return p
        return Poin(sesuaikan(p.pendek, r), sesuaikan(p.lengkap, r), p.awal) }

    /** Baris "Bawang merah" cuma ikut kelompok barang bawang merah, bukan bawang putih yang tadinya satu baris. */
    private fun saring(g: List<List<String>>, t: String): List<List<String>> { val n = pisahTakaran(t).first.lowercase().substringBefore(',').trim()
        return g.filter { k -> k.any { val x = it.lowercase(); n.contains(x) || x.contains(n) } }.ifEmpty { g } }
}
