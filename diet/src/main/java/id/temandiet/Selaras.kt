package id.temandiet

import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Besar porsi dibanding menu aslinya: lauk, karbo, lalu sarapan dan snack. */
data class Porsi(val lauk: Double, val karbo: Double, val ringan: Double) { companion object { val PAS = Porsi(1.0, 1.0, 1.0) } }
/** Rencana satu bulan belanja. `hasil` cuma ada kalau budget bulan itu diisi. */
class Bulan(val mulai: LocalDate, val porsi: Porsi, val rencana: Rencana, val belanja: List<JenisBelanja>, val hasil: HasilBudget?, val nilaiAwal: Nilai, val nilai: Nilai)

/** Fase 2 dan 3 mengurangi karbo makan siang dan malam. */
fun potongKarbo(m: Makan, fase: Int): Int { val potong = when (fase) { 1 -> .2; 2 -> .3; else -> 0.0 }; return if (m.label.startsWith("Makan") && "di luar" !in m.judul) (m.karbo * potong).roundToInt() else 0 }

/**
 * Menyesuaikan program ke profil, budget, dan yang nggak dimakan, dengan tanggal mulainya masing-masing: karbo dan snack besok,
 * daftar belanja di belanja bulan berikutnya, porsi lauk Senin sesudahnya. Selama belum ada yang diisi, semuanya persis punya program.
 */
class Selaras(val p: Program, val k: Keadaan, val hariIni: LocalDate, private val pasar: DaftarBahan) {
    private val belanjaMulai = LocalDate.parse(p.belanjaMulai); private val menuMulai = LocalDate.parse(p.mulai)
    private val seninPertama = belanjaMulai.plusDays((8L - belanjaMulai.dayOfWeek.value) % 7)
    private val duaMinggu = p.menuA + p.menuB
    val asal: Badan by lazy { val o = JSONObject(p.catatanAwal).getJSONObject("profil"); Badan(angka(o.ada("tb")), angka(o.ada("bb")), angka(o.ada("umur")).toInt(), o.ada("jk") != "P") }
    private val beratKini = k.berat.lastOrNull()?.nilai ?: k.beratAwal
    private fun nomorFase(berat: Double) = p.fase.indexOfFirst { berat > it.ke }.let { if (it < 0) p.fase.lastIndex else it }
    private val nomorFase = nomorFase(beratKini)
    /** Profil yang baru disimpan hari ini baru berlaku besok, jadi fase hari ini masih dari timbangan sebelumnya. */
    fun faseHari(t: LocalDate) = if (p.tanpaKode || t > hariIni || k.setelan.lastOrNull()?.tanggal != hariIni) nomorFase else nomorFase(beratPada(hariIni.minusDays(1)))

    /* ---- tanggal ---- */
    fun mulai(bulan: Int): LocalDate = belanjaMulai.plusDays(28L * bulan)
    fun bulanBelanja(t: LocalDate) = maxOf(0, selisih(belanjaMulai, t).floorDiv(28))
    /** Lauk dua mingguan masuk plastik dulu, jadi baru dimakan mulai Senin sesudah belanjanya. */
    fun bulanLauk(t: LocalDate) = maxOf(0, selisih(seninPertama, t).floorDiv(28))
    private fun untukBelanja(bulan: Int): Setelan? = k.setelan.lastOrNull { it.tanggal <= mulai(bulan) } ?: if (p.tanpaKode) k.setelan.firstOrNull() else null
    private fun untukHari(t: LocalDate): Setelan? = k.setelan.lastOrNull { it.tanggal < t } ?: if (p.tanpaKode) k.setelan.firstOrNull() else null

