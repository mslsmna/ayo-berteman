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
 * Stok rumah ditandai habis atau ada langsung dari menu.
 * Daftar yang belum disentuh sama sekali dianggap belum dibelanjakan, jadi menunya tetap menurut rencana.
 */
class MenuAdaptif(private val h: Hitung) {
    private val p = h.p; private val c = h.c
    private val belanjaMulai: LocalDate = LocalDate.parse(p.belanjaMulai)
    private var cap = ""; private val adaKini = HashMap<String, Boolean>(); private val menuKini = HashMap<LocalDate, HariMenu>(); private val jatahKini = HashMap<LocalDate, Jatah>()
    /** Hasil hitungan dipakai ulang sampai catatan, hari, atau fasenya berubah. Yang memakainya bergantian, supaya hitungan "seolah habis" tidak terbaca dari tempat lain. */
    private fun segarkan() { val k = "${c.versi} ${hariIni()}"; if (k != cap) { cap = k; adaKini.clear(); menuKini.clear(); jatahKini.clear(); stokKini.clear(); kunjunganKini.clear() } }

    /* ---- jadwal belanja ---- */
    fun siklus(t: LocalDate) = maxOf(0, selisih(belanjaMulai, t).floorDiv(28))
    private fun kunjungan(k: Int): List<Kunjungan> { segarkan(); return kunjunganKini.getOrPut(k) { h.selaras.kunjungan(k) } }
    private val kunjunganKini = HashMap<Int, List<Kunjungan>>()
    /** Belanja sebulan berjalan. Mendekati akhir, belanja bulan berikutnya ikut tampil. */
    val jadwal: List<Kunjungan> get() { val t = hariIni(); val k = siklus(t); return kunjungan(k) + if (selisih(t, belanjaMulai.plusDays(28L * (k + 1))) <= 4) kunjungan(k + 1).filter { selisih(t, it.tanggal!!) <= 4 } else emptyList() }
    val kalauAda = p.belanja.filter { it.tiap == 0 }.map { Kunjungan(it, null) }
    /** Sudah ada yang dicentang atau dibatalkan di daftar ini. */
    fun disentuh(v: Kunjungan) = v.jenis.barang.any { c.cekAda(v.kunci(it.nama)) != null }

    /* ---- bahan yang ada ---- */
    /** Belanja dua mingguan masuk plastik dulu, jadi baru dimakan mulai Senin sesudahnya. Sampai saat itu yang dimakan masih isi plastik yang lama. */
    private fun dipakai(v: Kunjungan): LocalDate { val t = v.tanggal!!; return if (v.jenis.tiap != 14 || t == belanjaMulai) t else t.plusDays((8L - t.dayOfWeek.value) % 7) }
    private fun hitungAda(b: String, t: LocalDate): Boolean { if (h.selaras.nggak(b, t)) return false
        andai?.let { if (it.first == b) return it.second }
        if (b.startsWith("@")) return h.stokOnline.find { "@" + it.barang.id == b }?.let { it.sisa == null || it.sisa > 0 } ?: true
        kalauAda.find { v -> v.jenis.barang.any { it.nama == b } }?.let { v -> return c.cekAda(v.kunci(b)) ?: perkiraanAda(b, t) }
        val s = h.selaras; val terjadwal = tiapBarang[b]; if (terjadwal == null && s.pokok.any { it.barang == b }) { if (s.belanja(s.bulanLauk(t)).none { d -> d.barang.any { it.nama == b } }) return false }
        else if (terjadwal != null && s.belanja(if (terjadwal == 14) s.bulanLauk(t) else siklus(t)).none { d -> d.barang.any { it.nama == b } }) return false
        val v = kunjunganUntuk(b, t) ?: return true
        // Yang belum waktunya atau daftarnya belum disentuh dianggap akan dibeli sesuai rencana.
        return v.tanggal!! > hariIni() || !disentuh(v) || c.cek(v.kunci(b)) || c.gantiBarang(v.kunci(b)) != null
    }
    private val tiapBarang: Map<String, Int> = p.belanja.filter { it.tiap > 0 }.flatMap { d -> d.barang.map { it.nama to d.tiap } }.toMap()
    /** Belanja yang isinya dimakan pada tanggal itu. */
    private fun kunjunganUntuk(b: String, t: LocalDate): Kunjungan? { val k = siklus(t); return (k downTo maxOf(0, k - 3)).flatMap { kunjungan(it) }.filter { dipakai(it) <= t && it.jenis.barang.any { x -> x.nama == b } }.maxByOrNull { it.tanggal!! } }
    /** Bahan yang dibeli sebagai penggantinya waktu barang aslinya nggak dapat. */
    fun dibeli(b: String, t: LocalDate = hariIni()): Bahan? { segarkan(); if (h.selaras.k.ganti.isEmpty()) return null; return kunjunganUntuk(b, t)?.jenis?.barang?.find { it.nama == b }?.ganti?.takeIf { it.isNotEmpty() }?.let { h.bahan(it) } }
    fun resep(i: Int, t: LocalDate = hariIni()): Resep = h.selaras.resep(i, t)
    /** Ada tidaknya barang pada tanggal t, menurut belanja yang isinya dimakan hari itu. */
    @Synchronized fun ada(b: String, t: LocalDate = hariIni()): Boolean { segarkan(); return adaKini.getOrPut("$b $t") { hitungAda(b, t) } }
    /** Barang pertama yang kurang, atau null kalau semua kelompok terpenuhi. */
    fun kurang(butuh: List<List<String>>, t: LocalDate = hariIni()): String? = butuh.firstOrNull { g -> g.none { ada(it, t) } }?.first()
    fun bisa(r: Resep, t: LocalDate = hariIni()) = kurang(r.utama.ifEmpty { r.butuh.flatten() }, t) == null
    /** Pengganti untuk satu bahan resep, misalnya "kol iris". Null kalau bahannya ada. */
    fun pengganti(r: Resep, i: Int, t: LocalDate = hariIni()): String? { r.butuh.getOrNull(i)?.flatten()?.forEach { b -> dibeli(b, t)?.let { x -> val g = Selaras.gramBaris(r.bahan[i]); return x.nama.lowercase() + (h.bahan(b)?.takeIf { g > 0 }?.let { " ${h.setara(it, x, g)} g" } ?: "") } }; val k = r.butuh.getOrNull(i)?.filter { g -> g.none { ada(it, t) } } ?: return null; if (k.isEmpty()) return null
        return k.map { g -> p.ganti[g.first()]?.firstOrNull { (b, _) -> b.isEmpty() || ada(b, t) }?.second ?: "lewati" }.distinct().joinToString(", ") }

