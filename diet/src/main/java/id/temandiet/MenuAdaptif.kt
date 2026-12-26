package id.temandiet

import java.time.DayOfWeek
import java.time.LocalDate

/** Satu kali belanja: daftarnya dan tanggalnya. Tanpa tanggal berarti dibeli kalau lagi ada. */
class Kunjungan(val jenis: JenisBelanja, val tanggal: LocalDate?) {
    fun kunci(b: String) = "b_${tanggal ?: "kapan"}_$b"
    fun kunciPulang(i: Int) = "s_${tanggal}_${jenis.id}_$i"
}

/**
 * Menyusun menu dari bahan yang benar-benar ada. Centang di daftar belanja berarti barangnya ada, tidak dicentang berarti tidak ada.
 * Daftar yang belum disentuh sama sekali dianggap belum dibelanjakan, jadi menunya tetap menurut rencana.
 */
class MenuAdaptif(private val h: Hitung) {
    private val p = h.p; private val c = h.c
    private val belanjaMulai: LocalDate = LocalDate.parse(p.belanjaMulai)
    private var cap = ""; private val adaKini = HashMap<String, Boolean>(); private val menuKini = HashMap<LocalDate, HariMenu>()
    /** Hasil hitungan dipakai ulang sampai catatan, hari, atau fasenya berubah. */
    private fun segarkan() { val k = "${c.versi} ${hariIni()}"; if (k != cap) { cap = k; adaKini.clear(); menuKini.clear() } }

    /* ---- jadwal belanja ---- */
    fun siklus(t: LocalDate) = maxOf(0, selisih(belanjaMulai, t).floorDiv(28))
    private fun kunjungan(k: Int): List<Kunjungan> { val awal = belanjaMulai.plusDays(28L * k)
        return p.belanja.flatMap { d -> when (d.tiap) { 0 -> emptyList(); 84 -> if (k % 3 == 0) listOf(Kunjungan(d, awal)) else emptyList(); else -> (0 until 28 step d.tiap).filter { it + d.tiap / 2 < 28 }.map { Kunjungan(d, awal.plusDays(it.toLong())) } } } }
    /** Belanja sebulan berjalan. Mendekati akhir, belanja bulan berikutnya ikut tampil. */
    val jadwal: List<Kunjungan> get() { val t = hariIni(); val k = siklus(t); return kunjungan(k) + if (selisih(t, belanjaMulai.plusDays(28L * (k + 1))) <= 4) kunjungan(k + 1).filter { selisih(t, it.tanggal!!) <= 4 } else emptyList() }
    val kalauAda = p.belanja.filter { it.tiap == 0 }.map { Kunjungan(it, null) }
    /** Sudah ada yang dicentang atau dibatalkan di daftar ini. */
    fun disentuh(v: Kunjungan) = v.jenis.barang.any { c.cekAda(v.kunci(it.nama)) != null }

    /* ---- bahan yang ada ---- */
    private fun hitungAda(b: String): Boolean {
        if (b.startsWith("@")) return h.stokOnline.find { "@" + it.barang.id == b }?.let { it.sisa == null || it.sisa > 0 } ?: true
        kalauAda.find { v -> v.jenis.barang.any { it.nama == b } }?.let { v -> return c.cekAda(v.kunci(b)) ?: (h.hariKe(hariIni()) < (p.stokAwal[b] ?: -1000)) }
        val t = hariIni(); val k = siklus(t)
        return (k downTo maxOf(0, k - 3)).flatMap { kunjungan(it) }.filter { it.tanggal!! <= t && it.jenis.barang.any { x -> x.nama == b } }.sortedByDescending { it.tanggal }.firstOrNull { disentuh(it) }?.let { c.cek(it.kunci(b)) } ?: true
    }
    /** Ada tidaknya barang pada tanggal t. Kalau sebelum t ada jadwal belanja barang itu, dianggap sudah dibeli lagi. */
    fun ada(b: String, t: LocalDate = hariIni()): Boolean { segarkan(); if (adaKini.getOrPut(b) { hitungAda(b) }) return true
        val kini = hariIni(); return t > kini && (0..3).any { d -> kunjungan(siklus(kini) + d).any { it.tanggal!! > kini && it.tanggal <= t && it.jenis.barang.any { x -> x.nama == b } } } }
    /** Barang pertama yang kurang, atau null kalau semua kelompok terpenuhi. */
    fun kurang(butuh: List<List<String>>, t: LocalDate = hariIni()): String? = butuh.firstOrNull { g -> g.none { ada(it, t) } }?.first()
    fun bisa(r: Resep, t: LocalDate = hariIni()) = kurang(r.utama.ifEmpty { r.butuh.flatten() }, t) == null
    /** Pengganti untuk satu bahan resep, misalnya "kol iris". Null kalau bahannya ada. */
    fun pengganti(r: Resep, i: Int): String? { val k = r.butuh.getOrNull(i)?.filter { g -> g.none { ada(it) } } ?: return null; if (k.isEmpty()) return null
        return k.map { g -> p.ganti[g.first()]?.firstOrNull { (b, _) -> b.isEmpty() || ada(b) }?.second ?: "lewati" }.distinct().joinToString(", ") }