    /* ---- jatah ---- */
    private fun beratPada(t: LocalDate) = k.berat.lastOrNull { it.tanggal <= t }?.nilai ?: k.beratAwal
    /**
     * Membetulkan umur atau tinggi beberapa angka cuma menggeser angka program. Kalau gendernya beda, atau tinggi dan umurnya jauh, itu orang lain,
     * jadi jatahnya dihitung dari awal seperti di HP tanpa kode.
     */
    private fun koreksi(s: Setelan) = !p.tanpaKode && s.badan.orangSama(asal)
    private fun hitung(s: Setelan, berat: Double): Jatah { val f = p.fase[nomorFase]
        return jatah(s.badan.copy(berat = berat), s.target, if (!koreksi(s)) null else Dasar(asal.copy(berat = berat.coerceIn(p.fase.last().ke.toDouble(), p.fase.first().dari.toDouble())), f.kkal, f.protein)) }
    /** Dihitung ulang tiap bulan belanja dari timbangan terakhir. Yang membatalkan defisit berlaku langsung. */
    private fun jatahDari(s: Setelan, bulan: Int, harian: Boolean): Jatah = (if (harian) hitung(s, beratKini).takeIf { it.tahan != null } else null) ?: hitung(s, beratPada(maxOf(s.tanggal, mulai(bulan))))
    /** Jatah satu hari, atau null kalau profilnya belum pernah diubah dan yang berlaku angka program. */
    fun jatah(t: LocalDate): Jatah? = untukHari(t)?.let { jatahDari(it, bulanBelanja(t), true) }
    fun jatahBelanja(bulan: Int): Jatah? = untukBelanja(bulan)?.let { jatahDari(it, bulan, mulai(bulan) >= hariIni) }
    /** Fase programnya masih berlaku. Buat orang lain jatahnya satu angka sampai targetnya, tanpa fase. */
    val pakaiFase: Boolean get() = !p.tanpaKode && (k.setelan.lastOrNull()?.let { koreksi(it) } ?: true)
    /** Fase sekarang dengan angka dari profil. */
    val fase: Fase get() { val f = p.fase[faseHari(hariIni)]; val j = jatah(hariIni); if (j == null || j.kkal == f.kkal && j.protein == f.protein) return f; val lemak = f.lemak * j.kkal / f.kkal
        return Fase(f.nama, f.dari, f.ke, j.kkal, j.protein, maxOf(0, (j.kkal - j.protein * 4 - lemak * 9) / 4), lemak, j.turun, f.minggu) }

    /* ---- yang nggak dimakan ---- */
    private fun kena(b: String, s: Setelan?) = s != null && s.nggak.any { kenaPantangan(b, it) }
    fun nggak(b: String, t: LocalDate) = kena(b, untukHari(t))

    /* ---- masakan dua minggu ---- */
    /** Satu kali masak: hari dan nomor makannya di dua minggu itu. Bekal besoknya memakai masakan yang sama. */
    private class Masak(val hari: Int, val ke: Int, val lauk: Int, val dua: Boolean)
    private val masakan: List<Masak> = duaMinggu.flatMapIndexed { d, h -> h.makan.mapIndexedNotNull { i, m -> if (m.resep == null || m.bekal && semalam(d)?.resep != null) null else Masak(d, i, m.resep, !m.bekal && "bekal" in m.label) } }
    private fun semalam(d: Int): Makan? = duaMinggu[(d + 13) % 14].makan.lastOrNull()
    private val nomorMasak = masakan.withIndex().associate { (n, m) -> (m.hari to m.ke) to n }
    private fun masakanUntuk(d: Int, i: Int, m: Makan): Int? = if (m.resep == null) null else if (m.bekal && semalam(d)?.resep != null) nomorMasak[(d + 13) % 14 to duaMinggu[(d + 13) % 14].makan.lastIndex] else nomorMasak[d to i]
    private val asli = Rencana(masakan.map { it.lauk })
    private fun porsiResep(r: Resep) = if (r.porsi.startsWith("1")) 1 else 2

    /* ---- karbo ---- */
    private val singkong: Pokok? = pasar.cari("Singkong")?.let { s -> val k = p.pokok.filter { it.barang != "Beras merah" }.mapNotNull { x -> pasar.cari(x.barang)?.let { x.mentah * it.gizi[0] / s.gizi[0] } }; if (k.isEmpty() || p.pokok.any { it.barang == s.nama }) null else Pokok("singkong", s.nama, (k.average() / 10).roundToInt() * 10) }
    val pokok: List<Pokok> = p.pokok + listOfNotNull(singkong)
    private fun giziKarbo(nama: String): List<Double> { val x = pokok.find { it.nama == nama } ?: return NOL; val b = pasar.cari(x.barang) ?: return NOL; return b.gizi.map { it * x.mentah / 100 } }
    /** Karbo yang per kalorinya lebih mahal dari singkong, yang paling boros duluan. */
    private fun bisaMurah(s: Setelan?): List<String> = synchronized(murahKini) { murahKini.getOrPut(s) { cariMurah(s) } }
    private val murahKini = HashMap<Setelan?, List<String>>()
    private fun cariMurah(s: Setelan?): List<String> { val x = singkong ?: return emptyList(); if (kena(x.barang, s)) return emptyList(); fun tiapKkal(b: String): Double = pasar.cari(b)?.let { hargaBahan(b, it) / (it.isi * it.bersih * it.gizi[0]) } ?: 0.0
        return p.pokok.filter { "beras" !in it.barang.lowercase() && tiapKkal(it.barang) > tiapKkal(x.barang) }.sortedByDescending { tiapKkal(it.barang) }.map { it.nama } }
    private fun hargaBahan(nama: String, b: Bahan) = k.harga[nama] ?: p.belanja.flatMap { it.barang }.find { it.nama == nama }?.hargaAwal ?: b.harga

