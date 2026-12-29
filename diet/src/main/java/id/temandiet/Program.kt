package id.temandiet

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.util.zip.GZIPInputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class Fase(val nama: String, val dari: Int, val ke: Int, val kkal: Int, val protein: Int, val karbo: Int, val lemak: Int, val laju: Double, val minggu: Int)
/** Satu kali makan. `pengganti` berisi bahan yang tidak ada kalau menu ini menggantikan rencana semula. */
data class Makan(val label: String, val judul: String, val kkal: Int, val protein: Int, val karbo: Int, val lemak: Int, val catatan: String, val jenis: String = "", val resep: Int? = null, val pokok: String = "", val sayur: String = "", val bekal: Boolean = false, val pengganti: String = "",
    /** Bagian yang dimakan dari porsi resepnya, buat sarapan dan snack. */
    val porsi: Double = 1.0,
    /** Bahan yang dipakai menggantikan bahan utamanya, menurut yang dibeli. */
    val pakai: String = "")
data class HariMenu(val makan: List<Makan>) { val kkal get() = makan.sumOf { it.kkal } }
/** `butuh` sejajar dengan `bahan`: tiap bahan butuh beberapa kelompok barang, dan satu barang per kelompok sudah cukup. */
class Resep(val judul: String, val porsi: String, val waktu: String, val bahan: List<String>, val langkah: List<String>, val pasangan: String, val simpan: String, val catatan: String, val gizi: List<Int>, val butuh: List<List<List<String>>>, val kelompok: String, val utama: List<List<String>>,
    /** Letak tiap bahan: p sudah di plastik, b wadah bumbu beku, v plastik sayur beku, s diambil saat masak. */
    val tempat: String, val isi: String, val gram: Int = 0,
    /** Cara menyiapkan tiap bahan ("iris tipis", "sangrai dulu"), sejajar dengan `bahan`. Kosong kalau nggak ada. */
    val cara: List<String> = emptyList())
class Freezer(val muat: Int, val lain: List<Triple<String, Int, String>>)
/** `mentah` gram sekali makan, `matang` beratnya sesudah dimasak kalau beda. */
class Pokok(val nama: String, val barang: String, val mentah: Int, val matang: Int = mentah)
class Sayur(val nama: String, val barang: String)
class Cadangan(val makan: Makan, val butuh: List<List<String>>)
/** `ganti` nama bahan yang dibeli sebagai penggantinya. `nama` tetap nama aslinya, karena centang dan resepnya memakai itu. */
class Barang(val nama: String, val jumlah: String, val simpan: String, val bagi: String, val kali: Double?, val satuan: String, val hargaAwal: Int, val ganti: String = "") {
    val tampil get() = ganti.ifEmpty { nama }
    fun jumlahkan(n: Double) = if (n == kali) this else Barang(nama, "${koma(n)} ${if (satuan == "item") "buah" else satuan}", simpan, bagi, n, satuan, hargaAwal, ganti)
}
/** Daftar belanja yang berulang tiap `tiap` hari. Nol berarti tidak terjadwal: dibeli kalau lagi ada. */
class JenisBelanja(val id: String, val nama: String, val tiap: Int, val sesudah: Pair<String, List<Poin>>?, val barang: List<Barang>)
class Online(val id: String, val nama: String, val satuan: String, val harian: Double, val awal: Int, val isi: Int, val harga: Int, val ket: String)
class Gerakan(val nama: String, val alat: String, val set: String, val tempo: String, val istirahat: String)
class PaketLatihan(val a: List<Gerakan>, val b: List<Gerakan>, val stepper: String, val progres: String)
/** Kalimat pendek untuk layar, dan versi lengkapnya kalau diketuk. */
class Poin(val pendek: String, val lengkap: String, val awal: String = "")
class Persiapan(val langkah: List<Poin>, val beku: List<Pair<String, List<String>>>, val rak: List<Pair<String, List<String>>>, val malam: List<Triple<String, List<String>, String>>, val rabu: String, val aman: List<Poin>, val mulai: List<Poin>, val wadah: List<Poin>, val telur: String)

/**
 * Isi program: menu, resep, latihan, belanja, jadwal. Program ini milik satu orang, sedangkan kode aplikasinya terbuka,
 * jadi yang ikut di dalam APK hanya versi terkunci (AES-256-GCM). Kuncinya diturunkan dari kode yang diketik sekali di HP.
 */
