package id.ayoberteman

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import org.json.JSONObject
import java.time.LocalDate

/** Isi kotak kejutan: kartu hewan (kodenya diawali h_) atau benda. */
class Barang(val id: String) {
    val hewan = if (id.startsWith("h_")) Isi.hewan(id.drop(2)) else null
    val nama: String get() = hewan?.nama ?: Isi.benda.first { it.id == id }.nama
    val gambar get() = if (hewan != null) "hewan_${hewan.id}" else "benda_$id"
    companion object { fun ada(id: String) = if (id.startsWith("h_")) Isi.hewan.any { "h_${it.id}" == id } else Isi.benda.any { it.id == id } }
}

/** Semua yang diingat aplikasi. Hanya tersimpan di perangkat ini. */
class Kemajuan(ctx: Context) {
    private val p = ctx.getSharedPreferences("kemajuan", Context.MODE_PRIVATE)

    /** Kemajuan satu kelas. Pindah kelas tidak menghapus kemajuan kelas yang lain. */
    private class Rapor { val selesai = mutableStateMapOf<Int, String>(); val misi = mutableStateMapOf<Int, String>(); val dibuka = mutableStateMapOf<Int, String>(); val kejutan = mutableStateMapOf<Int, String>(); var hitung by mutableIntStateOf(0)
        fun kosongkan() { selesai.clear(); misi.clear(); dibuka.clear(); kejutan.clear(); hitung = 0 } }
    private val rapor = List(3) { Rapor() }
    /** Nol berarti belum pernah memilih, jadi pertanyaannya ditampilkan waktu aplikasi dibuka. */
    var kelas by mutableIntStateOf(p.getInt("kelas", 0)); private set
    val kelasPakai get() = if (kelas == 0) 1 else kelas
    private val kini get() = rapor[kelasPakai - 1]
    val selesai get() = kini.selesai      // hari ke-n -> tanggal selesai
    val misi get() = kini.misi            // hari ke-n -> tried, later, hard
    private val dibuka get() = kini.dibuka
    private val kejutan get() = kini.kejutan   // hari ke-n -> isi kotaknya
    fun pilihKelas(k: Int) { kelas = k.coerceIn(1, 3); Isi.aturKelas(kelas); p.edit().putInt("kelas", kelas).apply() }
    fun selesaiDiKelas(k: Int) = rapor[k - 1].selesai.size
    /** Tingkat soal berhitung, naik dan turun sendiri mengikuti jawabannya. */
    val tingkatHitung get() = if (kini.hitung == 0) Soal.AWAL[kelasPakai - 1] else kini.hitung
    fun aturTingkat(v: Int) { kini.hitung = v.coerceIn(Soal.BATAS[kelasPakai - 1]); simpan() }
    /** Kartu hewan dan benda yang sudah didapat dari kotak kejutan, dari semua kelas. */
    val koleksi = mutableStateListOf<String>()
    /** Letak tiap benda di pantai, dalam pecahan lebar dan tinggi. Yang tidak ada di sini masih di kotak bawah. */
    val letak = mutableStateMapOf<String, Offset>()
    var bintang by mutableIntStateOf(p.getInt("bintang", 0)); private set
    var nama by mutableStateOf(p.getString("nama", "")!!); private set
    var tempo by mutableStateOf(p.getFloat("tempo", 0.9f)); private set
    var bunyi by mutableStateOf(p.getBoolean("bunyi", true)); private set
    var musik by mutableStateOf(p.getBoolean("musik", true)); private set
    fun aturMusik(v: Boolean) { musik = v; p.edit().putBoolean("musik", v).apply() }

