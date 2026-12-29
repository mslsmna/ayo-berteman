package id.temandiet

import java.time.DayOfWeek
import java.time.LocalDate

/** BEKAL hanya muncul malam sebelum hari pertama: masak untuk bekal besoknya. */
enum class Jenis { TIMBANG, BELANJA, SIAPKAN, MAKAN, LATIHAN, BEKAL, MALAM }

/**
 * Satu hal yang dikerjakan hari ini. `jam` jam menurut jadwal, `mulai` saat ia mulai ditawarkan (masak lebih awal daripada makannya),
 * dan `akhir` saat ia tidak ditawarkan lagi. Semuanya pecahan jam.
 */
class Tugas(val jenis: Jenis, val jam: Float, val mulai: Float, val akhir: Float, val judul: String, val ket: String, val selesai: Boolean, val ke: Int = -1, val resep: Int? = null, val menit: Int = 0, val alamat: String = "", val sekalian: List<String> = emptyList()) {
    val kunci get() = "$jenis:$ke:$alamat"
    val masak get() = resep != null
    val pukul get() = "%02d.%02d".format(jam.toInt(), ((jam - jam.toInt()) * 60 + .5f).toInt())
}

/** Menyusun isi satu hari dari menu, jadwal, belanja, dan persiapan, lalu memilih mana yang dikerjakan sekarang. */
class Harian(private val h: Hitung) {
    private val p = h.p; private val c = h.c; private val a get() = h.adaptif

    fun tugas(t: LocalDate = hariIni()): List<Tugas> {
        val baris = p.jadwal.getValue(h.kunciJadwal(t)); val jalan = h.hariKe(t) >= 0; val log = c.log(t); val libur = t.dayOfWeek >= DayOfWeek.SATURDAY
        fun jamDari(pola: String, bila: Float) = baris.firstOrNull { Regex(pola, RegexOption.IGNORE_CASE).containsMatchIn(it.pendek) }?.let { jamAngka(it.awal) } ?: bila
        val isi = mutableListOf<Tugas>()
        if (jalan) { val jam = jamDari("timbang", 6f); val sudah = c.berat.any { it.tanggal == t }
            isi += Tugas(Jenis.TIMBANG, jam, jam - 2, if (log.makan.isNotEmpty() || c.cek(lewatTimbang(t))) 0f else jam + 2.25f, "Timbang", "Sebelum sarapan", sudah) }
        isi += belanja(t, if (libur) 9f else 17.25f)
        siapkan(t, if (libur) 10.5f else 18f, isi.any { it.jenis == Jenis.BELANJA && !it.selesai })?.let { isi += it }
        if (jalan) { isi += makan(t, log.makan)
            val jam = jamDari("^(latihan|stepper)", 17.5f); if (p.adaLatihan) isi += Tugas(Jenis.LATIHAN, jam, jam - .5f, 21.5f, h.namaLatihan(t.dayOfWeek.value - 1), "", log.gerak) }
        if (h.hariKe(t) == -1) a.menu(h.mulai).makan.firstOrNull { it.bekal && it.resep != null }?.let { x -> val menit = menitMasak(x.resep!!)
            isi += Tugas(Jenis.BEKAL, 18.5f, 17.5f, 22f, x.nama, x.pendamping.joinToString(", ").replaceFirstChar { it.uppercase() }, c.cek(kunciMasak(t, x.resep)), resep = x.resep, menit = menit, sekalian = sekalian(t, "Masak 2 porsi, 1 buat bekal ${h.mulai.hari}")) }
        malam(t, jamDari("^(pindahkan|cairkan|rendam)", 21f))?.let { isi += it }
        return isi.sortedBy { it.jam }
    }
    fun lewatTimbang(t: LocalDate) = "lewat_timbang_$t"
    fun kunciMalam(t: LocalDate) = "malam_$t"
    /** Ditandai beres dari daftar tanpa mencentang barangnya satu per satu. Yang kedua supaya barisnya tetap tampil sampai hari itu habis. */
    fun kunciBelanja(tgl: String) = "belanja_$tgl"
    fun kunciBeres(apa: String, t: LocalDate) = "$apa@$t"
    fun kunciMasak(t: LocalDate, resep: Int) = "dimasak_${t}_$resep"

