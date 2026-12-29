package id.temandiet

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Menu yang dibagi ke HP lain. Yang ikut cuma yang disebut di daftar di bawah: menu, resep, belanja, dan cara menyimpannya.
 * Bagian lain (berat, target, budget, jadwal, latihan, catatan) tidak pernah masuk, termasuk bagian baru yang belum dikenal.
 */
object BerkasMenu {
    private const val KEPALA = "RANTANG-MENU 1"
    private const val MAKS = 3_000_000
    /** Hari yang tidak akan sampai, jadi barangnya dianggap ada sampai ditandai habis. */
    private const val ADA_TERUS = 100_000
    private val UTUH = listOf("skema", "versi", "minggu1", "minggu2", "oat", "enak", "resep", "ganti", "mirip", "karbo", "sayur", "cadangan", "freezer")
    private val PREP = listOf("beku", "rak", "wadah", "telur", "aman")
    private val TEKS = listOf("rak", "paket", "klip", "sisa", "sayur", "kol", "persiapan")

    private fun JSONObject.pilih(k: List<String>) = JSONObject().also { o -> k.forEach { if (has(it)) o.put(it, get(it)) } }

    fun buat(program: JSONObject): String { val m = program.pilih(UTUH); val belanja = program.getJSONObject("belanja"); val awalBelanja = LocalDate.parse(belanja.getString("mulai"))
        m.put("prep", program.getJSONObject("prep").pilih(PREP)).put("teks", program.getJSONObject("teks").pilih(TEKS)).put("belanja", JSONObject().put("mulai", awalBelanja.toString()).put("daftar", belanja.getJSONArray("daftar")))
        // Jarak ke Senin menu A terdekat, supaya menu A dan B jatuh di minggu yang sama tanpa menyebut tanggal mulai program pengirim.
        m.put("menuA", Math.floorMod(DAYS.between(awalBelanja, LocalDate.parse(program.getJSONObject("awal").getString("mulai"))), 14L).toInt())
        // Cuma nama barang yang dianggap ada di rumah oleh menunya, tanpa jumlah dan tanggal, supaya masakannya tidak langsung diganti di HP penerima.
        val kadang = belanja.getJSONArray("daftar").obj { it }.filter { it.optInt("tiap") == 0 }.flatMap { d -> d.getJSONArray("barang").larik { it.getString(0) } }; m.put("diRumah", JSONArray(program.optJSONObject("stokAwal")?.kunci().orEmpty().filter { it in kadang }))
        val b = ByteArrayOutputStream(); GZIPOutputStream(b).use { it.write(m.toString().toByteArray()) }
        return KEPALA + "\n" + Base64.getEncoder().encodeToString(b.toByteArray()) }

    /** Isi berkas, atau null kalau rusak, terpotong, atau bukan berkas menu Rantang. */
    fun baca(teks: String): JSONObject? = try { val t = teks.trim(); if (t.lineSequence().first().trim() != KEPALA) null else {
        val isi = GZIPInputStream(Base64.getMimeDecoder().decode(t.substringAfter('\n')).inputStream()).use { g -> val o = ByteArrayOutputStream(); val p = ByteArray(8192); while (true) { val n = g.read(p); if (n < 0) break; o.write(p, 0, n); require(o.size() <= MAKS) }; o.toByteArray() }
        JSONObject(String(isi)).takeIf { m -> listOf("minggu1", "minggu2").all { m.getJSONArray(it).length() == 7 } && m.getJSONObject("resep").getJSONArray("utama").length() > 0 && m.getJSONObject("belanja").getJSONArray("daftar").length() > 0 && m.has("menuA") } } } catch (e: Exception) { null }