    /* ---- lari dan mukbang ---- */
    /** Tiga hewan pertama boleh dipakai siapa saja. Sisanya dibuka dengan bintang dari permainan. */
    val pemain: List<String> get() = (PEMULA + kartuHewan.map { it.drop(2) }).distinct()
    var hewanPilih by mutableStateOf(p.getString("hewanPilih", PEMULA[0])!!); private set
    fun pilihHewan(id: String) { hewanPilih = id; p.edit().putString("hewanPilih", id).apply() }
    var lintasan by mutableIntStateOf(p.getInt("lintasan", 1)); private set
    var tabungan by mutableIntStateOf(p.getInt("tabungan", 0)); private set
    val hargaHewan get() = minOf(140, 40 + kartuHewan.size * 8); val bisaBuka get() = tabungan >= hargaHewan && kartuHewan.size < Isi.hewan.size
    /** Makanan yang sudah pernah didapat. Yang lain masih harus dicari sambil lari. */
    var makanan by mutableStateOf((p.getString("makanan", null) ?: AWAL_MAKANAN).split(',').filter { x -> Isi.makanan.any { it.id == x } }); private set
    val makananRahasia get() = Isi.makanan.map { it.id } - makanan.toSet()
    fun tabung(n: Int) { tabungan += n; simpanMain() }
    fun selesaiLari(bintangnya: Int, dapat: List<String>) { lintasan++; tabungan += bintangnya; makanan = (makanan + dapat).distinct(); bintang += 1; simpanMain(); simpan() }
    fun bukaHewan(): Hewan { tabungan -= hargaHewan; val x = (Isi.hewan.map { it.id } - pemain.toSet()).ifEmpty { PEMULA - kartuHewan.map { it.drop(2) }.toSet() }.random(); koleksi += "h_$x"; hewanPilih = x; p.edit().putString("hewanPilih", x).apply(); simpanMain(); simpan(); return Isi.hewan(x) }
    private fun simpanMain() = p.edit().putInt("lintasan", lintasan).putInt("tabungan", tabungan).putString("makanan", makanan.joinToString(",")).putInt("kaliMukbang", kaliMukbang).putString("makanRumah", makanRumah).apply()
    var kaliMukbang by mutableIntStateOf(p.getInt("kaliMukbang", 0)); private set
    /** Jawaban terakhir soal makanan kesukaan orang di rumah, supaya obrolannya bisa disambung. */
    var makanRumah by mutableStateOf(p.getString("makanRumah", "")!!); private set
    fun habisMukbang(n: Int) { kaliMukbang++; tabungan += n; bintang += 1; simpanMain(); simpan() }
    fun habisJualan(n: Int) { tabungan += n; bintang += 1; simpanMain(); simpan() }
    fun catatRumah(id: String) { makanRumah = id; simpanMain() }

    /* ---- tangga misi ---- */
    var anak by mutableIntStateOf(p.getInt("anakTangga", 0)); private set
    private var cobaan by mutableIntStateOf(p.getInt("cobaan", 0)); private var susah = p.getInt("susah", 0); private var misiKe by mutableIntStateOf(p.getInt("misiKe", 0))
    val misiKini: String get() = Isi.tangga[anak].let { it[misiKe % it.size] }
    val tempatMisi get() = if (anak == 0) "Misi di rumah" else "Misi di sekolah"
    /** Naik satu anak tangga sesudah tiga misi dicoba, turun lagi kalau dua kali terasa terlalu susah. */
    fun hasilMisi(v: String) { when (v) { "tried" -> { cobaan++; susah = 0; misiKe++ }; "hard" -> { susah++; misiKe++ } }
        if (cobaan >= 3 && anak < Isi.tangga.lastIndex) { anak++; cobaan = 0; misiKe = 0 } else if (susah >= 2 && anak > 0) { anak--; susah = 0; cobaan = 0; misiKe = 0 }
        p.edit().putInt("anakTangga", anak).putInt("cobaan", cobaan).putInt("susah", susah).putInt("misiKe", misiKe).apply() }
    var batas by mutableIntStateOf(p.getInt("batas", 60)); private set
    var jeda by mutableIntStateOf(p.getInt("jeda", 20)); private set

    var tanggal by mutableStateOf(hariIni()); private set
    var detik by mutableIntStateOf(0); private set
    var bonus by mutableIntStateOf(0); private set
    var sejakIstirahat = p.getInt("sejak", 0)
    /** Tamunya satu tiap hari. Yang belum ditemui menunggu sampai hari berikutnya, jadi tidak ada yang terlewat. */
    private var tamuKe by mutableIntStateOf(p.getInt("tamuKe", 0)); private var tamuTanggal by mutableStateOf(p.getString("tamuTanggal", "")!!)
    val tamuNomor get() = tamuKe
    val tamu: Tamu? get() = if (tamuTanggal == tanggal) null else Isi.tamu[tamuKe % Isi.tamu.size]
    /** Buat menguji: anggap harinya sudah berganti. */
    fun tamuBesok() { tamuTanggal = "" }
    fun tamuPulang() { if (tamuTanggal == tanggal) return; tamuTanggal = tanggal; tamuKe++; bintang += 3; p.edit().putInt("tamuKe", tamuKe).putString("tamuTanggal", tamuTanggal).putInt("bintang", bintang).apply() }

