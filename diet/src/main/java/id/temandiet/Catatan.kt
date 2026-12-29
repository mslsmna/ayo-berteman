package id.temandiet

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

class Ukur(val tanggal: LocalDate, val nilai: Double)
class LogHari(val air: Int, val makan: Set<Int>, val gerak: Boolean) { val aktif get() = gerak || makan.isNotEmpty() }

/** Tempat teks catatan disimpan. */
interface Simpanan { fun baca(): String?; fun tulis(t: String) }
private class SimpananHp(ctx: Context) : Simpanan { private val s = ctx.getSharedPreferences("catatan", Context.MODE_PRIVATE); override fun baca() = s.getString("S", null); override fun tulis(t: String) = s.edit().putString("S", t).apply() }

/** Semua yang dicatat pemakai. Disimpan sebagai satu teks JSON dengan susunan yang sama seperti versi web. */
class Catatan(private val simpanan: Simpanan, awal: String) {
    constructor(ctx: Context, awal: String) : this(SimpananHp(ctx), awal)
    private val kosong = awal
    private var s = simpanan.baca()?.let { urai(it) } ?: JSONObject(awal)
    /** Naik tiap ada perubahan, supaya layar yang membaca catatan ikut digambar ulang. */
    var versi by mutableIntStateOf(0); private set
    var saatBerubah: () -> Unit = {}
    private fun baca(): JSONObject { versi; return s }
    private inline fun ubah(kerja: (JSONObject) -> Unit) { kerja(s); simpanan.tulis(s.toString()); versi++; saatBerubah() }
    private fun wadah(k: String) = s.optJSONObject(k) ?: JSONObject().also { s.put(k, it) }

    fun profil(k: String) = baca().getJSONObject("profil").ada(k)
    val beratAwal get() = angka(profil("bb")).takeIf { it > 0 } ?: 0.0
    val target get() = angka(profil("target"))
    val laki get() = profil("jk") != "P"
    val tema: String get() = baca().ada("theme").ifEmpty { "otomatis" }
    fun aturTema(t: String) = ubah { it.put("theme", t) }

    private fun ukuran(k: String, satuan: String): List<Ukur> = baca().optJSONArray(k)?.obj { Ukur(LocalDate.parse(it.getString("t")), it.getDouble(satuan)) }?.sortedBy { it.tanggal } ?: emptyList()
    val berat get() = ukuran("bb", "kg")
    val pinggang get() = ukuran("lp", "cm")
    private fun tambahUkuran(k: String, satuan: String, v: Double) = ubah { sisipUkuran(it, k, satuan, v) }
    private fun sisipUkuran(o: JSONObject, k: String, satuan: String, v: Double) {
        val t = hariIni().toString(); val baru = JSONArray()
        o.optJSONArray(k)?.obj { it }?.filter { it.getString("t") != t }?.forEach { baru.put(it) }
        o.put(k, baru.put(JSONObject().put("t", t).put(satuan, v)))
    }
    /** Salah ketik seperti 9 atau 900 ditolak. */
    fun catatBerat(teks: String): Boolean = angka(teks).let { v -> (v > 20 && v < 400).also { if (it) tambahUkuran("bb", "kg", v) } }
    fun catatPinggang(teks: String): Boolean = angka(teks).let { v -> (v > 40 && v < 250).also { if (it) tambahUkuran("lp", "cm", v) } }
    val beratKini get() = berat.lastOrNull()?.nilai ?: beratAwal