    /**
     * Program untuk HP penerima: menu dari berkas, kalori dan budget dari profilnya sendiri, tanpa latihan. Menunya jalan sejak Senin minggu ini, sama dengan
     * yang dimakan pengirim hari itu, dan belanja pertamanya bareng belanja pengirim berikutnya. Kalau `lama` ada, harinya diteruskan.
     */
    fun pasang(menu: JSONObject, hariIni: LocalDate, badan: Badan, target: Double, jatah: Jatah, budget: Int, lama: Program? = null): JSONObject { val p = menu.pilih(UTUH); val asal = LocalDate.parse(menu.getJSONObject("belanja").getString("mulai")); val menuA = asal.plusDays(menu.getLong("menuA"))
        val mulai = lama?.let { LocalDate.parse(it.mulai) }?.takeIf { Math.floorMod(DAYS.between(menuA, it), 7L) == 0L } ?: hariIni.minusDays(Math.floorMod(DAYS.between(menuA, hariIni), 7L))
        val belanja = lama?.let { LocalDate.parse(it.belanjaMulai) }?.takeIf { Math.floorMod(DAYS.between(asal, it), 28L) == 0L } ?: berlaku(hariIni, asal).belanja
        // Minggu pertama di HP ini bisa jatuh di menu B pengirim, jadi urutannya ditukar.
        if (Math.floorMod(DAYS.between(menuA, mulai), 14L) != 0L) { val x = p.get("minggu1"); p.put("minggu1", p.get("minggu2")).put("minggu2", x) }
        val lemak = jatah.kkal * .28 / 9; val dari = ceil(badan.berat).toInt(); val turun = jatah.tahan == null && jatah.turun > 0 && target > 0 && target < badan.berat; val ke = if (turun) target.toInt() else dari; val laju = if (turun) jatah.turun else .1
        p.put("fase", JSONArray().put(JSONObject().put("nama", "Fase 1").put("dari", dari).put("ke", ke).put("kcal", jatah.kkal).put("p", jatah.protein).put("c", ((jatah.kkal - jatah.protein * 4 - lemak * 9) / 4).roundToInt()).put("f", lemak.roundToInt()).put("laju", laju).put("minggu", ceil((dari - ke) / laju).toInt())))
        p.put("belanja", JSONObject().put("mulai", belanja.toString()).put("daftar", menu.getJSONObject("belanja").getJSONArray("daftar")).put("kunciLama", JSONObject()))
        p.put("prep", menu.getJSONObject("prep").pilih(PREP).put("langkah", JSONArray()).put("malam", JSONArray()).put("mulai", JSONArray()).put("rabu", ""))
        p.put("teks", menu.getJSONObject("teks").pilih(TEKS).also { t -> listOf("latihan", "fase", "hindari", "lewat").forEach { t.put(it, "") } })
        p.put("jamMakan", JSONObject().also { o -> listOf("A" to 0, "B" to 4, "S" to 5, "M" to 6).forEach { (k, i) -> val n = p.getJSONArray("minggu1").getJSONObject(i).getJSONArray("meals").length(); o.put(k, JSONArray(jamBawaan(n))) } })
        listOf("aturan", "damage", "kebiasaan").forEach { p.put(it, JSONArray()) }; p.put("jadwal", JSONObject().also { o -> listOf("A", "B", "S", "M").forEach { o.put(it, JSONArray()) } })
        p.put("latihan", JSONObject()).put("latihan_jadwal", JSONArray().also { a -> listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu").forEach { a.put(JSONArray().put(it).put("")) } })
        p.put("gerak", JSONObject().put("langkah", "").put("skipping", "").put("deload", "").put("stop", JSONArray())); p.put("stokAwal", JSONObject().also { o -> menu.optJSONArray("diRumah")?.teks().orEmpty().forEach { o.put(it, ADA_TERUS) } }).put("online", JSONObject().put("kirim", 14).put("items", JSONArray()))
        val catatan = JSONObject().put("profil", JSONObject().put("bb", badan.berat.toString()).put("tb", badan.tinggi.toString()).put("umur", badan.umur.toString()).put("jk", if (badan.laki) "L" else "P").put("target", if (target > 0) target.toString() else "").also { o -> listOf("pinggang", "leher", "pinggul", "lemak").forEach { o.put(it, "") } })
            .put("bahan", JSONArray()).put("bb", JSONArray()).put("jadwal", JSONObject()).put("log", JSONObject()).put("kondisi", JSONObject()).put("alat", JSONObject()).put("prog", true)
        return p.put("tanpaKode", true).put("awal", JSONObject().put("mulai", mulai.toString()).put("budget", budget).put("catatan", catatan)) }

    private fun jamBawaan(n: Int) = when (n) { 3 -> listOf("07.00", "12.30", "19.00"); 4 -> listOf("07.00", "12.30", "15.30", "19.00"); 5 -> listOf("07.00", "10.00", "12.30", "15.30", "19.00"); else -> List(n) { "%02d.00".format(7 + it * 12 / maxOf(1, n - 1)) } }
}