    init {
        rapor.forEachIndexed { i, x -> val a = akhiran(i); x.selesai.isi(p.getString("selesai$a", null)); x.misi.isi(p.getString("misi$a", null)); x.dibuka.isi(p.getString("dibuka$a", null)); x.kejutan.isi(p.getString("kejutan$a", null)); x.hitung = p.getInt("hitung$a", 0) }
        isiKoleksi(p.getString("koleksi", null)); isiLetak(p.getString("letak", null)); Isi.aturKelas(kelasPakai)
        if (p.getString("tanggal", "") == tanggal) { detik = p.getInt("detik", 0); bonus = p.getInt("bonus", 0) } else sejakIstirahat = 0
    }
    private fun MutableMap<Int, String>.isi(teks: String?) = try {
        val j = JSONObject(teks ?: "{}"); j.keys().forEach { put(it.toInt(), j.get(it).toString()) }
    } catch (e: Exception) {}
    private fun Map<Int, String>.json() = JSONObject().also { j -> forEach { (k, v) -> j.put(k.toString(), v) } }
    private fun akhiran(i: Int) = if (i == 0) "" else "_${i + 1}"
    private fun simpan() = p.edit().apply { rapor.forEachIndexed { i, x -> val a = akhiran(i); putString("selesai$a", x.selesai.json().toString()); putString("misi$a", x.misi.json().toString()); putString("dibuka$a", x.dibuka.json().toString()); putString("kejutan$a", x.kejutan.json().toString()); putInt("hitung$a", x.hitung) } }
        .putString("koleksi", koleksi.joinToString(",")).putString("letak", letakJson().toString()).putInt("bintang", bintang).apply()
    /** Isi kotak dari versi lama, waktu semuanya masih benda, ikut dimasukkan. */
    private fun isiKoleksi(teks: String?) { koleksi.clear(); koleksi += ((teks ?: "").split(',') + rapor.flatMap { it.kejutan.values }).map { if (it == "kucing" || it == "penyu") "h_$it" else it }.filter { it.isNotEmpty() && Barang.ada(it) }.distinct() }