class Program(val isi: JSONObject) {
    private val j = isi
    /** Program yang disusun dari berkas menu, bukan dibuka dengan kode. Semua angkanya dihitung dari profil, dan tidak ada latihannya. */
    val tanpaKode = j.optBoolean("tanpaKode")
    /** Latihan tidak ikut di berkas menu, jadi tab dan tugas latihannya tidak ditampilkan. */
    val adaLatihan get() = latihan.isNotEmpty()
    val tanpaMenu get() = lauk.isEmpty() || menuA.all { it.makan.isEmpty() }
    val fase = j.getJSONArray("fase").obj { Fase(it.getString("nama"), it.getInt("dari"), it.getInt("ke"), it.getInt("kcal"), it.getInt("p"), it.getInt("c"), it.getInt("f"), it.getDouble("laju"), it.getInt("minggu")) }
    val menuA = menu(j.getJSONArray("minggu1")); val menuB = menu(j.getJSONArray("minggu2"))
    val aturan = j.getJSONArray("aturan").poin(); val oat = j.getJSONArray("oat").teks(); val enak = j.getJSONArray("enak").teks()
    val acara = j.getJSONArray("damage").pasangDaftar()
    val kebiasaan = j.getJSONArray("kebiasaan").larik { it.getString(0) to it.getJSONArray(1).poin() }
    val jadwal = j.getJSONObject("jadwal").let { o -> o.kunci().associateWith { k -> o.getJSONArray(k).poinJam() } }
    val jadwalLatihan = j.getJSONArray("latihan_jadwal").pasang()
    val latihan = j.getJSONObject("latihan").let { o -> o.kunci().associateWith { k -> o.getJSONObject(k).let { PaketLatihan(gerakan(it.getJSONArray("A")), gerakan(it.getJSONArray("B")), it.getString("Stepper"), it.getString("Progres")) } } }
    val gerak = j.getJSONObject("gerak").let { g -> listOf("Langkah harian" to g.getString("langkah"), "Skipping" to g.getString("skipping"), "Minggu ringan" to g.getString("deload")) }
    val berhenti = j.getJSONObject("gerak").getJSONArray("stop").teks()
    val sambal = resep(j, "sambal"); val lauk = resep(j, "utama"); val minuman = resep(j, "minuman")
    val belanja = j.getJSONObject("belanja").getJSONArray("daftar").obj { g -> JenisBelanja(g.getString("id"), g.getString("nama"), g.getInt("tiap"), if (g.isNull("sesudah")) null else g.getJSONArray("sesudah").let { it.getString(0) to it.getJSONArray(1).poin() }, barang(g.getJSONArray("barang"))) }
    val belanjaMulai: String = j.getJSONObject("belanja").getString("mulai")
    /** Kunci centang dari versi 1.3 ke bawah, yang memakai nomor urut barang. */
    val kunciLama = j.getJSONObject("belanja").getJSONObject("kunciLama").let { o -> o.kunci().associateWith { o.getString(it) } }
    val jamMakan = j.getJSONObject("jamMakan").let { o -> o.kunci().associateWith { o.getJSONArray(it).teks() } }
    val stokAwal = j.getJSONObject("stokAwal").let { o -> o.kunci().associateWith { o.getInt(it) } }
    val ganti = j.getJSONObject("ganti").let { o -> o.kunci().associateWith { o.getJSONArray(it).pasang() } }
    val mirip = j.getJSONObject("mirip").let { o -> o.kunci().associateWith { o.getJSONArray(it).teks() } }
    val pokok = j.getJSONArray("karbo").obj { Pokok(it.getString("nama"), it.getString("barang"), it.getInt("mentah"), Regex("(\\d+) g matang").find(it.ada("porsi"))?.groupValues?.get(1)?.toInt() ?: it.getInt("mentah")) }
    val sayur = j.getJSONArray("sayur").obj { Sayur(it.getString("nama"), it.getString("barang")) }
    val cadangan = j.getJSONObject("cadangan").let { o -> o.kunci().associateWith { k -> o.getJSONArray(k).obj { Cadangan(Makan("", rapi(it.getString("judul")), it.getInt("kcal"), it.getInt("p"), it.getInt("c"), it.getInt("f"), it.ada("note"), k), it.getJSONArray("butuh").larik { g -> g.teks() }) } } }
    /** Muat freezer dalam kg, dan isi lain selain plastik lauk: nama, gram, dan barang yang harus ada supaya dihitung. */
    val freezer = j.optJSONObject("freezer")?.let { f -> Freezer(f.getInt("muat"), f.getJSONArray("lain").larik { Triple(it.getString(0), it.getInt(1), it.getString(2)) }) }
    val kirimHari = j.getJSONObject("online").getInt("kirim")
    val online = j.getJSONObject("online").getJSONArray("items").obj { Online(it.getString("id"), it.getString("nama"), it.getString("unit"), it.getDouble("harian"), it.getInt("awal"), it.getInt("isi"), it.getInt("harga"), it.getString("ket")) }
    val persiapan = j.getJSONObject("prep").let { p ->
        Persiapan(p.getJSONArray("langkah").poinJam(), p.getJSONArray("beku").pasangDaftar(), p.getJSONArray("rak").pasangDaftar(),
            p.getJSONArray("malam").larik { Triple(it.getString(0), it.getJSONArray(1).teks(), if (it.length() > 2 && !it.isNull(2)) it.getString(2) else "") }, p.getString("rabu"), p.getJSONArray("aman").poin(), p.getJSONArray("mulai").poin(), p.getJSONArray("wadah").poin().map { Rinci.sesuaikan(it, semuaResep) }, p.optString("telur"))
    }
    val teks = j.getJSONObject("teks").let { o -> o.kunci().associateWith { o.getString(it) } }
    val mulai: String = j.getJSONObject("awal").getString("mulai"); val budget = j.getJSONObject("awal").getInt("budget")
    /** Catatan kosong untuk pemasangan pertama, bentuknya sama dengan versi web supaya cadangannya bisa dipindah dua arah. */
    val catatanAwal: String = j.getJSONObject("awal").getJSONObject("catatan").toString()