    /** Belanja yang terlewat ikut muncul sampai tiga hari sesudahnya. */
    private fun belanja(t: LocalDate, jam: Float) = a.jadwal.filter { selisih(it.tanggal!!, t) in 0..3 }.groupBy { it.tanggal!! }.mapNotNull { (tgl, isi) ->
        val sudah = c.cek(kunciBelanja("$tgl")) || isi.all { a.disentuh(it) }; if (sudah && tgl != t && !c.cek(kunciBeres(kunciBelanja("$tgl"), t))) null else { val sisa = isi.filterNot { a.disentuh(it) }.ifEmpty { isi }
            Tugas(Jenis.BELANJA, jam, jam - 1, 21f, "Belanja", (if (tgl == t) "" else "Dari ${tgl.hari}, ") + "${sisa.sumOf { it.jenis.barang.size }} barang, ${rupiah(sisa.sumOf { h.biaya(it.jenis) })}", sudah, alamat = "$tgl") } }
    private fun siapkan(t: LocalDate, jam: Float, belumBelanja: Boolean): Tugas? {
        val awal = a.awalPaket(t); if (selisih(awal, t) !in -2..2) return null
        // Selama belanjanya belum dicentang, isinya belum ada. Tetap di daftar, tapi belum ditawarkan.
        val plastik = a.paket(t); val ruang = plastik.flatMap { it.ruang }; val isi = ruang.count { c.cek(it.kunci) }; val beres = isi == ruang.size; if (ruang.isEmpty() || beres && !c.cek(kunciBeres("plastik", t))) return null
        return Tugas(Jenis.SIAPKAN, jam, jam - 1, if (belumBelanja) 0f else 23.9f, "Isi plastik lauk", if (isi > 0) "$isi dari ${ruang.size} masakan sudah diisi" else "${a.jumlahPlastik(plastik)} plastik, buat 2 minggu", beres)
    }
    private fun menitMasak(resep: Int) = Regex("\\d+").find(p.lauk[resep].waktu)?.value?.toInt() ?: 0
    /** Yang dikerjakan bareng masak malam, supaya tidak ada persiapan di waktu lain. */
    private fun sekalian(t: LocalDate, porsi: String?) = listOfNotNull(porsi, a.masakTelur(t), "Iris 1 kol dan 250 g wortel, sisanya masuk kotak sampai Kamis".takeIf { a.irisKol(t) })
    private fun makan(t: LocalDate, sudah: Set<Int>): List<Tugas> { val menu = a.menu(t).makan; val jam = p.jamMakan.getValue(h.kunciJadwal(t)).map { jamAngka(it) }
        return menu.mapIndexed { i, x -> val j = jam.getOrElse(i) { 12f }; val nomor = x.resep?.takeIf { !x.bekal && x.jenis in listOf("siang", "malam") }; val menit = nomor?.let { menitMasak(it) } ?: 0
            val dua = nomor != null && "bekal" in x.label; val ket = listOfNotNull(x.pendamping.joinToString(", ").takeIf { it.isNotEmpty() }, "bekal semalam".takeIf { x.bekal })
            Tugas(Jenis.MAKAN, j, j - .5f - menit / 60f, jam.getOrNull(i + 1)?.minus(.25f) ?: 23.9f, x.nama, ket.joinToString(", ").replaceFirstChar { it.uppercase() }, i in sudah, i, nomor, menit, sekalian = takaran(nomor, dua) + if (nomor != null && x.jenis == "malam") sekalian(t, "Masak 2 porsi, 1 buat bekal besok".takeIf { dua }) else emptyList()) } }
    /** Lauk pengganti kadang beda porsi dengan rencananya. */
    private fun takaran(resep: Int?, dua: Boolean) = when (resep?.let { a.kali(p.lauk[it], dua) }) { .5f -> listOf("Cukup setengah resep"); 2f -> listOf("Resepnya buat 1 porsi, jadi takarannya dobel"); else -> emptyList() }
    private fun malam(t: LocalDate, jam: Float): Tugas? { val cair = a.cairkan(t); val oat = a.rendamOat(t); if (cair.isEmpty() && oat == 0) return null
        val pindah = "Pindahkan ${cair.gabung()} ke kulkas bawah"; val rendam = "Rendam oat buat $oat hari"
        return Tugas(Jenis.MALAM, jam, jam - .75f, 23.99f, if (cair.isEmpty()) rendam else pindah, if (cair.isEmpty()) "Taruh di kulkas" else if (oat > 0) rendam else "Biar besok sudah cair", c.cek(kunciMalam(t))) }

    companion object {
        /** Yang sedang waktunya. Kalau ada beberapa, yang paling baru mulai. Kalau belum ada, yang berikutnya. */
        fun sekarang(daftar: List<Tugas>, jam: Float): Tugas? { val belum = daftar.filter { !it.selesai && jam < it.akhir }; val waktunya = belum.filter { jam >= it.mulai }
            // Timbang hanya berguna sebelum makan, jadi didahulukan.
            return waktunya.firstOrNull { it.jenis == Jenis.TIMBANG } ?: waktunya.maxByOrNull { it.mulai } ?: belum.minByOrNull { it.mulai } }
    }
}
fun List<String>.gabung() = if (size < 2) joinToString("") else dropLast(1).joinToString(", ") + " dan " + last()