    /* ---- menu ---- */
    fun menu(t: LocalDate): HariMenu { segarkan(); return menuKini.getOrPut(t) { val dasar = rencana(t); HariMenu(dasar.makan.mapIndexed { i, _ -> makan(t, i) }) } }
    private fun rencana(t: LocalDate): HariMenu { val n = h.hariKe(t); return h.mingguMenu(n)[maxOf(0, n) % 7] }
    private fun makan(t: LocalDate, i: Int): Makan { val m = rencana(t).makan[i]
        c.makanTersimpan(t, i)?.let { return it }
        if (t < hariIni() && c.tukar(t, i) == null) return h.sesuaiFase(m)
        if (m.bekal && c.tukar(t, i) == null && h.hariKe(t) > 0) { val malam = t.minusDays(1).let { makan(it, rencana(it).makan.lastIndex) }
            if (malam.resep != null) return malam.copy(label = m.label, jenis = m.jenis, bekal = true, catatan = m.catatan) }
        return h.sesuaiFase(susun(m, t, c.tukar(t, i)))
    }
    private fun susun(m: Makan, t: LocalDate, tukar: Int?): Makan {
        val daftar = p.cadangan[m.jenis]
        if (daftar != null) {
            if (tukar != null && tukar in daftar.indices) return daftar[tukar].makan.copy(label = m.label)
            val semula = daftar.find { it.makan.judul == m.judul } ?: return m; val habis = kurang(semula.butuh, t) ?: return m
            return daftar.first { it !== semula && kurang(it.butuh, t) == null }.makan.copy(label = m.label, pengganti = habis)
        }
        val semula = m.resep?.let { p.lauk[it] } ?: return m
        val habis = kurang(semula.utama, t); val r = tukar?.let { p.lauk.getOrNull(it) } ?: if (habis == null) semula else gantiLauk(semula, t)
        val pokok = p.pokok.find { it.nama == m.pokok }.let { x -> if (x == null || ada(x.barang, t)) m.pokok else p.pokok.firstOrNull { ada(it.barang, t) }?.nama ?: "karbo yang ada" }
        val sayur = p.sayur.filter { it.nama.substringAfterLast(' ') in m.sayur }.let { x -> if (x.isEmpty() || x.all { ada(it.barang, t) }) m.sayur else (x.firstOrNull { ada(it.barang, t) } ?: p.sayur.firstOrNull { ada(it.barang, t) })?.nama ?: "sayur yang ada" }
        if (r === semula && pokok == m.pokok && sayur == m.sayur) return m
        val alasan = if (r !== semula && tukar == null) habis ?: "" else if (pokok != m.pokok) p.pokok.first { it.nama == m.pokok }.barang else if (sayur != m.sayur) p.sayur.first { it.nama.substringAfterLast(' ') in m.sayur && !ada(it.barang, t) }.barang else ""
        val lauk = r?.judul ?: "Lauk yang ada"; val a = semula.gizi; val b = r?.gizi ?: a
        return m.copy(judul = listOf(lauk, pokok, sayur).filter { it.isNotEmpty() }.joinToString(" + "), kkal = m.kkal - a[0] + b[0], protein = m.protein - a[1] + b[1], karbo = m.karbo - a[2] + b[2], lemak = m.lemak - a[3] + b[3], resep = r?.let { p.lauk.indexOf(it) }, pokok = pokok, sayur = sayur, pengganti = alasan,
            catatan = if (r == null) "Pilih ikan bakar, ayam tanpa kulit, atau telur, sekitar 150 g." else m.catatan)
    }
    /** Lauk yang paling mirip dan bahannya ada, bergantian supaya tidak itu-itu saja. */
    private fun gantiLauk(semula: Resep, t: LocalDate): Resep? {
        val dekat = (-1L..1L).flatMap { rencana(t.plusDays(it)).makan }.mapNotNull { it.resep }.map { p.lauk[it] }.toSet()
        for (k in p.mirip[semula.kelompok].orEmpty()) { val bisa = p.lauk.filter { it.kelompok == k && bisa(it, t) }; if (bisa.isNotEmpty()) { val baru = (bisa - dekat).ifEmpty { bisa }; return baru[t.toEpochDay().mod(baru.size)] } }
        return null
    }
    /** Pilihan tukar menu yang bahannya ada: nomor pilihan dan isinya. */
    fun pilihan(t: LocalDate, i: Int): List<Pair<Int, Makan>> { val m = rencana(t).makan[i]; val kini = menu(t).makan[i].judul
        return (p.cadangan[m.jenis]?.withIndex()?.filter { kurang(it.value.butuh, t) == null }?.map { it.index } ?: if (m.resep == null) emptyList() else p.lauk.indices.filter { bisa(p.lauk[it], t) }).map { it to h.sesuaiFase(susun(m, t, it)) }.filter { it.second.judul != kini } }
    /** Banyaknya makanan yang berbeda dari rencana, mulai hari ini sampai enam hari ke depan. */
    val berubah: Int get() { val t = maxOf(hariIni(), h.mulai); return (0L..6L).sumOf { d -> menu(t.plusDays(d)).makan.count { it.pengganti.isNotEmpty() } } }