    private fun rapi(judul: String) = judul.removePrefix("Snack: ").replaceFirstChar { it.uppercase() }
    private fun menu(a: JSONArray) = a.obj { d ->
        HariMenu(d.getJSONArray("meals").obj { m -> Makan(m.getString("lbl"), rapi(m.getString("judul")), m.getInt("kcal"), m.getInt("p"), m.getInt("c"), m.getInt("f"), m.ada("note"), m.getString("jenis"), if (!m.has("resep") || m.isNull("resep")) null else m.getInt("resep"), m.ada("karbo"), m.ada("sayur"), m.optBoolean("bekal")) })
    }
    private fun resep(j: JSONObject, k: String) = j.getJSONObject("resep").getJSONArray(k).obj { r ->
        val porsi = r.getString("porsi")
        Rinci.terapkan(Resep(r.getString("judul"), if (porsi.all { it.isDigit() }) "$porsi porsi" else porsi, r.ada("waktu"), r.getJSONArray("bahan").teks(), r.getJSONArray("langkah").teks(), r.ada("pasangan"), r.ada("simpan"), r.ada("catatan"), r.getJSONArray("mac").let { m -> List(m.length()) { m.getInt(it) } },
            r.getJSONArray("barang").larik { g -> g.larik { it.teks() } }, r.ada("kelompok"), if (r.has("utama")) r.getJSONArray("utama").larik { it.teks() } else emptyList(), r.ada("tempat"), r.ada("isi"), r.optInt("gram")))
    }
    /** Pemiliknya nggak punya kursi atau meja buat latihan, jadi gerakan yang memakainya diganti versi lantai atau tembok. */
    private fun tanpaKursi(n: String) = n.replace("Goblet squat ke kursi", "Goblet squat").replace("Reverse lunge pegangan kursi", "Reverse lunge pegangan tembok")
        .replace("Push-up miring (tangan di meja)", "Push-up tembok").replace("Bulgarian split squat (kaki belakang di kursi)", "Split squat")
        .replace(Regex("^Shoulder press duduk$"), "Shoulder press duduk di lantai").replace(Regex("\\s*\\((?:tangan|kaki)[^)]*(?:kursi|meja)\\)"), "").replace(Regex(" (?:ke|di) (?:kursi|meja)"), "")
    private fun gerakan(a: JSONArray) = a.larik { Gerakan(tanpaKursi(it.getString(0)), it.getString(1), it.getString(2), it.getString(3), it.getString(4)) }
    private fun barang(a: JSONArray) = a.larik { x -> Barang(x.getString(0), x.getString(1), x.kalauAda(3), x.kalauAda(4), if (x.isNull(5)) null else x.getDouble(5), x.kalauAda(6).ifEmpty { "item" }, if (x.isNull(7)) x.getInt(2) else x.getInt(7)) }