    /* ---- stok rumah ---- */
    /** Barang yang dibeli kalau lagi ada. Ada tidaknya diatur langsung dari menu, centangnya tetap memakai kunci lama. */
    private val kunciStok: Map<String, String> = kalauAda.flatMap { v -> v.jenis.barang.map { it.nama to v.kunci(it.nama) } }.toMap()
    val stokRumah: List<String> = kunciStok.keys.toList()
    /** Stok awal yang diperkirakan cukup sampai tanggal ini, selama belum ditandai sendiri. */
    private fun perkiraanAda(b: String, t: LocalDate) = h.hariKe(t) < (p.stokAwal[b] ?: -1000)
    /**
     * Menandai habis atau ada lagi. Yang tadinya cuma perkiraan stok awal kembali jadi perkiraan kalau dibalik di hari yang sama,
     * jadi salah ketuk tidak mengubah hari lain. Lewat hari itu, "ada lagi" berarti memang dibeli lagi.
     */
    @Synchronized fun aturStok(b: String, ada: Boolean, t: LocalDate = hariIni()) { val k = kunciStok[b] ?: return; val asal = "awal_${hariIni()}_$k"
        // Bekal siang ini sudah dimasak semalam, jadi masakannya dikunci dulu supaya tidak ikut berganti.
        val kemarin = hariIni().minusDays(1); val malam = rencana(kemarin).makan.lastIndex; if (!ada && h.hariKe(kemarin) >= 0 && c.tukar(kemarin, malam) == null) makan(kemarin, malam).resep?.let { c.aturTukar(kemarin, malam, it) }
        if (!ada && c.cekAda(k) == null) c.aturCek(asal, true)
        if (ada && c.cek(asal) && perkiraanAda(b, t)) c.centangSemua(listOf(k, asal), false) else c.aturCek(k, ada) }
    fun barangStok(b: String): Barang = kalauAda.firstNotNullOf { v -> v.jenis.barang.find { it.nama == b } }
    /** Alamat lembar harga dan cara simpannya. */
    fun alamatStok(b: String): String = kalauAda.first { v -> v.jenis.barang.any { it.nama == b } }.jenis.let { d -> "barang:${d.id}:${d.barang.indexOfFirst { it.nama == b }}" }
    /** Yang ditandai habis, atau perkiraan stok awalnya sudah lewat. Tampil di Belanja supaya ingat dibeli. */
    val stokHabis: List<String> get() = stokRumah.filter { b -> !ada(b) && (c.cekAda(kunciStok.getValue(b)) == false || b in p.stokAwal) }