    /* ---- persiapan ---- */
    /** Malam untuk memindahkan lauk ke kulkas, sekali jalan untuk satu atau dua hari berikutnya. Yang cair aman dimasak dalam dua hari. */
    private fun sampai(t: LocalDate) = when (t.dayOfWeek) { DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY -> 2L; DayOfWeek.SATURDAY -> 1L; else -> 0L }
    fun cairkan(t: LocalDate): List<String> = (1L..sampai(t)).map { t.plusDays(it) }.filter { it >= h.mulai }.flatMap { d -> menu(d).makan.filter { it.jenis in listOf("siang", "malam") && !it.bekal && it.resep != null } }
        .map { p.lauk[it.resep!!].kelompok }.filter { it !in listOf("telur", "tahu", "") }.map { if (it == "sapi") "daging sapi" else it }.distinct()
    /** Telur yang dikukus bareng nasi malam ini, cukup sampai malam mengukus berikutnya. */
    fun telur(t: LocalDate): Int { val hari = when (t.dayOfWeek) { DayOfWeek.SUNDAY, DayOfWeek.TUESDAY -> 2L; DayOfWeek.THURSDAY -> 3L; else -> 0L }
        return (1L..hari).map { t.plusDays(it) }.filter { it >= h.mulai }.sumOf { d -> menu(d).makan.sumOf { x -> Regex("(\\d+) telur rebus").find(x.judul)?.groupValues?.get(1)?.toInt() ?: 0 } } }
    /** Semua yang dikerjakan malam ini, paling lama beberapa menit. */
    fun malam(t: LocalDate): List<String> = listOfNotNull(telur(t).takeIf { it > 0 }?.let { "Kukus $it telur di atas nasi" }, cairkan(t).takeIf { it.isNotEmpty() }?.let { "Pindahkan ${it.gabung()} ke kulkas bawah" }, irisKol(t).takeIf { it }?.let { "Iris 1 kol waktu masak" }, rendamOat(t).takeIf { it > 0 }?.let { "Rendam oat buat $it hari" })
    /** Kol diiris sekali seminggu, bareng masak Minggu malam yang memang memakai kol. */
    fun irisKol(t: LocalDate) = "kol" in p.teks && t.dayOfWeek == DayOfWeek.SUNDAY && t.plusDays(1) >= h.mulai && ada("Kol", t)
    /** Berat isi freezer sesudah semua plastik masuk, dalam gram. */
    fun beratFreezer(isi: List<Plastik> = paket()) = isi.sumOf { it.gram(p) } + (p.freezer?.lain?.filter { it.third.isEmpty() || ada(it.third) }?.sumOf { it.second } ?: 0)
    /** Yang diambil untuk satu hari: masakannya dan takaran pokoknya. */
    fun ambil(t: LocalDate): List<Pair<Makan, String>> { val hari = t.hari.take(3)
        return menu(t).makan.filter { it.jenis in listOf("siang", "malam") && !it.bekal && it.resep != null }.map { m -> val porsi = if ("bekal" in m.label) 2 else 1; val kapan = if (m.jenis == "siang") "Makan siang" else "Makan malam"
            val rak = p.persiapan.rak.find { it.first == "$hari · $kapan" }?.second?.firstOrNull()?.let { pisahTakaran(it) }; val pokok = p.pokok.find { it.nama == m.pokok }
            val sesuai = rak != null && pokok != null && kunciGambar(rak.first) == kunciGambar(pokok.barang)
            m to (if (pokok == null) "" else "${namaPendek(pokok.barang).replace("nasi", "beras")} ${if (sesuai) rak!!.second else "${pokok.mentah * porsi} g"}") } }
    /** Porsi oat yang direndam sekaligus malam ini. Direndam Sabtu dan Selasa malam, ditambah malam sebelum program mulai. */
    fun rendamOat(t: LocalDate): Int { val malam = { d: LocalDate -> d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.TUESDAY }
        if (!malam(t) && t.plusDays(1) != h.mulai || t.plusDays(1) < h.mulai) return 0
        var n = 0; var d = t.plusDays(1); do { if (menu(d).makan[0].judul.startsWith("Overnight")) n++; d = d.plusDays(1) } while (!malam(d.minusDays(1))); return n }

