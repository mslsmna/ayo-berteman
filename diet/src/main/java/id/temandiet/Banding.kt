package id.temandiet

/** Satu baris "yang berubah": angka sekarang dan angka sesudah profilnya disimpan. */
class Beda(val nama: String, val lama: String, val baru: String, val ket: String = "")

private val PECAHAN = mapOf(.25 to "¼", .5 to "½", .75 to "¾")
/** 0,75 jadi "¾", dan 1,25 jadi "1¼". */
fun tulisPorsi(f: Double): String { val utuh = f.toInt(); val sisa = PECAHAN[f - utuh] ?: return koma(f); return (if (utuh > 0) "$utuh" else "") + sisa }

/**
 * Dibandingkan di Senin pertama saat semuanya sudah berlaku: karbo, belanja, dan porsi lauk. Contoh lauknya diambil dari menu minggu itu,
 * dan cakalang didahulukan karena paling sering dimasak.
 */
fun bandingkan(lama: Selaras, baru: Selaras): List<Beda> {
    val t = berlaku(baru.hariIni, baru.mulai(0)).lauk; val b = baru.bulanBelanja(t); val p = baru.p; val f = lama.fase
    val a = lama.jatah(t); val j = baru.jatah(t); val hasil = mutableListOf(Beda("Kalori sehari", ribuan(a?.kkal ?: f.kkal), ribuan(j?.kkal ?: f.kkal)), Beda("Protein sehari", "${a?.protein ?: f.protein} g", "${j?.protein ?: f.protein} g"))
    val resep = lama.bulan(b).rencana.lauk.distinct().filter { lama.gramSekali(it, t) > 0 }; val contoh = resep.firstOrNull { p.lauk[it].kelompok == "cakalang" } ?: resep.firstOrNull()
    if (contoh != null) hasil += Beda("Lauk sekali makan", "${lama.gramSekali(contoh, t)} g", "${baru.gramSekali(contoh, t)} g", "contoh ${p.lauk[contoh].utama.first().first().let { namaPendek(it) }}, mentah")
    p.pokok.let { x -> x.find { "nasi" in it.nama } ?: x.firstOrNull() }?.let { x -> val g = { s: Selaras -> "${Math.round(x.matang * s.porsi(t).karbo / 10) * 10} g" }; hasil += Beda(kalimat(x.nama), g(lama), g(baru), "sekali makan, matang") }
    if (lama.porsi(t).ringan != baru.porsi(t).ringan) hasil += Beda("Sarapan dan snack", "${tulisPorsi(lama.porsi(t).ringan)} porsi", "${tulisPorsi(baru.porsi(t).ringan)} porsi")
    val ganti = lama.bulan(b).rencana.lauk.zip(baru.bulan(b).rencana.lauk).count { (x, y) -> x != y }; if (ganti > 0) hasil += Beda("Masakan diganti", "0", "$ganti", "dalam 2 minggu")
    return hasil + Beda("Belanja sebulan", ribuan(lama.sebulan(b)), ribuan(baru.sebulan(b)), "perkiraan, Rp") }