    /** Menghitung seolah satu barang ada atau habis, tanpa mengubah catatan. Dipakai buat menulis penggantinya sebelum diketuk. */
    private var andai: Pair<String, Boolean>? = null
    @Synchronized private fun <T> kalau(b: String, ada: Boolean, hitung: () -> T): T { segarkan(); val x = HashMap(adaKini); val y = HashMap(menuKini); val z = HashMap(jatahKini); fun kosongkan() { adaKini.clear(); menuKini.clear(); jatahKini.clear() }
        kosongkan(); andai = b to ada; try { return hitung() } finally { andai = null; kosongkan(); adaKini.putAll(x); menuKini.putAll(y); jatahKini.putAll(z) } }

    /** Satu barang stok rumah: ada tidaknya, keterangan penggantinya, dan apakah menandainya habis mengganti sesuatu. */
    class Stok(val nama: String, val ada: Boolean, val ket: String, val mengganti: Boolean, val tanggal: LocalDate)
    private val stokKini = HashMap<Pair<LocalDate, Int>, List<Stok>>()
    /** Barang stok yang dipakai satu makan, ditambah barang yang bikin menu rencananya diganti. */
    @Synchronized fun stokMakan(t: LocalDate, i: Int): List<Stok> { segarkan(); return stokKini.getOrPut(t to i) { hitungStok(t, i) } }
    private fun hitungStok(t: LocalDate, i: Int): List<Stok> { if (t < hariIni() || c.makanTersimpan(t, i) != null) return emptyList()
        val m = rencana(t).makan[i]; val x = menu(t).makan[i]; val bekal = dariMalam(t, i); if (bekal && c.tukar(t, i) == null) return emptyList()
        val kini = if (bekal) emptySet() else butuhKini(m, x, t, i); val semula = if (bekal) butuhTukar(m, c.tukar(t, i)!!) else butuhSemula(m, t, i)
        // Menu yang sedang diganti bisa balik lewat barang yang tadi ditandai habis, atau lewat sayur dan karbo dari stok.
        val calon = if (x.pengganti.isEmpty()) emptySet() else stokRumah.filter { c.cekAda(kunciStok.getValue(it)) == false }.toSet() + p.sayur.map { it.barang } + h.selaras.pokok.map { it.barang }
        /** Menunya kalau barang ini ada lagi. Null kalau menunya tetap, atau berubah tapi bukan karena memakai barang ini. */
        fun menuBalik(b: String): String? = kalau(b, true) { makan(t, i).takeIf { b in butuhKini(m, it, t, i) } }?.let { beda(x, it) }
        return stokRumah.filterNot { h.selaras.nggak(it, t) }.mapNotNull { b -> val ada = ada(b, t)
            if (b in kini) { val g = p.cariResep(x)?.let { gantiBahan(p.semuaResep[it], b, t) }; val beda = if (ada) beda(x, kalau(b, false) { makan(t, i) }) else menuBalik(b)
                if (ada) Stok(b, true, "Kalau habis, " + (beda ?: g ?: "masuk ke daftar belanja") + ".", beda != null || g != null, t)
                else if (beda != null) Stok(b, false, "Lagi nggak ada. Kalau ada, $beda.", true, t) else if (g != null) Stok(b, false, "Lagi nggak ada, jadi $g.", true, t) else if (b in stokHabis) Stok(b, false, "Lagi nggak ada.", false, t) else null }
            else if (!ada && (b in calon || semula.any { b in it })) { val beda = menuBalik(b); val lain = semula.filter { g -> b !in g && g.none { ada(it, t) } }
                if (beda != null) Stok(b, false, "Lagi nggak ada. Kalau ada, $beda.", true, t) else if (semula.any { b in it } && lain.isNotEmpty() && lain.all { g -> g.any { it in stokRumah } }) Stok(b, false, "Lagi nggak ada. Menu aslinya butuh ini dan ${lain.map { g -> kalimat(g.first { it in stokRumah }).lowercase() }.gabung()}.", true, t) else null }
            else null } }
    /** Barang stok yang dipakai satu resep. Mengatur di sini sama dengan mengaturnya di menu. */
    fun stokResep(nomor: Int): List<Stok> { val r = p.semuaResep[nomor]; val t = hariIni(); return stokTiapResep[nomor].filterNot { h.selaras.nggak(it, t) }.mapNotNull { b -> val ada = ada(b, t); val pokok = r.utama.any { it.none { x -> x != b && ada(x, t) } && b in it }; val g = gantiBahan(r, b, t)
        if (!ada && !pokok && g == null && b !in stokHabis) null else Stok(b, ada, if (pokok) (if (ada) "Kalau habis, menunya diganti lauk lain." else "Lagi nggak ada, jadi belum bisa dimasak.") else if (ada) "Kalau habis, ${g ?: "masuk ke daftar belanja"}." else if (g != null) "Lagi nggak ada, jadi $g." else "Lagi nggak ada.", pokok || g != null, t) } }
    /** Barang stok di tiap resep, menurut nomor resepnya. Dihitung sekali, karena resepnya tidak berubah. */
    private val stokTiapResep: List<List<String>> by lazy { val dipakai = stokRumah.associateWith { p.dipakaiDi(it).toSet() }; p.semuaResep.mapIndexed { n, r -> val butuh = r.butuh.flatten().flatten().toSet(); stokRumah.filter { it in butuh || n in dipakai.getValue(it) } } }