    /* ---- porsi ---- */
    /** Sarapan dan snack dua minggu. Yang dihitung per butir dibulatkan, jadi dijumlah satu per satu, lalu hasil tiap porsi diingat karena mencari menu yang muat menanyakannya ribuan kali. */
    private class Ringan(val isi: List<Makan>) { private val jumlah = HashMap<Double, DoubleArray>()
        fun pada(f: Double): DoubleArray = synchronized(jumlah) { jumlah.getOrPut(f) { isi.map { it to porsiJudul(it.judul, f).second }.let { l -> doubleArrayOf(l.sumOf { (m, x) -> m.kkal * x } / 14, l.sumOf { (m, x) -> m.protein * x } / 14) } } } }
    /** Rata-rata sehari dalam kkal dan protein: lauk, karbo, sarapan dan snack, lalu sisanya yang tidak ikut berubah. */
    private class Rata(val lauk: DoubleArray, val karbo: DoubleArray, private val ringan: Ringan, val lain: DoubleArray) { val kkal get() = lauk[0] + karbo[0] + ringan(1.0)[0] + lain[0]; val protein get() = lauk[1] + karbo[1] + ringan(1.0)[1] + lain[1]
        fun ringan(f: Double) = ringan.pada(f)
        fun dengan(f: Porsi) = ringan(f.ringan).let { s -> (lauk[0] * f.lauk + karbo[0] * f.karbo + s[0] + lain[0]) to (lauk[1] * f.lauk + karbo[1] * f.karbo + s[1] + lain[1]) } }
    private fun rata(r: Rencana): Rata { val l = DoubleArray(2); tiapMasak.forEachIndexed { n, kali -> val g = p.lauk[r.lauk[n]].gizi; l[0] += g[0] * kali / 14.0; l[1] += g[1] * kali / 14.0 }; val (c, s, x) = rataTetap; return Rata(l, c, s, x) }
    /** Berapa kali tiap masakan dimakan dalam dua minggu. */
    private val tiapMasak: IntArray by lazy { IntArray(masakan.size).also { a -> duaMinggu.forEachIndexed { d, h -> h.makan.forEachIndexed { i, m -> masakanUntuk(d, i, m)?.let { a[it]++ } } } } }
    /** Karbo, sarapan dan snack, lalu sisanya: sama saja apa pun lauknya. */
    private val rataTetap: Triple<DoubleArray, Ringan, DoubleArray> by lazy { val c = DoubleArray(2); val s = mutableListOf<Makan>(); val x = DoubleArray(2)
        duaMinggu.forEachIndexed { d, h -> h.makan.forEach { m0 -> val m = dimakan(d, m0)
            if (m.resep != null) { val g = p.lauk[m.resep].gizi; val kb = karboMakan(m); c[0] += kb[0]; c[1] += kb[1]; x[0] += m.kkal - g[0] - kb[0]; x[1] += m.protein - g[1] - kb[1] }
            else if (ringan(m)) s += m else { x[0] += m.kkal.toDouble(); x[1] += m.protein.toDouble() } } }
        listOf(c, x).forEach { a -> a.indices.forEach { a[it] /= 14.0 } }; Triple(c, Ringan(s), x) }
    private fun ringan(m: Makan) = m.resep == null && (m.jenis == "sarapan" || m.jenis.startsWith("snack"))
    /** Yang dimakan: bekal memakai masakan semalam. */
    private fun dimakan(d: Int, m: Makan) = if (m.bekal) semalam(d)?.takeIf { it.resep != null } ?: m else m
    /** Gizi karbo di satu makan. */
    private fun karboMakan(m: Makan): List<Double> { val g = giziKarbo(m.pokok); val ada = maxOf(0.0, m.kkal - (m.resep?.let { p.lauk[it].gizi[0] } ?: 0).toDouble()); return if (g[0] <= 0) NOL else g.map { it * minOf(g[0], ada) / g[0] } }
    private val rataAsli by lazy { rata(asli) }
    /** Kalori yang dikurangi catatan fase tiap hari. Begitu porsinya dihitung dari profil, potongan ini sudah termasuk di takaran karbonya. */
    private val potongRata by lazy { duaMinggu.withIndex().sumOf { (d, h) -> h.makan.sumOf { potongKarbo(dimakan(d, it), nomorFase) * 4 } } / 14.0 }
    /** Rata-rata sehari yang dituju. `koreksi` berarti masih orang yang sama, jadi lauk dan snack-nya tetap dan cuma karbonya yang bergeser. */
    private class Tuju(val kkal: Double, val protein: Double, val koreksi: Boolean)
    /** Rata-rata menu program tidak persis angka fasenya, dan untuk koreksi kecil jarak itu dijaga. Tanpa defisit selalu penuh. */
    private fun tuju(s: Setelan?, j: Jatah?): Tuju { val f = p.fase[nomorFase]; val kkal = rataAsli.kkal - potongRata; if (s == null || j == null) return Tuju(kkal, rataAsli.protein, true)
        return if (!koreksi(s) || j.tahan != null) Tuju(j.kkal.toDouble(), j.protein.toDouble(), false) else Tuju(kkal + j.kkal - f.kkal, rataAsli.protein * j.protein / f.protein, true) }
    /**
     * Buat orang lain semua bagian naik turun sebanding dengan kalorinya, dan lauknya tidak pernah kurang dari yang dibutuhkan proteinnya. Sarapan dan snack
     * per seperempat porsi supaya gampang ditakar, lalu karbo menutup selisihnya. `laukTetap` dipakai selama yang dimakan masih isi plastik yang lama.
     */
    private fun cari(x: Tuju, r: Rata, laukTetap: Double? = null): Porsi { if (rataAsli.lauk[0] <= 0 || (laukTetap ?: 1.0) == 1.0 && abs(x.kkal - rataAsli.kkal + potongRata) < .5 && abs(x.protein - rataAsli.protein) < .5) return Porsi.PAS
        fun per20(v: Double) = (v * 20).roundToInt() / 20.0
        val rasio = x.kkal / r.kkal; val sisaProtein = r.protein - r.lauk[1]
        val l = laukTetap ?: (if (x.koreksi) per20(x.protein / rataAsli.protein) else maxOf(per20(rasio), ceil((x.protein - sisaProtein * rasio) / r.lauk[1] * 20 - .3) / 20)).coerceIn(.5, 2.0)
        val sisa = x.kkal - r.lain[0] - r.lauk[0] * l; if (r.karbo[0] <= 0) return Porsi(l, 1.0, (rasio * 4).roundToInt().coerceIn(2, 6) / 4.0)
        fun karbo(s: Double) = (sisa - r.ringan(s)[0]) / r.karbo[0]
        val rata = sisa / (r.karbo[0] + r.ringan(1.0)[0])
        val s = if (x.koreksi && karbo(1.0) in .4..2.0) 1.0 else SEPEREMPAT.minBy { s -> karbo(s).let { c -> abs(c - rata) + if (c !in .4..2.0) 5 else 0 } }
        return Porsi(l, karbo(s).coerceIn(.25, 2.5), s) }
    private val porsiKini = HashMap<LocalDate, Porsi>()
    @Synchronized fun porsi(t: LocalDate): Porsi = porsiKini.getOrPut(t) { val s = untukHari(t); val b = bulan(bulanLauk(t)); if (s == null && b.porsi == Porsi.PAS) Porsi.PAS else cari(tuju(s, jatah(t)), rata(b.rencana), b.porsi.lauk) }