    /* ---- profil dan budget yang diisi sendiri ---- */
    /** Riwayat profil yang disimpan pemakai. Kosong berarti belum pernah diubah, jadi yang berlaku angka program. */
    val setelan: List<Setelan> get() = baca().optJSONArray("ubah")?.obj { try { Setelan.dari(it) } catch (e: Exception) { null } }?.filterNotNull()?.sortedBy { it.tanggal } ?: emptyList()
    /** Profil yang berlaku sekarang, dengan berat dari timbangan terakhir. */
    val profilKini: Setelan get() = setelan.lastOrNull().let { s -> val b = s?.badan ?: Badan(angka(profil("tb")), 0.0, angka(profil("umur")).toInt(), laki); Setelan(hariIni(), b.copy(berat = beratKini), s?.target ?: target, s?.nggak ?: emptyList()) }
    /** Berat yang diganti dicatat sebagai timbangan hari ini. Rencana belanja yang belum lewat dihitung ulang. */
    fun simpanProfil(x: Setelan) { val ganti = kotlin.math.abs(x.badan.berat - beratKini) > .04; val lama = setelan.filter { it.tanggal != x.tanggal }
        ubah { o -> o.put("ubah", JSONArray().also { a -> (lama + x).forEach { a.put(it.json()) } }); if (ganti) sisipUkuran(o, "bb", "kg", x.badan.berat); bukaBeku(o, x.tanggal)
            o.getJSONObject("profil").put("tb", rapi(x.badan.tinggi)).put("umur", "${x.badan.umur}").put("jk", if (x.badan.laki) "L" else "P").put("target", if (x.target > 0) rapi(x.target) else "") } }
    private fun rapi(v: Double) = koma(v).replace(',', '.')
    private fun peta(k: String): Map<String, String> = baca().optJSONObject(k)?.let { o -> o.kunci().associateWith { o.get(it).toString() } } ?: emptyMap()
    /** Budget per bulan belanja, menurut tanggal mulainya. */
    val budget: Map<String, Int> get() = peta("budgetBulan").mapNotNull { (k, v) -> v.toIntOrNull()?.takeIf { it > 0 }?.let { k to it } }.toMap()
    fun aturBudget(mulai: LocalDate, rupiah: Int) = ubah { wadah("budgetBulan").put("$mulai", rupiah); bukaBeku(it, mulai) }
    /** Barang yang nggak dapat waktu belanja dan diganti bahan lain. Null berarti kembali ke barang aslinya. */
    fun aturGantiBarang(kunci: String, nama: String?) = ubah { val o = wadah("gantiBeli"); if (nama == null) o.remove(kunci) else o.put(kunci, nama) }
    fun gantiBarang(kunci: String): String? = baca().optJSONObject("gantiBeli")?.ada(kunci)?.takeIf { it.isNotEmpty() }
    /** Rencana lauk bulan yang belanjanya sudah jalan, supaya harga atau budget baru tidak mengubah yang sudah dibeli. */
    private val beku: Map<String, Rencana> get() = baca().optJSONObject("rencana")?.let { o -> o.kunci().associateWith { k -> o.getJSONObject(k).let { r -> Rencana(r.getJSONArray("l").let { l -> List(l.length()) { l.getInt(it) } }, r.optInt("m")) } } } ?: emptyMap()
    fun bekukan(mulai: LocalDate, r: Rencana) = ubah { wadah("rencana").put("$mulai", JSONObject().put("l", JSONArray(r.lauk)).put("m", r.murah)) }
    private fun bukaBeku(o: JSONObject, sejak: LocalDate) { val x = o.optJSONObject("rencana") ?: return; x.kunci().filter { it >= "$sejak" }.forEach { x.remove(it) } }
    val keadaan: Keadaan get() = Keadaan(setelan, berat, beratAwal, budget, peta("harga").mapNotNull { (k, v) -> bulat(v)?.let { k to it } }.toMap(), peta("gantiBeli"), beku)
    /** Berubah kalau ada isian yang menentukan menu dan belanja. Centang dan catatan harian tidak ikut. */
    val kunciKeadaan: String get() = kunciRencana + baca().opt("gantiBeli")
    /** Yang menentukan rencana lauk sebulan. Barang yang ditukar waktu belanja tidak mengubahnya. */
    val kunciRencana: String get() = baca().let { o -> listOf("ubah", "bb", "budgetBulan", "harga", "rencana").joinToString("|") { "${o.opt(it)}" } + profil("bb") }