    /** "pakai jeruk nipis" atau "dilewati aja", kalau satu bahan resep habis. Null kalau barangnya tidak tercatat di bahan resep. */
    private fun gantiBahan(r: Resep, b: String, t: LocalDate): String? { val i = r.butuh.indexOfFirst { g -> g.any { b in it } }; if (i < 0) return null
        r.butuh[i].first { b in it }.firstOrNull { it != b && ada(it, t) }?.let { return "pakai ${kalimat(it.removePrefix("@")).lowercase()}" }
        val g = kalau(b, false) { pengganti(r, i, t) } ?: return null; return if (g.startsWith("lewati")) "dilewati aja" + g.removePrefix("lewati") else "pakai $g" }
    /** Bagian yang berubah antara dua menu, misalnya "menunya jadi omelet oven". Null kalau sama. */
    private fun beda(a: Makan, b: Makan): String? = if (a.nama != b.nama) "menunya jadi ${b.nama.replaceFirstChar { it.lowercase() }}" else if (a.pokok != b.pokok) "karbonya jadi ${b.pokok}" else if (a.sayur != b.sayur) "sayurnya jadi ${b.sayur}" else null
    private fun barangPokok(m: Makan) = h.selaras.pokok.find { it.nama == m.pokok }?.barang
    private fun barangSayur(m: Makan) = if (m.sayur.isEmpty()) emptyList() else p.sayur.filter { it.nama == m.sayur }.ifEmpty { p.sayur.filter { it.nama.substringAfterLast(' ') in m.sayur } }.map { it.barang }
    /** Semua barang yang dipakai menu yang sekarang tampil. */
    private fun butuhKini(m: Makan, x: Makan, t: LocalDate, i: Int): Set<String> { val k = tukar(t, i); if (k != null && k >= AWAL_CAMILAN && x.catatan == DARI_STOK) return setOfNotNull(stokRumah.getOrNull(k - AWAL_CAMILAN))
        val butuh = p.cadangan[m.jenis]?.find { it.makan.judul == x.judul }?.butuh?.flatten() ?: x.resep?.let { p.lauk.getOrNull(it) }?.butuh?.flatten()?.flatten() ?: emptyList()
        return (butuh + listOfNotNull(barangPokok(x)) + barangSayur(x) + (p.cariResep(x)?.let { stokTiapResep[it] } ?: emptyList())).toSet() }
    /** Kelompok barang yang harus ada supaya pilihan pemakai atau rencananya jadi. */
    private fun butuhSemula(m: Makan, t: LocalDate, i: Int): List<List<String>> { val pilih = c.tukar(t, i); val sah = tukar(t, i) != null
        return (if (pilih != null) butuhTukar(m, pilih) else emptyList()) + if (sah) emptyList() else (p.cadangan[m.jenis]?.find { it.makan.judul == m.judul }?.butuh ?: m.resep?.let { p.lauk[it] }?.utama ?: emptyList()) + listOfNotNull(barangPokok(m)).map { listOf(it) } + barangSayur(m).map { listOf(it) } }
    private fun butuhTukar(m: Makan, k: Int): List<List<String>> = if (k >= AWAL_CAMILAN) listOfNotNull(stokRumah.getOrNull(k - AWAL_CAMILAN)).map { listOf(it) } else p.cadangan[m.jenis]?.let { d -> d.getOrNull(k)?.butuh ?: emptyList() } ?: p.lauk.getOrNull(k)?.utama ?: emptyList()
    /** Pilihan pemakai, selama barang stoknya masih ada. Begitu ditandai habis menunya balik ke rencana, dan kembali lagi kalau barangnya ada. */
    private fun tukar(t: LocalDate, i: Int): Int? = c.tukar(t, i)?.takeIf { k -> t < hariIni() || butuhTukar(rencana(t).makan[i], k).none { g -> g.any { it in kunciStok } && g.none { ada(it, t) } } }
    /** Bekal yang sudah dimasak semalam. Bahannya diatur dari makan malamnya. */
    private fun dariMalam(t: LocalDate, i: Int) = rencana(t).makan[i].bekal && tukar(t, i) == null && h.hariKe(t) > 0 && rencana(t.minusDays(1)).makan.last().resep != null

