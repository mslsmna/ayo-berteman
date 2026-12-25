package id.ayoberteman

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.time.LocalDate

/** Semua yang diingat aplikasi. Hanya tersimpan di perangkat ini. */
class Kemajuan(ctx: Context) {
    private val p = ctx.getSharedPreferences("kemajuan", Context.MODE_PRIVATE)

    val selesai = mutableStateMapOf<Int, String>()   // hari ke-n -> tanggal selesai
    val misi = mutableStateMapOf<Int, String>()      // hari ke-n -> tried, later, hard
    private val dibuka = mutableStateMapOf<Int, String>()
    var bintang by mutableIntStateOf(p.getInt("bintang", 0)); private set
    var nama by mutableStateOf(p.getString("nama", "")!!); private set
    var tempo by mutableStateOf(p.getFloat("tempo", 0.9f)); private set
    var bunyi by mutableStateOf(p.getBoolean("bunyi", true)); private set
    var batas by mutableIntStateOf(p.getInt("batas", 60)); private set
    var jeda by mutableIntStateOf(p.getInt("jeda", 20)); private set

    var tanggal by mutableStateOf(hariIni()); private set
    var detik by mutableIntStateOf(0); private set
    var bonus by mutableIntStateOf(0); private set
    var sejakIstirahat = p.getInt("sejak", 0)

    init {
        selesai.isi(p.getString("selesai", null)); misi.isi(p.getString("misi", null)); dibuka.isi(p.getString("dibuka", null))
        if (p.getString("tanggal", "") == tanggal) { detik = p.getInt("detik", 0); bonus = p.getInt("bonus", 0) } else sejakIstirahat = 0
    }
    private fun MutableMap<Int, String>.isi(teks: String?) = try {
        val j = JSONObject(teks ?: "{}"); j.keys().forEach { put(it.toInt(), j.get(it).toString()) }
    } catch (e: Exception) {}
    private fun Map<Int, String>.json() = JSONObject().also { j -> forEach { (k, v) -> j.put(k.toString(), v) } }
    private fun simpan() = p.edit().putString("selesai", selesai.json().toString()).putString("misi", misi.json().toString())
        .putString("dibuka", dibuka.json().toString()).putInt("bintang", bintang).apply()

    val hariBerikut: Int get() = (0 until Isi.jumlahHari).firstOrNull { !selesai.containsKey(it) } ?: Isi.jumlahHari
    fun terbuka(i: Int): Boolean = when {
        i >= Isi.jumlahHari -> false
        selesai.containsKey(i) -> true
        i != hariBerikut -> false
        i == 0 || dibuka.containsKey(i) -> true
        else -> selesai[i - 1] != tanggal
    }
    fun tambahBintang() { bintang++; simpan() }
    fun tandaiSelesai(i: Int): Boolean { if (selesai.containsKey(i)) return false; selesai[i] = hariIni(); simpan(); return true }
    fun catatMisi(i: Int, v: String) { misi[i] = v; simpan() }
    fun bukaSekarang(i: Int) { dibuka[i] = "true"; simpan() }
    fun aturNama(v: String) { nama = v.take(20); p.edit().putString("nama", nama.trim()).apply() }
    fun aturTempo(v: Float) { tempo = v; p.edit().putFloat("tempo", v).apply() }
    fun aturBunyi(v: Boolean) { bunyi = v; p.edit().putBoolean("bunyi", v).apply() }
    fun aturBatas(v: Int) { batas = v; p.edit().putInt("batas", v).apply() }
    fun aturJeda(v: Int) { jeda = v; p.edit().putInt("jeda", v).apply() }
    fun hapusSemua() { selesai.clear(); misi.clear(); dibuka.clear(); bintang = 0; simpan() }

    /* ---- waktu main ---- */
    val batasDetik: Int get() = if (batas > 0) (batas + bonus) * 60 else Int.MAX_VALUE
    /** Mengembalikan true kalau harinya berganti. */
    fun cekTanggal(): Boolean {
        val h = hariIni(); if (h == tanggal) return false
        tanggal = h; detik = 0; bonus = 0; sejakIstirahat = 0; simpanWaktu(); return true
    }
    fun detak() { detik++; sejakIstirahat++; if (detik % 5 == 0) simpanWaktu() }
    fun tambahWaktu() { bonus += 15; simpanWaktu() }
    fun simpanWaktu() = p.edit().putString("tanggal", tanggal).putInt("detik", detik).putInt("bonus", bonus).putInt("sejak", sejakIstirahat).apply()

    /* ---- cadangan: formatnya sama dengan versi web, jadi bisa saling pindah ---- */
    fun cadangan(): String = JSONObject().put("ayoBerteman", 1).put("done", selesai.json()).put("checks", misi.json())
        .put("extra", dibuka.json()).put("stars", bintang).put("name", nama).toString()
    fun pulihkan(teks: String): Boolean {
        val j = try { JSONObject(teks.trim()) } catch (e: Exception) { return false }
        if (j.optInt("ayoBerteman") != 1 || j.optJSONObject("done") == null || j.optJSONObject("checks") == null) return false
        selesai.clear(); misi.clear(); dibuka.clear()
        selesai.isi(j.getJSONObject("done").toString()); misi.isi(j.getJSONObject("checks").toString()); dibuka.isi(j.optJSONObject("extra")?.toString())
        bintang = maxOf(0, j.optInt("stars")); aturNama(j.optString("name")); simpan(); return true
    }

    companion object { fun hariIni(): String = LocalDate.now().toString() }
}
