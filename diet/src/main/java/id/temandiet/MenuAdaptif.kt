package id.temandiet

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

/** Satu kali belanja: daftarnya dan tanggalnya. Tanpa tanggal berarti dibeli kalau lagi ada. */
class Kunjungan(val jenis: JenisBelanja, val tanggal: LocalDate?) {
    fun kunci(b: String) = "b_${tanggal ?: "kapan"}_$b"
    fun kunciPulang(i: Int) = "s_${tanggal}_${jenis.id}_$i"
}

/**
 * Menyusun menu dari bahan yang benar-benar ada. Centang di daftar belanja berarti barangnya ada, tidak dicentang berarti tidak ada.
 * Stok rumah ditandai habis atau ada langsung dari kartu makan.
 * Daftar yang belum disentuh sama sekali dianggap belum dibelanjakan, jadi menunya tetap menurut rencana.
 */
class MenuAdaptif(private val h: Hitung) {
    private val p = h.p; private val c = h.c
    private val belanjaMulai: LocalDate = LocalDate.parse(p.belanjaMulai)
    private var cap = ""; private val adaKini = HashMap<String, Boolean>(); private val menuKini = HashMap<LocalDate, HariMenu>(); private val jatahKini = HashMap<LocalDate, Jatah>()
    /** Hasil hitungan dipakai ulang sampai catatan, hari, atau fasenya berubah. */
    private fun segarkan() { val k = "${c.versi} ${hariIni()}"; if (k != cap) { cap = k; adaKini.clear(); menuKini.clear(); jatahKini.clear() } }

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
    /** Belanja dua mingguan masuk plastik dulu, jadi baru dimakan mulai Senin sesudahnya. Sampai saat itu yang dimakan masih isi plastik yang lama. */
    private fun dipakai(v: Kunjungan): LocalDate { val t = v.tanggal!!; return if (v.jenis.tiap != 14 || t == belanjaMulai) t else t.plusDays((8L - t.dayOfWeek.value) % 7) }
    private fun hitungAda(b: String, t: LocalDate): Boolean {
        if (b.startsWith("@")) return h.stokOnline.find { "@" + it.barang.id == b }?.let { it.sisa == null || it.sisa > 0 } ?: true
        kalauAda.find { v -> v.jenis.barang.any { it.nama == b } }?.let { v -> return c.cekAda(v.kunci(b)) ?: (h.hariKe(t) < (p.stokAwal[b] ?: -1000)) }
        val k = siklus(t); val v = (k downTo maxOf(0, k - 3)).flatMap { kunjungan(it) }.filter { dipakai(it) <= t && it.jenis.barang.any { x -> x.nama == b } }.maxByOrNull { it.tanggal!! } ?: return true
        // Yang belum waktunya atau daftarnya belum disentuh dianggap akan dibeli sesuai rencana.
        return v.tanggal!! > hariIni() || !disentuh(v) || c.cek(v.kunci(b))
    }
    /** Ada tidaknya barang pada tanggal t, menurut belanja yang isinya dimakan hari itu. */
    fun ada(b: String, t: LocalDate = hariIni()): Boolean { segarkan(); return adaKini.getOrPut("$b $t") { hitungAda(b, t) } }
    /** Barang pertama yang kurang, atau null kalau semua kelompok terpenuhi. */
    fun kurang(butuh: List<List<String>>, t: LocalDate = hariIni()): String? = butuh.firstOrNull { g -> g.none { ada(it, t) } }?.first()
    fun bisa(r: Resep, t: LocalDate = hariIni()) = kurang(r.utama.ifEmpty { r.butuh.flatten() }, t) == null
    /** Pengganti untuk satu bahan resep, misalnya "kol iris". Null kalau bahannya ada. */
    fun pengganti(r: Resep, i: Int, t: LocalDate = hariIni()): String? { val k = r.butuh.getOrNull(i)?.filter { g -> g.none { ada(it, t) } } ?: return null; if (k.isEmpty()) return null
        return k.map { g -> p.ganti[g.first()]?.firstOrNull { (b, _) -> b.isEmpty() || ada(b, t) }?.second ?: "lewati" }.distinct().joinToString(", ") }