    /**
     * Camilan dari stok rumah yang belum dipakai resep mana pun. Porsinya disamakan dengan kalori snack yang digantikan,
     * jadi jumlah sehari tetap. Barang yang terlalu ringan atau terlalu padat buat porsi itu tidak ditawarkan.
     */
    private val diCadangan: Set<String> by lazy { p.cadangan.values.flatten().flatMap { it.butuh.flatten() }.toSet() }
    private fun terpakai(b: String) = b in diCadangan || p.dipakaiDi(b).isNotEmpty()
    fun camilan(m: Makan, k: Int): Makan? { val b = stokRumah.getOrNull(k)?.takeIf { !terpakai(it) } ?: return null; val g = CAMILAN.firstOrNull { b.startsWith(it.nama, true) } ?: return null
        val gram = (m.kkal * 100f / g.kkal / 10).roundToInt() * 10; if (gram < g.min || gram > g.maks) return null; val f = gram / 100f
        return Makan(m.label, "${g.cara} $gram g", (g.kkal * f).roundToInt(), (g.protein * f).roundToInt(), (g.karbo * f).roundToInt(), (g.lemak * f).roundToInt(), DARI_STOK, m.jenis) }

    /* ---- menu ---- */
    @Synchronized fun menu(t: LocalDate): HariMenu { segarkan(); return menuKini.getOrPut(t) { val dasar = rencana(t); HariMenu(dasar.makan.mapIndexed { i, _ -> makan(t, i) }) } }
    private fun rencana(t: LocalDate): HariMenu = h.selaras.rencana(t)
    private fun makan(t: LocalDate, i: Int): Makan { val m = rencana(t).makan[i]
        c.makanTersimpan(t, i)?.let { return it }
        if (m.bekal && tukar(t, i) == null && h.hariKe(t) > 0) { val malam = t.minusDays(1).let { makan(it, rencana(it).makan.lastIndex) }
            if (malam.resep != null) return malam.copy(label = m.label, jenis = m.jenis, bekal = true, catatan = m.catatan) }
        return jadi(susun(m, t, tukar(t, i), i), t)
    }
    /** Porsinya disesuaikan, dan bahan yang diganti waktu belanja ditulis dengan namanya. */
    private fun jadi(m: Makan, t: LocalDate): Makan { val x = h.selaras.terapkan(m, t); if (h.selaras.k.ganti.isEmpty() || x.resep == null) return x; val pokok = barangPokok(x)?.let { dibeli(it, t) }; val sayur = barangSayur(x).firstNotNullOfOrNull { b -> dibeli(b, t)?.let { b to it } }; val lauk = p.lauk[x.resep].utama.flatten().firstNotNullOfOrNull { dibeli(it, t) }
        if (pokok == null && sayur == null && lauk == null) return x; val s = sayur?.let { (b, y) -> x.sayur.replace(b.lowercase(), y.nama.lowercase()) } ?: x.sayur
        return x.copy(judul = listOf(x.judul.substringBefore(" + "), pokok?.nama?.lowercase() ?: x.pokok, s).filter { it.isNotEmpty() }.joinToString(" + "), pakai = lauk?.nama?.lowercase() ?: "") }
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
        val semuaPokok = h.selaras.pokok; val pokok = semuaPokok.find { it.nama == m.pokok }.let { x -> if (x == null || ada(x.barang, t)) m.pokok else semuaPokok.firstOrNull { ada(it.barang, t) }?.nama ?: "karbo yang ada" }
        val sayur = p.sayur.filter { it.nama.substringAfterLast(' ') in m.sayur }.let { x -> if (x.isEmpty() || x.all { ada(it.barang, t) }) m.sayur else (x.firstOrNull { ada(it.barang, t) } ?: p.sayur.firstOrNull { ada(it.barang, t) })?.nama ?: "sayur yang ada" }
        if (r === semula && pokok == m.pokok && sayur == m.sayur) return m
        val alasan = if (r !== semula && tukar == null) habis ?: "" else if (pokok != m.pokok) semuaPokok.first { it.nama == m.pokok }.barang else if (sayur != m.sayur) p.sayur.first { it.nama.substringAfterLast(' ') in m.sayur && !ada(it.barang, t) }.barang else ""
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
    /** Senin awal dua minggu yang memakai satu kali belanja. Di HP tanpa kode, menunya sudah jalan sebelum belanja pertamanya. */
    private fun periode(t: LocalDate): LocalDate { val m = awalPaket(belanjaMulai); return m.plusDays((if (p.tanpaKode) selisih(m, t) else maxOf(0, selisih(m, t))).floorDiv(14) * 14L) }
    @Synchronized private fun jatah(t: LocalDate): Jatah { segarkan(); val awal = periode(t); return jatahKini.getOrPut(awal) { hitungJatah(awal) } }
    /**
     * Pengganti dipilih dari sisa yang benar-benar ada. Yang dibeli dikurangi dulu dengan masakan yang jadi, baru sisanya dibagikan
     * menurut urutan hari. Kalau tidak ada yang cukup, telur atau tahu, karena keduanya gampang dibeli lagi.
     */
    private fun hitungJatah(awal: LocalDate): Jatah {
        val porsi = h.selaras.bulan(h.selaras.bulanLauk(awal)); fun gramUtama(r: Resep) = (this.gramUtama(r) * porsi.porsi.lauk).roundToInt()
        val sisa = HashMap<String, Int>(); p.lauk.filter { it.kelompok !in LEPAS && it.kelompok != "sapi" }.flatMap { r -> r.utama.first().map { it to kolam(r.kelompok) } }.distinct().forEach { (b, k) -> val x = porsi.belanja.flatMap { it.barang }.find { it.nama == b }; if (x?.kali != null && ada(b, awal)) sisa.merge(k, (x.kali * 1000).toInt(), Int::plus) }
        val hari = (0L..13L).map { awal.plusDays(it) }.filter { it >= h.mulai }; val kosong = mutableListOf<Triple<LocalDate, Int, Makan>>()
        for (d in hari) for ((i, x) in dimasak(d, rencana(d))) { val r = p.lauk[x.resep!!]; if (kurang(r.utama, d) != null) kosong += Triple(d, i, x) else sisa.computeIfPresent(kolam(r.kelompok)) { _, g -> g - gramUtama(r) } }
        val ganti = HashMap<Pair<LocalDate, Int>, Resep?>(); val pakai = HashMap<Resep, Int>()
        for ((d, i, x) in kosong) { val dekat = (-1L..1L).flatMap { n -> val e = d.plusDays(n); dimasak(e, rencana(e)).map { (k, y) -> ganti[e to k] ?: p.lauk[y.resep!!] } }.toSet()
            fun cukup(r: Resep) = r.kelompok in LEPAS || (if (r.kelompok == "sapi") r.utama.first().any { b -> (andai?.takeIf { it.first == b }?.second ?: kunciStok[b]?.let { c.cekAda(it) }) == true } else false) || (sisa[kolam(r.kelompok)] ?: 0) >= gramUtama(r) * kali(r, x.dua())
            val pilihan = p.mirip[p.lauk[x.resep!!].kelompok].orEmpty().map { k -> p.lauk.filter { it.kelompok == k && bisa(it, d) && cukup(it) } }.firstOrNull { it.isNotEmpty() }
            val r = pilihan?.sortedWith(compareBy({ it in dekat }, { pakai[it] ?: 0 }, { p.lauk.indexOf(it) }))?.first(); ganti[d to i] = r
            if (r != null) { pakai.merge(r, 1, Int::plus); sisa.computeIfPresent(kolam(r.kelompok)) { _, g -> g - (gramUtama(r) * kali(r, x.dua())).toInt() } } }
        return Jatah(ganti, sisa.filterValues { it >= 150 })
    }
    /** Isi plastik cadangan, tanpa bumbu: lauknya dan gramnya. */
    fun cadangan(hari: LocalDate = hariIni()): List<Pair<String, Int>> = jatah(awalPaket(hari)).sisa.toList().sortedBy { it.first }.map { (k, g) -> (if (k == "tuna") listOf("Tuna", "Cakalang").filter { ada(it, awalPaket(hari)) }.joinToString(" dan ") { it.lowercase() } else if (k == "ikan") "ikan karang" else k) to g }
    /** Pilihan tukar menu yang bahannya ada: nomor pilihan dan isinya. */
    fun pilihan(t: LocalDate, i: Int): List<Pair<Int, Makan>> { val m = rencana(t).makan[i]; val kini = menu(t).makan[i].judul
        return (p.cadangan[m.jenis]?.withIndex()?.filter { kurang(it.value.butuh, t) == null }?.map { it.index } ?: if (m.resep == null) emptyList() else p.lauk.indices.filter { bisa(p.lauk[it], t) }).map { it to jadi(susun(m, t, it, i), t) }.filter { it.second.judul != kini } }
    /** Pilihan yang cuma kurang barang stok rumah, dengan barang yang perlu ada. Memilihnya berarti barangnya ada di rumah. */
    fun pilihanStok(t: LocalDate, i: Int): List<PilihanStok> { val m = rencana(t).makan[i]; val kini = menu(t).makan[i].judul; val daftar = p.cadangan[m.jenis]
        fun perlu(butuh: List<List<String>>): List<String>? { val kurang = butuh.filter { g -> g.none { ada(it, t) } }; return if (kurang.isEmpty() || kurang.any { g -> g.none { it in kunciStok } }) null else kurang.map { g -> g.first { it in kunciStok } }.distinct() }
        val biasa = if (daftar != null) daftar.indices.mapNotNull { k -> perlu(daftar[k].butuh)?.let { PilihanStok(k, susun(m, t, k, i), it) } } else if (m.resep == null) emptyList() else p.lauk.indices.mapNotNull { k -> perlu(p.lauk[k].utama)?.let { PilihanStok(k, susun(m, t, k, i), it) } }
        val ringan = if (!m.jenis.startsWith("snack")) emptyList() else stokRumah.indices.mapNotNull { k -> camilan(m, k)?.let { x -> PilihanStok(AWAL_CAMILAN + k, x, stokRumah[k].let { if (ada(it, t)) emptyList() else listOf(it) }) } }
        return (biasa + ringan).map { PilihanStok(it.nomor, jadi(it.makan, t), it.perlu) }.filter { x -> x.makan.judul != kini && x.perlu.none { h.selaras.nggak(it, t) } } }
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
    fun beratFreezer(isi: List<Plastik> = paket()) = isi.sumOf { it.gram } + (if ("sisa" in p.teks) cadangan().sumOf { it.second } else 0) + gramSapi() + (p.freezer?.lain?.filter { it.third.isEmpty() }?.sumOf { it.second } ?: 0)
    /** Daging sapi yang masih harus beku: jatah buat lusa dan seterusnya, selama stoknya ada. */
    private fun gramSapi() = (2L..27L).map { hariIni().plusDays(it) }.flatMap { d -> masakan(d).map { it.resep!! } }.filter { dagingBeku(it) }.sumOf { gramUtama(p.lauk[it]) }
    /** Yang diambil untuk satu hari: masakannya dan takaran pokoknya. */
    fun ambil(t: LocalDate): List<Pair<Makan, String>> { val hari = t.hari.take(3)
        return menu(t).makan.filter { it.jenis in listOf("siang", "malam") && !it.bekal && it.resep != null }.map { m -> val porsi = if ("bekal" in m.label) 2 else 1; val kapan = if (m.jenis == "siang") "Makan siang" else "Makan malam"
            val rak = p.persiapan.rak.find { it.first == "$hari · $kapan" }?.second?.firstOrNull()?.let { pisahTakaran(it) }; val pokok = h.selaras.pokok.find { it.nama == m.pokok }; val f = h.selaras.porsi(t).karbo; val beli = pokok?.let { dibeli(it.barang, t) }
            val sesuai = rak != null && pokok != null && kunciGambar(rak.first) == kunciGambar(pokok.barang)
            val gram = if (sesuai) Selaras.gramBaris(rak!!.second) else pokok?.mentah?.times(porsi.toDouble()) ?: 0.0
            m to (if (pokok == null) "" else if (beli != null) "${beli.nama.lowercase()} ${h.setara(h.bahan(pokok.barang)!!, beli, gram * f)} g" else "${namaPendek(pokok.barang).replace("nasi", "beras")} ${if (f != 1.0) "${bulat5(gram * f)} g" else if (sesuai) rak!!.second else "${pokok.mentah * porsi} g"}") } }
    private fun bulat5(v: Double) = maxOf(5, (v / 5).roundToInt() * 5)
    /** Takaran karbo sekali makan pada tanggal itu, sesudah dimasak. Null kalau tidak ada karbonya. */
    fun takarKarbo(m: Makan, t: LocalDate): Int? { val x = h.selaras.pokok.find { it.nama == m.pokok } ?: return null; val g = x.matang * h.selaras.porsi(t).karbo; val beli = dibeli(x.barang, t); return if (beli != null) h.setara(h.bahan(x.barang)!!, beli, x.mentah * h.selaras.porsi(t).karbo) else (g / 10).roundToInt() * 10 }
    /** Gram lauk mentah sekali makan. Null kalau resepnya tidak menyebut gram. */
    fun takarLauk(m: Makan, t: LocalDate): Int? = m.resep?.let { r -> h.selaras.gramSekali(r, t) }?.takeIf { it > 0 }
    /** Nama dan gram yang ditimbang untuk sekali makan: lauk mentah, lalu karbo yang sudah matang. */
    fun takaran(m: Makan, t: LocalDate): List<Pair<String, Int>> = listOfNotNull(takarLauk(m, t)?.let { g -> val r = p.lauk[m.resep!!]; val b = r.utama.first().firstOrNull { ada(it, t) } ?: r.utama.first().first(); val beli = r.utama.flatten().firstNotNullOfOrNull { x -> dibeli(x, t)?.let { x to it } }
        if (beli != null) "${beli.second.nama.lowercase()} mentah" to h.setara(h.bahan(beli.first)!!, beli.second, g.toDouble()) else "${namaPendek(b)} mentah" to g }, takarKarbo(m, t)?.let { g -> val k = h.selaras.pokok.first { it.nama == m.pokok }; (dibeli(k.barang, t)?.nama?.lowercase() ?: m.pokok) to g })
    /** Baris kecil di bawah nama menu. Selama porsinya persis punya program, isinya cuma karbo dan sayurnya. */
    fun keterangan(m: Makan, t: LocalDate): String { if (h.selaras.porsi(t) == Porsi.PAS) return (listOf(m.pakai).filter { it.isNotEmpty() }.map { "pakai $it" } + m.pendamping).joinToString(", ")
        val g = takaran(m, t); return ((if (m.porsi != 1.0) listOf("${tulisPorsi(m.porsi)} porsi") else emptyList()) + g.map { (n, x) -> "$n $x g" } + (if (g.isEmpty()) m.pendamping else listOf(m.judul.split(" + ").drop(2).joinToString(", ")))).filter { it.isNotEmpty() }.joinToString(", ") }
    /** Porsi oat yang direndam sekaligus malam ini. Direndam Sabtu dan Selasa malam, ditambah malam sebelum program mulai. */
    fun rendamOat(t: LocalDate): Int { val malam = { d: LocalDate -> d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.TUESDAY }
        if (!malam(t) && t.plusDays(1) != h.mulai || t.plusDays(1) < h.mulai) return 0
        var n = 0; var d = t.plusDays(1); do { if (menu(d).makan[0].judul.startsWith("Overnight")) n++; d = d.plusDays(1) } while (!malam(d.minusDays(1))); return n }