    /** Menu menurut rencana: masakannya sudah ikut budget dan yang nggak dimakan, porsinya belum. */
    fun rencana(t: LocalDate): HariMenu { val n = selisih(menuMulai, t); val d = maxOf(0, n) % 14; val dasar = duaMinggu[d]; val r = bulan(bulanLauk(t)).rencana; if (r === asli) return dasar; val murah = bisaMurah(untukBelanja(bulanLauk(t))).take(r.murah)
        return HariMenu(dasar.makan.mapIndexed { i, m -> val e = masakanUntuk(d, i, m)?.let { r.lauk[it] } ?: return@mapIndexed m; val x = if (m.pokok in murah) singkong!!.nama else m.pokok; if (e == m.resep && x == m.pokok) m else gantiLauk(m, e, x) }) }
    private fun gantiLauk(m: Makan, e: Int, pokok: String): Makan { val a = p.lauk[m.resep!!].gizi; val b = p.lauk[e].gizi
        return m.copy(judul = listOf(p.lauk[e].judul, pokok, m.sayur).filter { it.isNotEmpty() }.joinToString(" + "), kkal = m.kkal - a[0] + b[0], protein = m.protein - a[1] + b[1], karbo = m.karbo - a[2] + b[2], lemak = m.lemak - a[3] + b[3], resep = e, pokok = pokok) }