    val hariBerikut: Int get() = (0 until Isi.jumlahHari).firstOrNull { !selesai.containsKey(it) } ?: Isi.jumlahHari
    fun terbuka(i: Int): Boolean = when {
        i >= Isi.jumlahHari -> false
        selesai.containsKey(i) -> true
        i != hariBerikut -> false
        i == 0 || dibuka.containsKey(i) -> true
        else -> selesai[i - 1] != tanggal
    }
    fun tambahBintang() { bintang++; simpan() }
    fun tambahBintang(n: Int) { bintang += n; simpan() }
    /** Dipakai untuk membeli hiasan rumah hewan. False kalau bintangnya belum cukup. */
    fun pakaiBintang(n: Int): Boolean { if (bintang < n) return false; bintang -= n; simpan(); return true }
    fun tandaiSelesai(i: Int): Boolean { if (selesai.containsKey(i)) return false; selesai[i] = hariIni(); simpan(); return true }
    /* ---- pantai ---- */
    val milik: List<Barang> get() = (Isi.benda.take(2).map { it.id } + koleksi).distinct().map { Barang(it) }
    val kartuHewan get() = koleksi.filter { it.startsWith("h_") }
    /** Teman yang minggunya sudah selesai ikut main di pantai. */
    val temanPantai: List<String> get() = Isi.minggu.filterIndexed { i, _ -> selesai.containsKey(i * 5 + 4) }.map { it.teman }
    /** Isi kotak satu hari tidak berubah walau kotaknya dibuka lagi. Hewan didahulukan sampai kartunya lengkap. */
    fun bukaKotak(hari: Int): Barang { val id = kejutan.getOrPut(hari) { (Isi.hewan.map { "h_${it.id}" } - koleksi.toSet()).ifEmpty { Isi.benda.map { it.id } - milik.map { it.id }.toSet() }.ifEmpty { Isi.hewan.map { "h_${it.id}" } }.random() }.let { if (Barang.ada(it)) it else "h_$it" }
        if (id !in koleksi) koleksi += id; simpan(); return Barang(id) }
    fun taruh(id: String, o: Offset?) { if (o == null) letak.remove(id) else letak[id] = o; simpan() }
    private fun letakJson() = JSONObject().also { j -> letak.forEach { (k, o) -> j.put(k, "%.3f,%.3f".format(java.util.Locale.ROOT, o.x, o.y)) } }
    private fun isiLetak(teks: String?) { letak.clear(); try { val j = JSONObject(teks ?: return); j.keys().forEach { id -> j.getString(id).split(',').map { it.toFloat() }.let { (x, y) -> letak[id] = Offset(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f)) } } } catch (e: Exception) { } }

    /** Teks misinya ikut disimpan, karena misi berikutnya bergantung pada jawabannya. */
    fun catatMisi(i: Int, v: String) { misi[i] = "$v|$misiKini"; hasilMisi(v); simpan() }
    fun bukaSekarang(i: Int) { dibuka[i] = "true"; simpan() }
    fun aturNama(v: String) { nama = v.take(20); p.edit().putString("nama", nama.trim()).apply() }
    fun aturTempo(v: Float) { tempo = v; p.edit().putFloat("tempo", v).apply() }
    fun aturBunyi(v: Boolean) { bunyi = v; p.edit().putBoolean("bunyi", v).apply() }
    fun aturBatas(v: Int) { batas = v; p.edit().putInt("batas", v).apply() }
    fun aturJeda(v: Int) { jeda = v; p.edit().putInt("jeda", v).apply() }
    /** Mengulang kelas yang sedang dipakai. Bintang, kartu hewan, dan pantainya tetap. */
    fun ulangKelas() { kini.kosongkan(); simpan() }
    fun hapusSemua() { rapor.forEach { it.kosongkan() }; tamuKe = 0; tamuTanggal = ""; lintasan = 1; tabungan = 0; makanan = AWAL_MAKANAN.split(','); hewanPilih = PEMULA[0]; kaliMukbang = 0; makanRumah = ""; anak = 0; cobaan = 0; susah = 0; misiKe = 0; p.edit().apply { listOf("tamuKe", "tamuTanggal", "hewanPilih", "anakTangga", "cobaan", "susah", "misiKe").forEach { remove(it) } }.apply(); simpanMain(); koleksi.clear(); letak.clear(); kelas = 0; Isi.aturKelas(1); p.edit().putInt("kelas", 0).apply(); bintang = 0; simpan() }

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
    /* Kemajuan kelas 1 ada di susunan paling luar supaya tetap terbaca versi web. */
    private fun Rapor.json() = JSONObject().put("done", selesai.json()).put("checks", misi.json()).put("extra", dibuka.json()).put("kejutan", kejutan.json()).put("hitung", hitung)
    private fun Rapor.isi(j: JSONObject?) { kosongkan(); if (j == null) return; selesai.isi(j.optJSONObject("done")?.toString()); misi.isi(j.optJSONObject("checks")?.toString()); dibuka.isi(j.optJSONObject("extra")?.toString()); kejutan.isi(j.optJSONObject("kejutan")?.toString()); hitung = j.optInt("hitung") }
    fun cadangan(): String = rapor[0].json().put("ayoBerteman", 1).put("kelas2", rapor[1].json()).put("kelas3", rapor[2].json()).put("kelas", kelas).put("koleksi", koleksi.joinToString(",")).put("letak", letakJson()).put("stars", bintang).put("name", nama).put("tamu", tamuKe).put("tamuTanggal", tamuTanggal).put("lintasan", lintasan).put("tabungan", tabungan).put("makanan", makanan.joinToString(",")).put("tangga", anak).toString()
    fun pulihkan(teks: String): Boolean {
        val j = try { JSONObject(teks.trim()) } catch (e: Exception) { return false }
        if (j.optInt("ayoBerteman") != 1 || j.optJSONObject("done") == null || j.optJSONObject("checks") == null) return false
        rapor[0].isi(j); rapor[1].isi(j.optJSONObject("kelas2")); rapor[2].isi(j.optJSONObject("kelas3")); isiKoleksi(j.optString("koleksi")); isiLetak(j.optJSONObject("letak")?.toString()); j.optInt("kelas").let { if (it in 1..3) pilihKelas(it) }
        tamuKe = maxOf(0, j.optInt("tamu")); tamuTanggal = j.optString("tamuTanggal"); p.edit().putInt("tamuKe", tamuKe).putString("tamuTanggal", tamuTanggal).apply()
        lintasan = maxOf(1, j.optInt("lintasan")); tabungan = maxOf(0, j.optInt("tabungan")); j.optString("makanan").takeIf { it.isNotEmpty() }?.let { t -> makanan = t.split(',').filter { x -> Isi.makanan.any { it.id == x } } }; anak = j.optInt("tangga").coerceIn(0, Isi.tangga.lastIndex); p.edit().putInt("anakTangga", anak).apply(); simpanMain()
        bintang = maxOf(0, j.optInt("stars")); aturNama(j.optString("name")); simpan(); return true
    }

    companion object { val PEMULA = listOf("kucing", "bebek", "gajah"); private const val AWAL_MAKANAN = "kerupuk,esteh,seblak,bakso,donat,cabai,semangka,ayamgoreng"
        fun hariIni(): String = LocalDate.now().toString() }
}