    /* ---- stok rumah ---- */
    /** Barang yang dibeli kalau lagi ada. Ada tidaknya diatur langsung dari kartu makan, centangnya tetap memakai kunci lama. */
    val stokRumah: List<String> = kalauAda.flatMap { v -> v.jenis.barang.map { it.nama } }.distinct()
    fun aturStok(b: String, ada: Boolean) { kalauAda.find { v -> v.jenis.barang.any { it.nama == b } }?.let { c.aturCek(it.kunci(b), ada) } }
    /** Kelompok barang yang dibutuhkan satu makan, dari pilihan sarapan dan snack atau dari resep lauknya. */
    private fun butuhMakan(m: Makan): List<List<String>> = p.cadangan[m.jenis]?.find { it.makan.judul == m.judul }?.butuh
        ?: CAMILAN.firstOrNull { m.catatan == DARI_STOK && m.judul.startsWith(it.cara) }?.let { k -> stokRumah.filter { it.startsWith(k.nama, true) }.map { listOf(it) } }
        ?: m.resep?.let { p.lauk.getOrNull(it) }?.butuh?.flatten() ?: emptyList()
    /** Satu barang stok rumah di kartu makan: ada tidaknya, dan apa yang terjadi kalau statusnya dibalik. */
    class Stok(val nama: String, val ada: Boolean, val ket: String)
    fun stokMakan(t: LocalDate, i: Int): List<Stok> { if (c.makanTersimpan(t, i) != null) return emptyList()
        val x = menu(t).makan.getOrNull(i) ?: return emptyList(); val kini = butuhMakan(x); val rencana = if (c.tukar(t, i) == null) butuhMakan(rencana(t).makan[i]) else emptyList()
        return (kini + rencana).flatten().filter { it in stokRumah }.distinct().filter { b -> b in kini.flatten() || !ada(b, t) }.map { b -> val ada = ada(b, t)
            Stok(b, ada, if (ada) kalauHabis(x, kini, b, t) else if (b in kini.flatten()) "Belum ada di rumah, jadi ${x.resep?.let { r -> p.lauk.getOrNull(r)?.let { pengganti(it, it.butuh.indexOfFirst { g -> g.any { b in it } }, t) } } ?: "dilewati"}." else "Belum ada di rumah, jadi menunya diganti.") } }
    private fun kalauHabis(x: Makan, butuh: List<List<String>>, b: String, t: LocalDate): String {
        butuh.find { b in it }?.firstOrNull { it != b && ada(it, t) }?.let { return "Kalau habis, pakai ${kalimat(it.removePrefix("@")).lowercase()}." }
        p.cadangan[x.jenis]?.let { d -> val lain = d.firstOrNull { o -> o.makan.judul != x.judul && o.butuh.none { g -> b in g && g.none { it != b && ada(it, t) } } && kurang(o.butuh, t) == null }
            return if (lain != null) "Kalau habis, diganti ${lain.makan.judul.removePrefix("Snack: ").replaceFirstChar { it.lowercase() }}." else "Kalau habis, pilih yang lain lewat tombol tukar." }
        val r = x.resep?.let { p.lauk.getOrNull(it) }; if (r != null && r.utama.none { b in it }) p.ganti[b]?.firstOrNull { (g, _) -> g.isEmpty() || ada(g, t) }?.second?.let { return "Kalau habis, " + (if (it.startsWith("lewati")) it.replaceFirst("lewati", "bagian ini dilewati") else "pakai $it") + "." }
        return "Kalau habis, lauknya diganti yang ada."
    }
    /**
     * Camilan dari stok rumah yang belum dipakai resep mana pun. Porsinya disamakan dengan kalori snack yang digantikan,
     * jadi jumlah sehari tetap. Barang yang terlalu ringan atau terlalu padat buat porsi itu tidak ditawarkan.
     */
    private val diCadangan: Set<String> by lazy { p.cadangan.values.flatten().flatMap { it.butuh.flatten() }.toSet() }
    private fun terpakai(b: String) = b in diCadangan || p.dipakaiDi(b).isNotEmpty()
    fun camilan(m: Makan, k: Int): Makan? { val b = stokRumah.getOrNull(k)?.takeIf { !terpakai(it) } ?: return null; val g = CAMILAN.firstOrNull { b.startsWith(it.nama, true) } ?: return null
        val gram = (m.kkal * 100f / g.kkal / 10).roundToInt() * 10; if (gram < g.min || gram > g.maks) return null; val f = gram / 100f
        return Makan(m.label, "${g.cara} $gram g", (g.kkal * f).roundToInt(), (g.protein * f).roundToInt(), (g.karbo * f).roundToInt(), (g.lemak * f).roundToInt(), DARI_STOK, m.jenis) }
    /** Nomor tukar camilan stok, supaya tidak bertabrakan dengan nomor pilihan biasa. */
    private val AWAL_CAMILAN = 1000
    private val DARI_STOK = "Dari stok rumah."