    /** Menyesuaikan besar porsi satu makan. Selama porsinya persis punya program, yang dipakai potongan karbo menurut fasenya. */
    fun terapkan(m: Makan, t: LocalDate): Makan { val f = porsi(t); if (f == Porsi.PAS) return potongKarbo(m, faseHari(t)).let { k -> if (k == 0) m else m.copy(kkal = m.kkal - k * 4, karbo = m.karbo - k) }
        if (m.resep != null) { val g = p.lauk[m.resep].gizi; val kb = karboMakan(m); fun naik(i: Int) = ((f.lauk - 1) * g[i] + (f.karbo - 1) * kb[i]).roundToInt()
            return m.copy(kkal = m.kkal + naik(0), protein = m.protein + naik(1), karbo = maxOf(0, m.karbo + naik(2)), lemak = maxOf(0, m.lemak + naik(3))) }
        if (!ringan(m) || f.ringan == 1.0) return m; val (judul, kali) = porsiJudul(m.judul, f.ringan); fun x(v: Int) = (v * kali).roundToInt()
        return m.copy(judul = judul, kkal = x(m.kkal), protein = x(m.protein), karbo = x(m.karbo), lemak = x(m.lemak), porsi = if (judul != m.judul) 1.0 else kali) }

    /** Resep dengan takaran buat porsi yang berlaku di tanggal itu: bahan utamanya saja untuk lauk, semuanya untuk sarapan dan snack. */
    fun resep(i: Int, t: LocalDate): Resep { val r = p.semuaResep[i]; val lauk = i < p.lauk.size; if (!lauk && i >= p.lauk.size + p.minuman.size) return r; val f = if (lauk) bulan(bulanLauk(t)).porsi.lauk else porsi(t).ringan; if (f == 1.0) return r
        val utama = r.utama.flatten().toSet(); val bahan = r.bahan.mapIndexed { n, b -> if (!lauk || r.butuh.getOrNull(n).orEmpty().any { g -> g.any { it in utama } }) skalaBaris(b, f) else b }
        return Resep(r.judul, r.porsi, r.waktu, bahan, r.langkah, r.pasangan, r.simpan, r.catatan, r.gizi.map { (it * f).roundToInt() }, r.butuh, r.kelompok, r.utama, r.tempat, r.isi, r.gram + (if (lauk) (gramUtama[i].sum() * (f - 1)).roundToInt() else 0), r.cara) }
    fun gramMasak(i: Int, t: LocalDate): Double = gramUtama[i].sum() * bulan(bulanLauk(t)).porsi.lauk
    /** Gram lauk mentah sekali makan. Nol kalau resepnya tidak menyebut gram. */
    fun gramSekali(i: Int, t: LocalDate): Int = (gramMasak(i, t) / porsiResep(p.lauk[i]) / 10).roundToInt() * 10

