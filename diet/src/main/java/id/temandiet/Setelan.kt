package id.temandiet

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Isi profil yang disimpan pada satu tanggal. Riwayatnya disimpan semua, karena tiap perubahan punya tanggal mulainya sendiri. */
class Setelan(val tanggal: LocalDate, val badan: Badan, val target: Double, val nggak: List<String> = emptyList()) {
    fun json(): JSONObject = JSONObject().put("t", tanggal.toString()).put("tb", badan.tinggi).put("bb", badan.berat).put("umur", badan.umur).put("jk", if (badan.laki) "L" else "P").put("hamil", badan.hamil).put("target", target).put("nggak", JSONArray(nggak))
    companion object { fun dari(o: JSONObject) = Setelan(LocalDate.parse(o.getString("t")), Badan(o.getDouble("tb"), o.getDouble("bb"), o.getInt("umur"), o.getString("jk") != "P", o.optBoolean("hamil")), o.optDouble("target", 0.0), o.optJSONArray("nggak")?.teks().orEmpty()) }
}

/** Semua isian pemakai yang menentukan menu dan belanja. Bisa dibuat tanpa disimpan, supaya hasilnya kelihatan sebelum tombol Simpan ditekan. */
class Keadaan(val setelan: List<Setelan>, berat: List<Ukur>, val beratAwal: Double, val budget: Map<String, Int> = emptyMap(), val harga: Map<String, Int> = emptyMap(),
    /** Barang yang ditukar waktu belanja: kunci centangnya ke nama penggantinya. */
    val ganti: Map<String, String> = emptyMap(),
    /** Rencana lauk bulan yang belanjanya sudah lewat, supaya harga baru tidak mengubah yang sudah dibeli. */
    val beku: Map<String, Rencana> = emptyMap()) {
    val berat = berat.sortedBy { it.tanggal }
    fun dengan(s: Setelan) = Keadaan(setelan.filter { it.tanggal != s.tanggal } + s, berat.filter { it.tanggal != s.tanggal } + Ukur(s.tanggal, s.badan.berat), beratAwal, budget, harga, ganti, beku)
    fun dengan(bulan: LocalDate, rupiah: Int) = Keadaan(setelan, berat, beratAwal, budget + ("$bulan" to rupiah), harga, ganti, beku - "$bulan")
}

private val KELOMPOK_KATA = mapOf("ikan" to listOf("ikan", "tuna", "cakalang", "sarden", "teri"), "pedas" to listOf("cabai"), "seafood" to listOf("ikan", "tuna", "cakalang", "sarden", "teri", "udang", "cumi"), "daging" to listOf("daging", "sapi"))
private fun kataBarang(t: String) = t.lowercase().split(Regex("[^a-z]+")).filter { it.isNotEmpty() }
/** "Udang" kena "Udang beku", tapi "kol" tidak kena "Kakao". Susu kedelai bukan susu. */
fun kenaPantangan(barang: String, pantangan: String): Boolean { val b = kataBarang(barang); val x = kataBarang(pantangan); if (x.isEmpty()) return false
    x.singleOrNull()?.let { s -> KELOMPOK_KATA[s]?.let { g -> return b.any { it in g } }; if (s == "susu") return "susu" in b && "kedelai" !in b }
    return x.all { it in b } }