    /* ---- menu ---- */
    fun menu(t: LocalDate): HariMenu { segarkan(); return menuKini.getOrPut(t) { val dasar = rencana(t); HariMenu(dasar.makan.mapIndexed { i, _ -> makan(t, i) }) } }
    private fun rencana(t: LocalDate): HariMenu { val n = h.hariKe(t); return h.mingguMenu(n)[maxOf(0, n) % 7] }
    private fun makan(t: LocalDate, i: Int): Makan { val m = rencana(t).makan[i]
        c.makanTersimpan(t, i)?.let { return it }
        if (m.bekal && c.tukar(t, i) == null && h.hariKe(t) > 0) { val malam = t.minusDays(1).let { makan(it, rencana(it).makan.lastIndex) }
            if (malam.resep != null) return malam.copy(label = m.label, jenis = m.jenis, bekal = true, catatan = m.catatan) }
        return h.sesuaiFase(susun(m, t, c.tukar(t, i), i))
    }
    private fun susun(m: Makan, t: LocalDate, tukar: Int?, i: Int): Makan {
        val daftar = p.cadangan[m.jenis]
        if (daftar != null) {
            if (tukar != null && tukar >= AWAL_CAMILAN) camilan(m, tukar - AWAL_CAMILAN)?.let { return it }
            if (tukar != null && tukar in daftar.indices) return daftar[tukar].makan.copy(label = m.label)
            val semula = daftar.find { it.makan.judul == m.judul } ?: return m; val habis = kurang(semula.butuh, t) ?: return m
            val lain = daftar.firstOrNull { it !== semula && kurang(it.butuh, t) == null } ?: return m.copy(pengganti = habis); return lain.makan.copy(label = m.label, pengganti = habis)
        }
        val semula = m.resep?.let { p.lauk[it] } ?: return m
        val habis = kurang(semula.utama, t); val r = tukar?.let { p.lauk.getOrNull(it) } ?: if (habis == null) semula else jatah(t).ganti[t to i]
        val pokok = p.pokok.find { it.nama == m.pokok }.let { x -> if (x == null || ada(x.barang, t)) m.pokok else p.pokok.firstOrNull { ada(it.barang, t) }?.nama ?: "karbo yang ada" }
        val sayur = p.sayur.filter { it.nama.substringAfterLast(' ') in m.sayur }.let { x -> if (x.isEmpty() || x.all { ada(it.barang, t) }) m.sayur else (x.firstOrNull { ada(it.barang, t) } ?: p.sayur.firstOrNull { ada(it.barang, t) })?.nama ?: "sayur yang ada" }
        if (r === semula && pokok == m.pokok && sayur == m.sayur) return m
        val alasan = if (r !== semula && tukar == null) habis ?: "" else if (pokok != m.pokok) p.pokok.first { it.nama == m.pokok }.barang else if (sayur != m.sayur) p.sayur.first { it.nama.substringAfterLast(' ') in m.sayur && !ada(it.barang, t) }.barang else ""
        val lauk = r?.judul ?: "Lauk yang ada"; val a = semula.gizi; val b = r?.gizi ?: a
        return m.copy(judul = listOf(lauk, pokok, sayur).filter { it.isNotEmpty() }.joinToString(" + "), kkal = m.kkal - a[0] + b[0], protein = m.protein - a[1] + b[1], karbo = m.karbo - a[2] + b[2], lemak = m.lemak - a[3] + b[3], resep = r?.let { p.lauk.indexOf(it) }, pokok = pokok, sayur = sayur, pengganti = alasan,
            catatan = if (r == null) "Pilih ikan bakar, ayam tanpa kulit, atau telur, sekitar 150 g." else m.catatan)
    }
    /* ---- jatah lauk dua minggu ---- */
    /** Lauk pengganti tiap makan, dan gram yang tersisa sesudah semuanya kebagian. */
    private class Jatah(val ganti: Map<Pair<LocalDate, Int>, Resep?>, val sisa: Map<String, Int>)
    /** Sisa tuna dan cakalang masuk satu plastik, jadi boleh saling menutupi. */
    private fun kolam(lauk: String) = if (lauk == "cakalang") "tuna" else lauk
    private fun gramUtama(r: Resep) = Regex("(\\d+) g\\b").find(r.bahan.firstOrNull { b -> r.utama.first().any { b.startsWith(it.substringBefore(' ')) } } ?: r.bahan.first())?.groupValues?.get(1)?.toInt() ?: 0
    private fun porsi(r: Resep) = if (r.porsi.startsWith("1")) 1 else 2
    /** Berapa kali resepnya dimasak supaya pas: setengah buat satu porsi dari resep dua porsi, dan dobel sebaliknya. */
    fun kali(r: Resep, dua: Boolean) = (if (dua) 2f else 1f) / porsi(r)
    private fun Makan.dua() = bekal || "bekal" in label
    /** Yang dimasak: siang dan malam yang bukan bekal. Bekal hari pertama ikut, karena dimasak semalam sebelumnya. */
    private fun dimasak(d: LocalDate, isi: HariMenu) = isi.makan.withIndex().filter { (_, x) -> x.jenis in listOf("siang", "malam") && x.resep != null && (!x.bekal || d == h.mulai) }
    /** Senin awal dua minggu yang memakai satu kali belanja. */
    private fun periode(t: LocalDate): LocalDate { val m = awalPaket(belanjaMulai); return m.plusDays(maxOf(0, selisih(m, t)).floorDiv(14) * 14L) }
    private fun jatah(t: LocalDate): Jatah { segarkan(); val awal = periode(t); return jatahKini.getOrPut(awal) { hitungJatah(awal) } }
    /**
     * Pengganti dipilih dari sisa yang benar-benar ada. Yang dibeli dikurangi dulu dengan masakan yang jadi, baru sisanya dibagikan
     * menurut urutan hari. Kalau tidak ada yang cukup, telur atau tahu, karena keduanya gampang dibeli lagi.
     */
    private fun hitungJatah(awal: LocalDate): Jatah {
        val sisa = HashMap<String, Int>(); p.lauk.filter { it.kelompok !in LEPAS && it.kelompok != "sapi" }.flatMap { r -> r.utama.first().map { it to kolam(r.kelompok) } }.distinct().forEach { (b, k) -> val x = p.belanja.flatMap { it.barang }.find { it.nama == b }; if (x?.kali != null && ada(b, awal)) sisa.merge(k, (x.kali * 1000).toInt(), Int::plus) }
        val hari = (0L..13L).map { awal.plusDays(it) }.filter { it >= h.mulai }; val kosong = mutableListOf<Triple<LocalDate, Int, Makan>>()
        for (d in hari) for ((i, x) in dimasak(d, rencana(d))) { val r = p.lauk[x.resep!!]; if (kurang(r.utama, d) != null) kosong += Triple(d, i, x) else sisa.computeIfPresent(kolam(r.kelompok)) { _, g -> g - gramUtama(r) } }
        val ganti = HashMap<Pair<LocalDate, Int>, Resep?>(); val pakai = HashMap<Resep, Int>()
        for ((d, i, x) in kosong) { val dekat = (-1L..1L).flatMap { n -> val e = d.plusDays(n); dimasak(e, rencana(e)).map { (k, y) -> ganti[e to k] ?: p.lauk[y.resep!!] } }.toSet()
            fun cukup(r: Resep) = r.kelompok in LEPAS || (if (r.kelompok == "sapi") kalauAda.any { v -> r.utama.first().any { c.cekAda(v.kunci(it)) == true } } else false) || (sisa[kolam(r.kelompok)] ?: 0) >= gramUtama(r) * kali(r, x.dua())
            val pilihan = p.mirip[p.lauk[x.resep!!].kelompok].orEmpty().map { k -> p.lauk.filter { it.kelompok == k && bisa(it, d) && cukup(it) } }.firstOrNull { it.isNotEmpty() }
            val r = pilihan?.sortedWith(compareBy({ it in dekat }, { pakai[it] ?: 0 }, { p.lauk.indexOf(it) }))?.first(); ganti[d to i] = r
            if (r != null) { pakai.merge(r, 1, Int::plus); sisa.computeIfPresent(kolam(r.kelompok)) { _, g -> g - (gramUtama(r) * kali(r, x.dua())).toInt() } } }
        return Jatah(ganti, sisa.filterValues { it >= 150 })
    }
    /** Isi plastik cadangan, tanpa bumbu: lauknya dan gramnya. */
    fun cadangan(hari: LocalDate = hariIni()): List<Pair<String, Int>> = jatah(awalPaket(hari)).sisa.toList().sortedBy { it.first }.map { (k, g) -> (if (k == "tuna") listOf("Tuna", "Cakalang").filter { ada(it, awalPaket(hari)) }.joinToString(" dan ") { it.lowercase() } else if (k == "ikan") "ikan karang" else k) to g }
    /** Pilihan tukar menu yang bahannya ada: nomor pilihan dan isinya. */
    fun pilihan(t: LocalDate, i: Int): List<Pair<Int, Makan>> { val m = rencana(t).makan[i]; val kini = menu(t).makan[i].judul
        return (p.cadangan[m.jenis]?.withIndex()?.filter { kurang(it.value.butuh, t) == null }?.map { it.index } ?: if (m.resep == null) emptyList() else p.lauk.indices.filter { bisa(p.lauk[it], t) }).map { it to h.sesuaiFase(susun(m, t, it, i)) }.filter { it.second.judul != kini } }
    /** Pilihan yang cuma kurang barang stok rumah, dengan barang yang perlu ada. Memilihnya berarti barangnya ada di rumah. */
    fun pilihanStok(t: LocalDate, i: Int): List<Triple<Int, Makan, List<String>>> { val m = rencana(t).makan[i]; val d = p.cadangan[m.jenis] ?: return emptyList(); val kini = menu(t).makan[i].judul
        val biasa = d.withIndex().mapNotNull { (k, o) -> val kurang = o.butuh.filter { g -> g.none { ada(it, t) } }; if (kurang.isEmpty() || kurang.any { g -> g.none { it in stokRumah } }) null else Triple(k, o.makan, kurang.map { g -> g.first { it in stokRumah } }) }
        val ringan = if (!m.jenis.startsWith("snack")) emptyList() else stokRumah.indices.mapNotNull { k -> camilan(m, k)?.let { Triple(AWAL_CAMILAN + k, it, if (ada(stokRumah[k], t)) emptyList() else listOf(stokRumah[k])) } }
        return (biasa.map { (k, x, b) -> Triple(k, h.sesuaiFase(x.copy(label = m.label)), b) } + ringan.map { (k, x, b) -> Triple(k, h.sesuaiFase(x), b) }).filter { it.second.judul != kini } }
    /** Banyaknya makanan yang berbeda dari rencana, mulai hari ini sampai enam hari ke depan. */
    val berubah: Int get() { val t = maxOf(hariIni(), h.mulai); return (0L..6L).sumOf { d -> menu(t.plusDays(d)).makan.count { it.pengganti.isNotEmpty() } } }