    /* ---- belanja ---- */
    fun harga(b: Barang) = k.harga[b.tampil] ?: b.hargaAwal
    fun biaya(b: Barang) = if (b.kali != null) (harga(b) * b.kali).roundToInt() else harga(b)
    private fun sebulan(daftar: List<JenisBelanja>) = daftar.sumOf { d -> d.barang.sumOf { biaya(it) } * kaliSebulan(d) }.roundToInt()
    private val jadwalTetap = p.belanja.filter { it.tiap > 0 }.flatMap { d -> d.barang.map { it.nama } }.toSet()
    /** Gram bahan utama satu resep, menurut kelompok barangnya. Telur dihitung 55 g sebutir. */
    private val gramUtama: List<List<Double>> by lazy { p.lauk.map { r -> r.utama.map { g -> r.bahan.indices.filter { i -> r.butuh.getOrNull(i).orEmpty().any { x -> x.any { it in g } } }.sumOf { gramBaris(r.bahan[it]) } } } }
    private fun pilihBarang(g: List<String>, s: Setelan?) = g.firstOrNull { it in jadwalTetap && !kena(it, s) } ?: g.firstOrNull { !kena(it, s) }
    /** Pemakaian dua minggu tiap bahan yang jumlahnya ikut porsi. */
    private fun pakai(r: Rencana, f: Porsi, s: Setelan?): Map<String, Double> { val o = HashMap(synchronized(tetapKini) { tetapKini.getOrPut(Triple(r.murah, f, s)) { pakaiTetap(r.murah, f, s) } }); val dipilih = HashMap<List<String>, String?>()
        masakan.forEachIndexed { n, m -> val x = p.lauk[r.lauk[n]]; x.utama.forEachIndexed { i, g -> dipilih.getOrPut(g) { pilihBarang(g, s) }?.let { o.merge(it, gramUtama[r.lauk[n]][i] * (if (m.dua) 2 else 1) / porsiResep(x) * f.lauk, Double::plus) } } }
        return o }
    private val tetapKini = HashMap<Triple<Int, Porsi, Setelan?>, HashMap<String, Double>>()
    /** Bagian yang sama saja apa pun lauknya: karbo, sarapan, dan snack. Dihitung sekali, karena mencari menu yang muat mencoba ribuan susunan lauk. */
    private fun pakaiTetap(kaliMurah: Int, f: Porsi, s: Setelan?): HashMap<String, Double> { val o = HashMap<String, Double>(); val murah = bisaMurah(s).take(kaliMurah)
        duaMinggu.forEachIndexed { d, h -> h.makan.forEach { m0 -> val m = dimakan(d, m0)
            if (m.resep != null) pokok.find { it.nama == if (m.pokok in murah) "singkong" else m.pokok }?.let { o.merge(it.barang, it.mentah * f.karbo, Double::plus) }
            else p.cadangan[m.jenis]?.let { daftar -> val c = daftar.find { it.makan.judul == m.judul }?.takeIf { it.butuh.all { g -> pilihBarang(g, s) != null } } ?: daftar.firstOrNull { it.butuh.isNotEmpty() && it.butuh.all { g -> pilihBarang(g, s) != null } }
                c?.butuh?.forEach { g -> val b = pilihBarang(g, s)!!; val porsi = if (b == "Telur") (Regex("(\\d+) telur").find(c.makan.judul)?.groupValues?.get(1)?.toDouble() ?: 2.0) * 55 else pokok.find { it.barang == b }?.mentah?.toDouble() ?: 100.0; o.merge(b, porsi * f.ringan, Double::plus) } } } }
        return o }
    private val pakaiAsli by lazy { pakai(asli, Porsi.PAS, null) }
    private fun daftar(r: Rencana, f: Porsi, s: Setelan?): List<JenisBelanja> { if (r.lauk == asli.lauk && r.murah == 0 && f == Porsi.PAS && s?.nggak.isNullOrEmpty()) return p.belanja; val kini = pakai(r, f, s); val baru = kini.keys.filter { b -> b !in pakaiAsli && p.belanja.none { d -> d.barang.any { it.nama == b } } }
        return p.belanja.map { d -> val isi = d.barang.mapNotNull { b -> if (kena(b.nama, s)) return@mapNotNull null; val dulu = pakaiAsli[b.nama]; val x = kini[b.nama]; if (dulu == null) return@mapNotNull if (x == null || d.tiap == 0 || b.kali == null) b else cukupkan(b, x * d.tiap / 14); if (x == null) return@mapNotNull if (d.tiap == 0) b else null; if (d.tiap == 0 || b.kali == null || abs(x / dulu - 1) < .005) b else b.jumlahkan(naik(b.kali * x / dulu, b)) }
            // Karbo pengganti masuk ke daftar tempat karbo yang digantikannya.
            val tambah = baru.filter { b -> d.barang.any { x -> p.pokok.any { it.barang == x.nama && "beras" !in x.nama.lowercase() } } }.mapNotNull { nama -> pasar.cari(nama)?.let { b -> val n = pasar.beli(b, kini.getValue(nama) * b.bersih * d.tiap / 14).banyak; Barang(b.nama, "${koma(n)} ${b.satuan}", b.cara, "", n, b.satuan, b.harga) } }
            JenisBelanja(d.id, d.nama, d.tiap, d.sesudah, isi + tambah) } }
    /** Barang yang ada di daftar tapi tadinya tidak dipakai menu: ditambah kalau tidak cukup buat sekian gram. */
    private fun cukupkan(b: Barang, gram: Double): Barang { val x = pasar.cari(b.nama) ?: return b; if (x.kelompok != "laut" && x.kelompok != "lauk") return b; val satu = if (b.satuan.lowercase() in SATUAN_TIMBANG) 1000 else x.isi; val perlu = gram / satu; return if (b.kali!! >= perlu) b else b.jumlahkan(naik(perlu, b)) }
    private fun naik(v: Double, b: Barang): Double { val langkah = if (b.satuan.lowercase() in SATUAN_TIMBANG) .1 else if (b.kali!! % 1.0 == 0.0) 1.0 else .5; return (ceil(v / langkah - 1e-6) * langkah * 100).roundToInt() / 100.0 }