    fun log(t: LocalDate): LogHari {
        val l = baca().optJSONObject("log")?.optJSONObject(t.toString()) ?: return LogHari(0, emptySet(), false)
        val d = l.optJSONObject("done")
        return LogHari(l.optInt("air"), d?.kunci()?.filter { it.startsWith("p") && d.optBoolean(it) }?.mapNotNull { it.drop(1).toIntOrNull() }?.toSet() ?: emptySet(), l.optBoolean("gerak"))
    }
    private fun ubahHari(kerja: (JSONObject) -> Unit) = ubah {
        val semua = wadah("log"); val t = hariIni().toString()
        val l = semua.optJSONObject(t) ?: JSONObject().put("air", 0).put("done", JSONObject()).put("gerak", false).also { b -> semua.put(t, b) }
        kerja(l)
    }
    /** Yang dimakan ikut disimpan, supaya catatan hari itu tidak berubah walau menunya kemudian menyesuaikan. */
    fun centangMakan(i: Int, ya: Boolean, isi: Makan? = null) = ubahHari { l ->
        (l.optJSONObject("done") ?: JSONObject().also { l.put("done", it) }).put("p$i", ya)
        val m = l.optJSONObject("menu") ?: JSONObject().also { l.put("menu", it) }
        if (!ya) m.remove("$i") else if (isi != null) m.put("$i", JSONObject().put("l", isi.label).put("j", isi.judul).put("k", isi.kkal).put("p", isi.protein).put("c", isi.karbo).put("f", isi.lemak).put("n", isi.catatan).put("t", isi.jenis).put("r", isi.resep ?: -1).put("o", isi.pokok).put("s", isi.sayur).put("b", isi.bekal).put("g", isi.pengganti))
    }
    fun makanTersimpan(t: LocalDate, i: Int): Makan? = baca().optJSONObject("log")?.optJSONObject(t.toString())?.optJSONObject("menu")?.optJSONObject("$i")?.let { Makan(it.ada("l"), it.ada("j"), it.optInt("k"), it.optInt("p"), it.optInt("c"), it.optInt("f"), it.ada("n"), it.ada("t"), it.optInt("r").takeIf { r -> r >= 0 }, it.ada("o"), it.ada("s"), it.optBoolean("b"), it.ada("g")) }
    /** Menu yang ditukar sendiri oleh pemakai: nomor resep, atau nomor pilihan untuk sarapan dan snack. */
    fun tukar(t: LocalDate, i: Int): Int? = baca().optJSONObject("tukar")?.let { o -> if (o.has("$t:$i")) o.optInt("$t:$i") else null }
    fun aturTukar(t: LocalDate, i: Int, pilihan: Int?) = ubah { val o = wadah("tukar"); if (pilihan == null) o.remove("$t:$i") else o.put("$t:$i", pilihan) }
    fun aturAir(gelas: Int) = ubahHari { it.put("air", gelas.coerceIn(0, AIR_MAKS)) }
    fun aturGerak(ya: Boolean) = ubahHari { it.put("gerak", ya) }

    fun cek(k: String) = baca().optJSONObject("cek")?.optBoolean(k) ?: false
    /** Null berarti belum pernah disentuh, beda dengan sengaja tidak dicentang. */
    fun cekAda(k: String): Boolean? = baca().optJSONObject("cek")?.let { if (it.has(k)) it.optBoolean(k) else null }
    /** Memindahkan centang dari kunci lama yang memakai nomor urut. */
    fun pindahCek(peta: Map<String, String>) { val c = s.optJSONObject("cek") ?: return; if (c.kunci().any { it in peta }) ubah { peta.forEach { (a, b) -> if (c.has(a)) { if (c.optBoolean(a)) c.put(b, true); c.remove(a) } } } }
    fun aturCek(k: String, ya: Boolean) = ubah { wadah("cek").put(k, ya) }
    /** Mencentang satu daftar sekaligus, atau mengembalikannya seperti belum disentuh. */
    fun centangSemua(daftar: List<String>, ya: Boolean) = ubah { val c = wadah("cek"); daftar.forEach { if (ya) c.put(it, true) else c.remove(it) } }
    fun hapusCek(awalan: String) = ubah { val c = wadah("cek"); c.kunci().filter { it.startsWith(awalan) }.forEach { c.remove(it) } }