    /* ---- persiapan ---- */
    /** Malam untuk memindahkan lauk ke kulkas, sekali jalan untuk satu atau dua hari berikutnya. Yang cair aman dimasak dalam dua hari. */
    private fun sampai(t: LocalDate) = when (t.dayOfWeek) { DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY -> 2L; DayOfWeek.SATURDAY -> 1L; else -> 0L }
    /** Yang dimasak pada satu tanggal, termasuk bekal hari pertama yang dimasak semalam sebelumnya. */
    fun masakan(d: LocalDate): List<Makan> = if (d.plusDays(1) == h.mulai) menu(h.mulai).makan.filter { it.bekal && it.resep != null } else if (d < h.mulai) emptyList() else menu(d).makan.filter { it.jenis in listOf("siang", "malam") && !it.bekal && it.resep != null }
    fun cairkan(t: LocalDate): List<String> = (1L..sampai(t)).map { t.plusDays(it) }.flatMap { masakan(it) }
        .map { p.lauk[it.resep!!].kelompok }.filter { it !in listOf("telur", "tahu", "") }.map { if (it == "sapi") "daging sapi" else it }.distinct()
    /** Telur yang dikukus bareng nasi malam ini, cukup sampai malam mengukus berikutnya. */
    fun telur(t: LocalDate): Int { val hari = when (t.dayOfWeek) { DayOfWeek.SUNDAY, DayOfWeek.TUESDAY -> 2L; DayOfWeek.THURSDAY -> 3L; else -> 0L }
        return (1L..hari).map { t.plusDays(it) }.filter { it >= h.mulai }.sumOf { d -> menu(d).makan.sumOf { x -> Regex("(\\d+) telur rebus").find(x.judul)?.groupValues?.get(1)?.toInt() ?: 0 } } }
    /** Telurnya ikut di kukusan nasi. Kalau malam itu tidak menanak nasi, direbus biasa. */
    fun masakTelur(t: LocalDate): String? { val n = telur(t); return if (n == 0) null else if (masakan(t).any { "nasi" in it.pokok }) "Kukus $n telur di atas nasinya" else "Rebus $n telur, 10 menit" }
    /** Semua yang dikerjakan malam ini, paling lama beberapa menit. */
    fun malam(t: LocalDate): List<String> = listOfNotNull(masakTelur(t), cairkan(t).takeIf { it.isNotEmpty() }?.let { "Pindahkan ${it.gabung()} ke kulkas bawah" }, irisKol(t).takeIf { it }?.let { "Iris 1 kol dan 250 g wortel waktu masak" }, rendamOat(t).takeIf { it > 0 }?.let { "Rendam oat buat $it hari" })
    /** Kol diiris sekali seminggu, bareng masak Minggu malam yang memang memakai kol. */
    fun irisKol(t: LocalDate) = "kol" in p.teks && t.dayOfWeek == DayOfWeek.SUNDAY && t.plusDays(1) >= h.mulai && ada("Kol", t)
    /** Berat isi freezer sesudah semua plastik masuk, dalam gram. */
    fun beratFreezer(isi: List<Plastik> = paket()) = isi.sumOf { it.gram(p) } + (if ("sisa" in p.teks) cadangan().sumOf { it.second } else 0) + gramSapi() + (p.freezer?.lain?.filter { it.third.isEmpty() }?.sumOf { it.second } ?: 0)
    /** Daging sapi yang masih harus beku: jatah buat lusa dan seterusnya, selama stoknya ada. */
    private fun gramSapi() = (2L..27L).map { hariIni().plusDays(it) }.flatMap { d -> masakan(d).map { it.resep!! } }.filter { dagingBeku(it) }.sumOf { gramUtama(p.lauk[it]) }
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
        val semua = (-1L..13L).flatMap { d -> val t = awal.plusDays(d); if (d < 0 && awal != h.mulai) emptyList() else masakan(t).map { Ruang(t, it.resep!!, it.sayur == "kangkung", kali(p.lauk[it.resep], it.dua())) } }
        return semua.filter { 'p' in p.lauk[it.resep].tempat && !dagingBeku(it.resep) }.groupBy { p.lauk[it.resep].kelompok }.flatMap { (k, isi) -> isi.chunked(2).map { Plastik(k, it) } } }
    /** Plastik lauk, ditambah satu buat cadangan kalau ada sisa. */
    fun jumlahPlastik(isi: List<Plastik> = paket()) = isi.size + (if ("sisa" in p.teks && cadangan().isNotEmpty()) 1 else 0) + (if ("sayur" in p.teks) 1 else 0)
    /** Daging sapi sudah beku di kantongnya sendiri, jadi bumbunya diambil dari wadah bumbu beku. */
    fun dagingBeku(resep: Int) = p.semuaResep[resep].let { it.kelompok == "sapi" && 'b' in it.tempat }
}
/** Satu masakan di dalam plastik. */
class Ruang(val tanggal: LocalDate, val resep: Int, val kangkung: Boolean, val kali: Float = 1f) { val kunci get() = "pl_${tanggal}_$resep" }
/** Satu plastik berisi satu atau dua masakan dari lauk yang sama, diikat karet di tengahnya. */
class Plastik(val lauk: String, val ruang: List<Ruang>) { fun gram(p: Program) = ruang.sumOf { (p.lauk[it.resep].gram * it.kali).toInt() + if (it.kangkung) KANGKUNG else 0 } }
/** Lauk pengganti yang tidak dihitung gramnya, karena gampang dibeli lagi. */
private val LEPAS = setOf("telur", "tahu")
/** Satu gumpal kangkung rebus yang ikut masuk plastik. */
private const val KANGKUNG = 200