    private val budgetBulan = BudgetBulan(belanjaMulai, k.budget, 0)
    /** Budget satu bulan. Nol berarti belum diisi, jadi menunya tidak diutak-atik. */
    fun budget(bulan: Int) = budgetBulan.untuk(bulan)
    fun bolehUbahBudget(bulan: Int) = budgetBulan.bolehUbah(bulan, hariIni)
    fun pilihanBulan() = budgetBulan.pilihan(hariIni)
    fun belanja(bulan: Int) = bulan(bulan).belanja
    private val bulanKini = HashMap<Int, Bulan>()
    /** Meneruskan hasil hitungan sebelumnya, kalau yang berubah cuma barang yang ditukar waktu belanja. */
    fun lanjutkan(lama: Selaras) { val x = synchronized(lama) { HashMap(lama.bulanKini) }; synchronized(this) { bulanKini.putAll(x) } }
    @Synchronized fun bulan(b: Int): Bulan = bulanKini.getOrPut(b) { val s = untukBelanja(b); val x = tuju(s, jatahBelanja(b)); val f = cari(x, rataAsli); val awal = tanpaPantangan(s)
        fun nilai(r: Rencana): Nilai { val (kkal, protein) = rata(r).dengan(f); return Nilai(sebulan(daftar(r, f, s)), protein, kkal - if (f == Porsi.PAS) potongRata else 0.0) }
        val dulu = k.beku["${mulai(b)}"]?.takeIf { it.lauk.size == asli.lauk.size && it.lauk.all { e -> e in p.lauk.indices } }; val rupiah = budget(b); val awalnya = nilai(awal)
        val hasil = if (rupiah <= 0 || dulu != null || masakan.isEmpty()) null else Penyesuai(p.lauk.map { LaukBudget(it.judul, it.utama.firstOrNull()?.first() ?: "") }, awal, bisaMurah(s).size, x.protein.toInt(), x.kkal.roundToInt(), { bolehLauk(it, s) }, ::nilai).untuk(rupiah)
        val r = dulu ?: hasil?.rencana ?: awal; val pakaiAwal = r.lauk == asli.lauk && r.murah == 0; Bulan(mulai(b), f, if (pakaiAwal) asli else r, daftar(r, f, s), hasil, awalnya, if (r === awal) awalnya else nilai(r)) }
    private fun bolehLauk(e: Int, s: Setelan?) = p.lauk[e].utama.let { u -> u.isNotEmpty() && u.all { g -> g.any { it in jadwalTetap && !kena(it, s) } } }
    /** Rencana asli dengan lauk yang nggak dimakan diganti yang paling mirip dan paling jarang muncul. */
    private fun tanpaPantangan(s: Setelan?): Rencana { if (s == null || s.nggak.isEmpty()) return asli; val r = asli.lauk.toMutableList()
        fun kenaLauk(e: Int) = p.lauk[e].utama.any { g -> g.all { kena(it, s) } }
        if (r.none { kenaLauk(it) }) return asli
        r.indices.filter { kenaLauk(r[it]) }.forEach { n -> val dekat = setOf(r[(n + 1) % r.size], r[(n + r.size - 1) % r.size]); val mirip = p.mirip[p.lauk[r[n]].kelompok].orEmpty()
            p.lauk.indices.filter { bolehLauk(it, s) && !kenaLauk(it) }.minWithOrNull(compareBy({ it in dekat }, { e -> r.count { it == e } }, { e -> mirip.indexOf(p.lauk[e].kelompok).let { if (it < 0) 99 else it } }, { it }))?.let { r[n] = it } }
        return Rencana(r) }

    /** Belanja satu bulan, dengan barang yang ditukar waktu belanja. */
    fun kunjungan(bulan: Int): List<Kunjungan> { val awal = mulai(bulan)
        return belanja(bulan).flatMap { d -> when (d.tiap) { 0 -> emptyList(); 84 -> if (bulan % 3 == 0) listOf(tukarkan(Kunjungan(d, awal))) else emptyList(); else -> (0 until 28 step d.tiap).filter { it + d.tiap / 2 < 28 }.map { tukarkan(Kunjungan(d, awal.plusDays(it.toLong()))) } } } }
    private fun tukarkan(v: Kunjungan): Kunjungan { if (k.ganti.isEmpty() || v.jenis.barang.none { v.kunci(it.nama) in k.ganti }) return v
        return Kunjungan(JenisBelanja(v.jenis.id, v.jenis.nama, v.jenis.tiap, v.jenis.sesudah, v.jenis.barang.map { b -> k.ganti[v.kunci(b.nama)]?.let { nama -> pasar.semua.find { it.nama == nama } }?.let { setara(b, it) } ?: b }), v.tanggal) }
    /** Barang yang sama banyaknya, tapi dari bahan lain. */
    fun setara(b: Barang, ke: Bahan): Barang? { val dari = pasar.cari(b.nama) ?: return null; val satu = if (b.satuan.lowercase() in SATUAN_TIMBANG) 1000 else dari.isi; val bersih = (b.kali ?: 1.0) * satu * dari.bersih
        val n = pasar.beli(ke, pasar.setara(dari, ke, bersih.roundToInt()).toDouble()).banyak; return Barang(b.nama, "${koma(n)} ${ke.satuan}", ke.cara, "", n, ke.satuan, ke.harga, ke.nama) }
    /** Pengganti yang bisa dibeli waktu barangnya nggak dapat. Yang sudah ada di daftar hari itu di bawah, lalu yang cuma kadang ada. */
    fun penggantiBarang(b: String, t: LocalDate): List<Bahan> { val n = bulanBelanja(t); val s = untukBelanja(n); val daftar = kunjungan(n).filter { it.tanggal == t }.flatMap { it.jenis.barang }.mapNotNull { pasar.cari(it.nama)?.nama }.toSet()
        return pasar.pengganti(b) { !kena(it, s) }.sortedBy { if (it.kadang) 2 else if (it.nama in daftar) 1 else 0 } }
    /** Perkiraan belanja sebulan. Yang tidak terjadwal tidak ikut dihitung. */
    fun sebulan(bulan: Int): Int { val dasar = sebulan(belanja(bulan)); if (k.ganti.isEmpty()) return dasar; val awal = belanja(bulan).associateBy { it.id }
        return dasar + kunjungan(bulan).sumOf { v -> v.jenis.barang.filter { it.ganti.isNotEmpty() }.sumOf { b -> biaya(b) - (awal.getValue(v.jenis.id).barang.find { it.nama == b.nama }?.let { biaya(it) } ?: 0) } } }

