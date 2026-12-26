package id.temandiet

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.zip.GZIPInputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class Fase(val nama: String, val dari: Int, val ke: Int, val kkal: Int, val protein: Int, val karbo: Int, val lemak: Int, val laju: Double, val minggu: Int)
data class Makan(val label: String, val judul: String, val kkal: Int, val protein: Int, val karbo: Int, val lemak: Int, val catatan: String)
data class HariMenu(val makan: List<Makan>, val protein: Int, val cair: List<String>) { val kkal get() = makan.sumOf { it.kkal } }
class Resep(val judul: String, val porsi: String, val waktu: String, val bahan: List<String>, val langkah: List<String>, val pasangan: String, val simpan: String, val catatan: String, val gizi: List<Int>)
class Barang(val nama: String, val jumlah: String, val simpan: String, val bagi: String, val kali: Double?, val satuan: String, val hargaAwal: Int)
class Daftar(val kunci: String, val judul: String, val barang: List<Barang>)
class Putaran(val nama: String, val kapan: String, val bulan: Int?, val sesudah: Pair<String, List<Poin>>?, val daftar: List<Daftar>)
class Online(val id: String, val nama: String, val satuan: String, val harian: Double, val awal: Int, val isi: Int, val harga: Int, val ket: String)
class Gerakan(val nama: String, val alat: String, val set: String, val tempo: String, val istirahat: String)
class PaketLatihan(val a: List<Gerakan>, val b: List<Gerakan>, val stepper: String, val progres: String)
/** Kalimat pendek untuk layar, dan versi lengkapnya kalau diketuk. */
class Poin(val pendek: String, val lengkap: String, val awal: String = "")
class Persiapan(val langkah: List<Poin>, val beku: List<Pair<String, List<String>>>, val rak: List<Pair<String, List<String>>>, val malam: List<Triple<String, List<String>, String>>, val rabu: String, val aman: List<Poin>, val mulai: List<Poin>)

/**
 * Isi program: menu, resep, latihan, belanja, jadwal. Program ini milik satu orang, sedangkan kode aplikasinya terbuka,
 * jadi yang ikut di dalam APK hanya versi terkunci (AES-256-GCM). Kuncinya diturunkan dari kode yang diketik sekali di HP.
 */
class Program(j: JSONObject) {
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
    val stok = j.getJSONArray("stok").larik { Triple(it.getString(0), it.getString(1), it.getString(2)) }
    val harian: String = j.getString("harian"); val ulang: String = j.getString("ulang")
    val putaran = j.getJSONArray("rounds").obj { g ->
        val id = g.getString("id")
        Putaran(g.getString("nama"), g.getString("kapan"), if (g.isNull("bulan")) null else g.getInt("bulan"),
            if (g.isNull("setelah")) null else g.getJSONArray("setelah").let { it.getString(0) to it.getJSONArray(1).poin() },
            g.getJSONArray("rounds").let { r -> List(r.length()) { i -> r.getJSONArray(i).let { d -> Daftar("r_$id${i}_", d.getString(0), barang(d.getJSONArray(1))) } } })
    }
    val kirimHari = j.getJSONObject("online").getInt("kirim")
    val online = j.getJSONObject("online").getJSONArray("items").obj { Online(it.getString("id"), it.getString("nama"), it.getString("unit"), it.getDouble("harian"), it.getInt("awal"), it.getInt("isi"), it.getInt("harga"), it.getString("ket")) }
    val persiapan = j.getJSONObject("prep").let { p ->
        Persiapan(p.getJSONArray("langkah").poinJam(), p.getJSONArray("beku").pasangDaftar(), p.getJSONArray("rak").pasangDaftar(),
            p.getJSONArray("malam").larik { Triple(it.getString(0), it.getJSONArray(1).teks(), if (it.length() > 2 && !it.isNull(2)) it.getString(2) else "") }, p.getString("rabu"), p.getJSONArray("aman").poin(), p.getJSONArray("mulai").poin())
    }
    val teks = j.getJSONObject("teks").let { o -> o.kunci().associateWith { o.getString(it) } }
    val mulai: String = j.getJSONObject("awal").getString("mulai"); val budget = j.getJSONObject("awal").getInt("budget")
    /** Catatan kosong untuk pemasangan pertama, bentuknya sama dengan versi web supaya cadangannya bisa dipindah dua arah. */
    val catatanAwal: String = j.getJSONObject("awal").getJSONObject("catatan").toString()

    private fun menu(a: JSONArray) = a.obj { d ->
        HariMenu(d.getJSONArray("meals").obj { m -> Makan(m.getString("lbl"), m.getString("judul").removePrefix("Snack: ").replaceFirstChar { it.uppercase() }, m.getInt("kcal"), m.getInt("p"), m.getInt("c"), m.getInt("f"), m.ada("note")) }, d.getInt("p"), d.getJSONArray("cair").teks())
    }
    private fun resep(j: JSONObject, k: String) = j.getJSONObject("resep").getJSONArray(k).obj { r ->
        val porsi = r.getString("porsi")
        Resep(r.getString("judul"), if (porsi.all { it.isDigit() }) "$porsi porsi" else porsi, r.ada("waktu"), r.getJSONArray("bahan").teks(), r.getJSONArray("langkah").teks(), r.ada("pasangan"), r.ada("simpan"), r.ada("catatan"), r.getJSONArray("mac").let { m -> List(m.length()) { m.getInt(it) } })
    }
    private fun gerakan(a: JSONArray) = a.larik { Gerakan(it.getString(0), it.getString(1), it.getString(2), it.getString(3), it.getString(4)) }
    private fun barang(a: JSONArray) = a.larik { x -> Barang(x.getString(0), x.getString(1), x.kalauAda(3), x.kalauAda(4), if (x.isNull(5)) null else x.getDouble(5), x.kalauAda(6).ifEmpty { "item" }, if (x.isNull(7)) x.getInt(2) else x.getInt(7)) }

    companion object {
        private const val BERKAS = "program.kunci"
        private const val PUTARAN_KUNCI = 210_000
        private fun simpanan(ctx: Context) = ctx.getSharedPreferences("kunci", Context.MODE_PRIVATE)
        /** Program yang sudah pernah dibuka di HP ini, atau null kalau kodenya belum pernah dimasukkan. */
        fun dariSimpanan(ctx: Context): Program? {
            val h = simpanan(ctx).getString("kunci", null) ?: return null
            return try { bongkar(baca(ctx), ByteArray(32) { h.substring(it * 2, it * 2 + 2).toInt(16).toByte() }) } catch (e: Exception) { null }
        }
        fun buka(ctx: Context, kode: String): Program? {
            val data = baca(ctx); val k = turunkan(kode, data)
            val p = try { bongkar(data, k) } catch (e: Exception) { return null }
            simpanan(ctx).edit().putString("kunci", k.joinToString("") { "%02x".format(it) }).apply()
            return p
        }
        private fun baca(ctx: Context) = ctx.assets.open(BERKAS).use { it.readBytes() }
        fun turunkan(kode: String, data: ByteArray): ByteArray {
            val bersih = kode.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.ifEmpty { "-" }
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(bersih.toCharArray(), data.copyOfRange(3, 19), PUTARAN_KUNCI, 256)).encoded
        }
        fun bongkar(data: ByteArray, kunci: ByteArray): Program {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, SecretKeySpec(kunci, "AES"), GCMParameterSpec(128, data, 19, 12))
            c.updateAAD(data, 0, 3)
            return Program(JSONObject(GZIPInputStream(c.doFinal(data, 31, data.size - 31).inputStream()).bufferedReader().readText()))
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