/** Gizi per 100 g matang dari tabel komposisi pangan umum, buat camilan dari stok rumah. `min` dan `maks` batas porsi yang wajar. */
class Camilan(val nama: String, val cara: String, val kkal: Float, val protein: Float, val karbo: Float, val lemak: Float, val min: Int, val maks: Int)
val CAMILAN = listOf(
    Camilan("Kacang hijau", "Kacang hijau rebus", 105f, 7f, 19f, .4f, 50, 200),
    Camilan("Kacang merah", "Kacang merah rebus", 127f, 8.7f, 23f, .5f, 50, 200),
    Camilan("Kacang tanah", "Kacang tanah sangrai", 585f, 24f, 21f, 50f, 10, 30),
    Camilan("Almond", "Almond panggang", 579f, 21f, 22f, 50f, 10, 30),
    Camilan("Yogurt", "Yogurt tawar", 61f, 3.5f, 4.7f, 3.3f, 80, 250),
    Camilan("Tahu", "Tahu kukus", 76f, 8f, 2f, 4.8f, 60, 200),
    Camilan("Tempe", "Tempe kukus", 192f, 20f, 8f, 11f, 30, 120),
    Camilan("Ubi", "Ubi kukus", 86f, 1.6f, 20f, .1f, 60, 250),
    Camilan("Singkong", "Singkong rebus", 160f, 1.4f, 38f, .3f, 40, 150),
    Camilan("Jagung", "Jagung rebus", 96f, 3.4f, 21f, 1.5f, 60, 200),
    Camilan("Pisang", "Pisang", 89f, 1.1f, 23f, .3f, 60, 200),
    Camilan("Kurma", "Kurma", 282f, 2.5f, 75f, .4f, 15, 50),
)