    companion object {
        private val NOL = listOf(0.0, 0.0, 0.0, 0.0)
        private val SEPEREMPAT = listOf(1.0, .75, 1.25, .5, 1.5)
        private val SATUAN_TIMBANG = listOf("kg", "liter", "l")
        fun kaliSebulan(d: JenisBelanja) = when (d.tiap) { 0 -> 0.0; 84 -> 1 / 3.0; 10 -> 3.0; else -> 28.0 / d.tiap }
        /** "Ikan 250 g" jadi 250, "Telur 3 butir (±165 g)" jadi 165. */
        fun gramBaris(t: String): Double { val x = pisahTakaran(t).second.ifEmpty { t }; Regex("(\\d+(?:,\\d+)?) ?(kg|g|ml)\\b").find(x)?.let { return angka(it.groupValues[1]) * if (it.groupValues[2] == "kg") 1000 else 1 }
            return Regex("(\\d+) ?(butir|telur)").find(x)?.let { it.groupValues[1].toInt() * 55.0 } ?: 0.0 }
        private val PECAHAN = listOf("", "¼", "½", "¾")
        private fun tulisPecahan(v: Double): String { val n = maxOf(1, (v * 4).roundToInt()); return "${if (n >= 4) "${n / 4}" else ""}${PECAHAN[n % 4]}" }
        private fun bacaPecahan(t: String): Double = angka(t.filter { it !in "¼½¾" }) + t.sumOf { c -> when (c) { '¼' -> .25; '½' -> .5; '¾' -> .75; else -> 0.0 } }
        /** "Cakalang 400 g" jadi "Cakalang 300 g", "Telur 3 butir (±165 g)" jadi "Telur 2 butir (±110 g)". Baris tanpa takaran tetap. */
        fun skalaBaris(t: String, f: Double): String { val (nama, takar) = pisahTakaran(t); if (takar.isEmpty() || !takar[0].let { it.isDigit() || it in "¼½¾±" }) return t; fun gram(v: Double) = if (v < 50) maxOf(5, (v / 5).roundToInt() * 5) else (v / 10 + 1e-6).toInt() * 10
            val butir = Regex("^(\\d+) ?butir").find(takar); val rasio = butir?.groupValues?.get(1)?.toInt()?.let { n -> maxOf(1, (n * f).roundToInt()) / n.toDouble() } ?: f; var pertama = true
            val baru = Regex("(±?)([\\d,]*[¼½¾]?)( ?)(g|ml|[a-z]+)\\b").replace(takar) { m -> val (a, n, j, s) = m.destructured; if (n.isEmpty()) return@replace m.value; val v = bacaPecahan(n) * rasio; val hasil = a + (if (s == "g" || s == "ml") "${gram(v)}" else if (pertama) (if (butir != null) "${v.roundToInt()}" else tulisPecahan(v)) else n) + j + s; pertama = false; hasil }
            return if (t.startsWith("+ ")) "+ $baru $nama" else "$nama $baru" }
        /** "2 telur rebus" jadi "1 telur rebus". Judul tanpa jumlah tetap, dan porsinya ditulis terpisah. */
        fun porsiJudul(judul: String, f: Double): Pair<String, Double> { val x = Regex("^(\\d+)( [a-z][^+,]*)$").find(judul) ?: return judul to f; val n = x.groupValues[1].toInt(); if (n > 12) return judul to f; val baru = maxOf(1, (n * f - .01).roundToInt()); return "$baru${x.groupValues[2]}" to baru / n.toDouble() }
    }
}