    fun harga(k: String): Int? = baca().optJSONObject("harga")?.ada(k)?.let { bulat(it) }
    fun aturHarga(k: String, teks: String) = ubah { val h = wadah("harga"); val v = bulat(teks); if (v == null) h.remove(k) else h.put(k, v.toString()) }
    fun sisaOnline(id: String): Double? = baca().optJSONObject("online")?.ada(id)?.takeIf { it.isNotBlank() }?.let { angka(it) }
    fun tanggalOnline(id: String): LocalDate? = baca().optJSONObject("onlineSet")?.ada(id)?.takeIf { it.isNotEmpty() }?.let { LocalDate.parse(it) }
    fun aturOnline(id: String, teks: String, sejak: LocalDate) = ubah { wadah("online").put(id, teks); wadah("onlineSet").put(id, sejak.toString()) }

    fun alat(id: String) = baca().optJSONObject("alat")?.optBoolean(id) ?: false
    fun aturAlat(id: String, ya: Boolean) = ubah { wadah("alat").put(id, ya) }
    val alatLain get() = baca().optJSONArray("alatLain")?.teks() ?: emptyList()
    fun aturAlatLain(daftar: List<String>) = ubah { o -> o.put("alatLain", JSONArray().also { a -> daftar.forEach { x -> a.put(x) } }) }
    val kondisi: List<String> get() { val k = baca().optJSONObject("kondisi") ?: return emptyList(); return KONDISI.keys.filter { k.optBoolean(it) }.map { KONDISI.getValue(it) } + listOfNotNull(k.ada("lain").trim().takeIf { it.isNotEmpty() }?.let { "Soal kondisi yang kamu tulis ($it), tanya puskesmas apakah menunya perlu disesuaikan." }) }

    fun cadangan() = baca().toString()
    fun pulihkan(teks: String): Boolean { val b = urai(teks.trim()) ?: return false; ubah { s = b }; return true }
    fun hapusCatatan() { val kini = beratKini; ubah { if (it.optJSONArray("ubah")?.length() ?: 0 > 0) it.getJSONObject("profil").put("bb", rapi(kini)); it.put("bb", JSONArray()).put("lp", JSONArray()).put("log", JSONObject()).put("cek", JSONObject()) } }
    fun hapusSemua() { ubah { s = JSONObject(kosong) } }

    private fun urai(t: String): JSONObject? = try {
        JSONObject(t).takeIf { it.optJSONArray("bahan") != null && it.optJSONObject("profil") != null && it.optJSONArray("bb") != null && it.optJSONObject("jadwal") != null }
            ?.also { o -> listOf("bb" to "kg", "lp" to "cm").forEach { (k, u) -> o.optJSONArray(k)?.obj { LocalDate.parse(it.getString("t")); it.getDouble(u) } } }
    } catch (e: Exception) { null }

    companion object {
        const val AIR_TARGET = 10
        const val AIR_MAKS = 12
        private val KONDISI = mapOf(
            "rokok" to "Kalau ada kebiasaan rokok setelah makan, coba ganti dengan jalan 5 menit atau minum air dulu. Kalau suatu saat mau berhenti, puskesmas bisa bantu. Pelan-pelan juga nggak apa-apa.",
            "maag" to "Buat maag: jangan telat makan, porsi kecil tapi teratur. Pedas dabu-dabu dan asam kuahnya dikurangi.",
            "ht" to "Buat darah tinggi: garam dikurangi, perbanyak ikan segar dan sayur. Tetap cek tensi di puskesmas.",
            "dm" to "Buat gula darah tinggi: sebaiknya konsultasi dulu ke dokter atau puskesmas, karena porsi makanan pokok dan buah manis perlu diatur.",
            "lutut" to "Buat lutut atau sendi: squat-nya dangkal saja, dan perbanyak jalan kaki di jalan rata.",
        )
    }
}

/** Membaca angka gaya Indonesia: "1.250.000", "89,5", atau "89.5". */
fun angka(teks: String): Double {
    var t = teks.filter { it.isDigit() || it == '.' || it == ',' }
    if (',' in t) t = t.replace(".", "").replace(',', '.') else if (Regex("\\d{1,3}(\\.\\d{3})+").matches(t)) t = t.replace(".", "")
    return Regex("^\\d*\\.?\\d*").find(t)?.value?.toDoubleOrNull() ?: 0.0
}
/** Harga dalam rupiah: bilangan bulat, atau null kalau kosong dan tidak masuk akal. */
fun bulat(teks: String): Int? = teks.filter { it.isDigit() }.take(9).toIntOrNull()?.takeIf { it in 1..10_000_000 }