    companion object {
        private const val BERKAS = "program.kunci"
        private const val PUTARAN_KUNCI = 210_000
        private const val KEPALA = 7   // "TD2" lalu nomor versi 4 byte, disusul garam 16, iv 12, dan isi terkunci
        private const val SKEMA = 2
        private fun simpanan(ctx: Context) = ctx.getSharedPreferences("kunci", Context.MODE_PRIVATE)
        private fun kunciTersimpan(ctx: Context) = simpanan(ctx).getString("kunci", null)?.let { h -> ByteArray(32) { h.substring(it * 2, it * 2 + 2).toInt(16).toByte() } }
        private fun unduhan(ctx: Context) = File(ctx.filesDir, BERKAS)
        fun versi(data: ByteArray) = if (data.size > 64 && data[0] == 'T'.code.toByte() && data[1] == 'D'.code.toByte() && data[2] == '2'.code.toByte()) ByteBuffer.wrap(data, 3, 4).int else 0
        /** Program terbaru yang ada di HP: bawaan aplikasi, atau unduhan kalau lebih baru. */
        private fun baca(ctx: Context): ByteArray { val bawaan = ctx.assets.open(BERKAS).use { it.readBytes() }; val baru = unduhan(ctx).takeIf { it.exists() }?.readBytes(); return if (baru != null && versi(baru) > versi(bawaan)) baru else bawaan }

        /** Program yang sudah pernah dibuka di HP ini, atau null kalau kodenya belum pernah dimasukkan. */
        fun dariSimpanan(ctx: Context): Program? { Rinci.muat(ctx); Pasar.muat(ctx); val k = kunciTersimpan(ctx) ?: return null; return try { bongkar(baca(ctx), k) } catch (e: Exception) { unduhan(ctx).delete(); try { bongkar(baca(ctx), k) } catch (e: Exception) { null } } }
        fun buka(ctx: Context, kode: String): Program? {
            Rinci.muat(ctx); Pasar.muat(ctx); val data = baca(ctx); val k = turunkan(kode, data)
            val p = try { bongkar(data, k) } catch (e: Exception) { return null }
            simpanan(ctx).edit().putString("kunci", k.joinToString("") { "%02x".format(it) }).apply()
            return p
        }
        /** Mengambil program terbaru dari internet. Resep dan daftar belanja bisa berubah tanpa memasang ulang aplikasi. */
        fun unduh(ctx: Context, alamat: String): Program? = try {
            Rinci.muat(ctx); Pasar.muat(ctx); val k = kunciTersimpan(ctx); val data = (URL(alamat).openConnection() as HttpURLConnection).run { connectTimeout = 15_000; readTimeout = 30_000; if (responseCode == 200) inputStream.use { it.readBytes() } else ByteArray(0) }
            if (k == null || versi(data) <= versi(baca(ctx))) null else bongkar(data, k).also { val t = File(ctx.cacheDir, "program.baru"); t.writeBytes(data); t.copyTo(unduhan(ctx), overwrite = true); t.delete() }
        } catch (e: Exception) { null }

        fun turunkan(kode: String, data: ByteArray): ByteArray {
            val bersih = kode.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.ifEmpty { "-" }
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(bersih.toCharArray(), data.copyOfRange(KEPALA, KEPALA + 16), PUTARAN_KUNCI, 256)).encoded
        }
        fun bongkar(data: ByteArray, kunci: ByteArray) = Program(isi(data, kunci))
        fun isi(data: ByteArray, kunci: ByteArray): JSONObject {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, SecretKeySpec(kunci, "AES"), GCMParameterSpec(128, data, KEPALA + 16, 12))
            c.updateAAD(data, 0, KEPALA); val mulai = KEPALA + 28
            val j = JSONObject(GZIPInputStream(c.doFinal(data, mulai, data.size - mulai).inputStream()).bufferedReader().readText())
            require(j.getInt("skema") == SKEMA) { "susunan program tidak dikenal" }
            return j
        }
    }
}

fun JSONObject.kunci(): List<String> = keys().asSequence().toList()
fun JSONObject.ada(k: String): String = if (!has(k) || isNull(k)) "" else getString(k)
private fun JSONArray.kalauAda(i: Int): String = if (isNull(i)) "" else getString(i)
fun JSONArray.teks() = List(length()) { getString(it) }
fun <T> JSONArray.obj(ubah: (JSONObject) -> T) = List(length()) { ubah(getJSONObject(it)) }
fun <T> JSONArray.larik(ubah: (JSONArray) -> T) = List(length()) { ubah(getJSONArray(it)) }
private fun JSONArray.poin() = larik { Poin(it.getString(0), it.getString(1)) }
private fun JSONArray.poinJam() = larik { Poin(it.getString(1), it.getString(2), it.getString(0)) }
private fun JSONArray.pasang() = larik { it.getString(0) to it.getString(1) }
private fun JSONArray.pasangDaftar() = larik { it.getString(0) to it.getJSONArray(1).teks() }