    /* ---- plastik lauk ---- */
    /** Senin pertama yang memakai belanja dua mingguan terakhir. */
    fun awalPaket(hari: LocalDate = hariIni()): LocalDate { val t = maxOf(hari, belanjaMulai); val jarak = selisih(belanjaMulai, t).floorDiv(14) * 14L; val b = belanjaMulai.plusDays(jarak); return b.plusDays((8L - b.dayOfWeek.value) % 7) }
    /** Masakan dua minggu dikelompokkan menurut lauknya, dua masakan per plastik. Yang dipakai duluan di atas. */
    fun paket(hari: LocalDate = hariIni()): List<Plastik> { val awal = awalPaket(hari)
        val semua = (-1L..13L).flatMap { d -> val t = awal.plusDays(d); if (d < 0 && awal != h.mulai) emptyList() else masakan(t).map { Ruang(t, it.resep!!, it.sayur == "kangkung", kali(p.lauk[it.resep], it.dua()), resep(it.resep, t).gram) } }
        return semua.filter { 'p' in p.lauk[it.resep].tempat && !dagingBeku(it.resep) }.groupBy { p.lauk[it.resep].kelompok }.flatMap { (k, isi) -> isi.chunked(2).map { Plastik(k, it) } } }
    /** Plastik lauk, ditambah satu buat cadangan kalau ada sisa. */
    fun jumlahPlastik(isi: List<Plastik> = paket()) = isi.size + (if ("sisa" in p.teks && cadangan().isNotEmpty()) 1 else 0) + (if ("sayur" in p.teks) 1 else 0)
    /** Daging sapi sudah beku di kantongnya sendiri, jadi bumbunya diambil dari wadah bumbu beku. */
    fun dagingBeku(resep: Int) = p.semuaResep[resep].let { it.kelompok == "sapi" && 'b' in it.tempat }
}
/** Satu pilihan tukar menu: nomornya, isinya, dan barang stok yang harus ada. */
class PilihanStok(val nomor: Int, val makan: Makan, val perlu: List<String>)
/** Satu masakan di dalam plastik. */
class Ruang(val tanggal: LocalDate, val resep: Int, val kangkung: Boolean, val kali: Float = 1f, val gram: Int = 0) { val kunci get() = "pl_${tanggal}_$resep" }
/** Satu plastik berisi satu atau dua masakan dari lauk yang sama, diikat karet di tengahnya. */
class Plastik(val lauk: String, val ruang: List<Ruang>) { val gram get() = ruang.sumOf { (it.gram * it.kali).toInt() + if (it.kangkung) KANGKUNG else 0 } }
/** Lauk pengganti yang tidak dihitung gramnya, karena gampang dibeli lagi. */
private val LEPAS = setOf("telur", "tahu")
/** Satu gumpal kangkung rebus yang ikut masuk plastik. */
private const val KANGKUNG = 200

/** Nomor tukar camilan stok, supaya tidak bertabrakan dengan nomor pilihan biasa. */
private const val AWAL_CAMILAN = 1000
private const val DARI_STOK = "Dari stok rumah."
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
