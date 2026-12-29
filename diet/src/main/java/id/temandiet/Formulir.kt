package id.temandiet

import java.time.LocalDate

/** Isian halaman profil sebelum disimpan. Angkanya masih teks, supaya yang baru setengah diketik tidak hilang. */
data class Formulir(val tinggi: String = "", val berat: String = "", val umur: String = "", val target: String = "", val laki: Boolean? = null, val hamil: Boolean = false, val nggak: List<String> = emptyList()) {
    /** Kolom pertama yang isinya tidak masuk akal, dan kalimatnya. Yang masih kosong belum dianggap salah. */
    private val keliru: Pair<String, String>? get() {
        if (tinggi.isNotBlank()) salahIsian(angka(tinggi), 60.0, 30, 0.0)?.let { return "tinggi" to it }
        if (berat.isNotBlank()) salahIsian(165.0, angka(berat), 30, 0.0)?.let { return "berat" to it }
        if (umur.isNotBlank()) salahIsian(165.0, 60.0, angka(umur).toInt(), 0.0)?.let { return "umur" to it }
        if (target.isNotBlank() && tinggi.isNotBlank()) salahIsian(angka(tinggi), 60.0, 30, angka(target))?.let { return "target" to it }
        return null }
    val kolomSalah: String? get() = keliru?.first
    val salah: String? get() = keliru?.second
    val badan: Badan? get() = if (tinggi.isBlank() || berat.isBlank() || umur.isBlank() || laki == null || keliru != null) null else Badan(angka(tinggi), angka(berat), angka(umur).toInt(), laki, hamil && !laki)
    fun setelan(t: LocalDate): Setelan? = badan?.let { Setelan(t, it, angka(target), nggak) }
    fun sama(s: Setelan): Boolean { val a = setelan(s.tanggal) ?: return false; val b = dari(s).setelan(s.tanggal) ?: return false; return a.badan == b.badan && a.target == b.target && a.nggak == b.nggak }

    fun pilih(nama: String) = copy(nggak = if (nama in nggak) nggak - nama else nggak + nama)
    /** Bahan yang ditulis sendiri. Yang kosong atau sudah ada dilewati. */
    fun tulis(teks: String): Formulir { val x = teks.trim().replace(Regex("\\s+"), " ").replaceFirstChar { it.uppercase() }; return if (x.isEmpty() || nggak.any { it.equals(x, true) }) this else copy(nggak = nggak + x) }

    fun simpan(): List<String> = listOf(tinggi, berat, umur, target, when (laki) { true -> "L"; false -> "P"; null -> "" }, if (hamil) "1" else "") + nggak
    companion object {
        val PILIHAN = listOf("Udang", "Cumi", "Telur", "Susu", "Kacang", "Pedas")
        fun buka(x: List<String>): Formulir? = if (x.size < 6) null else Formulir(x[0], x[1], x[2], x[3], when (x[4]) { "L" -> true; "P" -> false; else -> null }, x[5].isNotEmpty(), x.drop(6))
        fun dari(s: Setelan) = Formulir(koma(s.badan.tinggi), koma(s.badan.berat), "${s.badan.umur}", if (s.target > 0) koma(s.target) else "", s.badan.laki, s.badan.hamil, s.nggak)
    }
}