    /* ---- plastik lauk ---- */
    /** Senin pertama yang memakai belanja dua mingguan terakhir. */
    fun awalPaket(hari: LocalDate = hariIni()): LocalDate { val t = maxOf(hari, belanjaMulai); val jarak = selisih(belanjaMulai, t).floorDiv(14) * 14L; val b = belanjaMulai.plusDays(jarak); return b.plusDays((8L - b.dayOfWeek.value) % 7) }
    /** Masakan dua minggu dikelompokkan menurut lauknya, dua masakan per plastik. Yang dipakai duluan di atas. */
    fun paket(hari: LocalDate = hariIni()): List<Plastik> { val awal = awalPaket(hari)
        val semua = (0L..13L).flatMap { d -> val t = awal.plusDays(d); if (t < h.mulai) emptyList() else menu(t).makan.filter { it.jenis in listOf("siang", "malam") && !it.bekal && it.resep != null }.map { Ruang(t, it.resep!!, it.sayur == "kangkung") } }
        return semua.filter { 'p' in p.lauk[it.resep].tempat && !dagingBeku(it.resep) }.groupBy { p.lauk[it.resep].kelompok }.flatMap { (k, isi) -> isi.chunked(2).map { Plastik(k, it) } } }
    /** Daging sapi sudah beku di kantongnya sendiri, jadi bumbunya diambil dari wadah bumbu beku. */
    fun dagingBeku(resep: Int) = p.lauk[resep].let { it.kelompok == "sapi" && 'b' in it.tempat }
}
/** Satu masakan di dalam plastik. */
class Ruang(val tanggal: LocalDate, val resep: Int, val kangkung: Boolean) { val kunci get() = "pl_${tanggal}_$resep" }
/** Satu plastik berisi satu atau dua masakan dari lauk yang sama, diikat karet di tengahnya. */
class Plastik(val lauk: String, val ruang: List<Ruang>) { fun gram(p: Program) = ruang.sumOf { p.lauk[it.resep].gram + if (it.kangkung) KANGKUNG else 0 } }
/** Satu gumpal kangkung rebus yang ikut masuk plastik. */
private const val KANGKUNG = 200
