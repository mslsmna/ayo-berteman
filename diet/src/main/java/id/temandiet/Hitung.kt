package id.temandiet

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit.DAYS
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt

/** Jam perangkat, bisa diganti waktu menguji. */
var jam: () -> LocalDateTime = { LocalDateTime.now() }
fun hariIni(): LocalDate = jam().toLocalDate()

private val HARI = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
private val BULAN = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
val LocalDate.hari get() = HARI[dayOfWeek.value - 1]
val LocalDate.bulan get() = BULAN[monthValue - 1]
fun LocalDate.tulis() = "$dayOfMonth $bulan $year"
fun selisih(a: LocalDate, b: LocalDate) = DAYS.between(a, b).toInt()
fun koma(v: Double): String { val r = (v * 10).roundToInt() / 10.0; return (if (r == r.toInt().toDouble()) r.toInt().toString() else r.toString()).replace('.', ',') }
fun ribuan(n: Int): String = (if (n < 0) "-" else "") + abs(n).toString().reversed().chunked(3).joinToString(".").reversed()
fun rupiah(n: Int) = "Rp" + ribuan(n)

/** "06.30" menjadi 6,5. */
fun jamAngka(t: String) = t.split('.', ':').let { it[0].toFloat() + it[1].toFloat() / 60 }

/** Langkah latihan di penghitung waktu. */
class Langkah(val judul: String, val ket: String, val detik: Int, val istirahat: Boolean = false)
class Titik(val minggu: Int, val kg: Double)
class StokOnline(val barang: Online, val sisa: Double?, val habis: LocalDate, val pesan: LocalDate, val lagi: Int)

class Hitung(val p: Program, val c: Catatan, private val pasar: DaftarBahan = Pasar.daftar) {
    val mulai: LocalDate = LocalDate.parse(p.mulai)
    private var versiSelaras = -1; private var kunciSelaras = ""; private var kunciRencana = ""; private var selarasKini: Selaras? = null
    /** Program yang sudah disesuaikan ke profil dan budget. Dihitung ulang cuma kalau isian yang menentukannya berubah. */
    val selaras: Selaras @Synchronized get() { val v = c.versi; val t = hariIni(); val ada = selarasKini; if (ada != null && v == versiSelaras && ada.hariIni == t) return ada; versiSelaras = v
        val k = c.kunciKeadaan + t; if (ada != null && k == kunciSelaras) return ada; kunciSelaras = k; val r = c.kunciRencana + t; val sama = r == kunciRencana; kunciRencana = r
        return coba(c.keadaan).also { if (ada != null && sama) it.lanjutkan(ada); selarasKini = it } }
    /** Hasilnya kalau isiannya begini, tanpa menyimpan apa-apa. */
    fun coba(k: Keadaan) = Selaras(p, k, hariIni(), pasar)
    /** Rencana lauk dikunci begitu belanja bulan itu jalan, supaya yang sudah dibeli tidak berganti. Cuma perlu kalau budgetnya diisi. */
    fun bekukan() { val s = selaras; val b = s.bulanBelanja(hariIni()); if (s.budget(b) <= 0 || "${s.mulai(b)}" in s.k.beku || hariIni() < s.mulai(b)) return
        if (hariIni() > s.mulai(b) || adaptif.jadwal.any { it.tanggal!! >= s.mulai(b) && adaptif.disentuh(it) }) c.bekukan(s.mulai(b), s.bulan(b).rencana) }
    fun bahan(nama: String) = pasar.cari(nama)
    /** Gram bahan `ke` yang setara dengan sekian gram bahan `dari`, dua-duanya ditimbang mentah. */
    fun setara(dari: Bahan, ke: Bahan, gram: Double): Int = (pasar.setara(dari, ke, (gram * dari.bersih).roundToInt()) / ke.bersih / 10).roundToInt() * 10
    val fase: Fase get() = selaras.fase
    val nomorFase: Int get() = selaras.faseHari(hariIni())
    fun hariKe(t: LocalDate) = selisih(mulai, t)
    val sebelumMulai get() = hariKe(hariIni()) < 0
    val mingguKe get() = maxOf(1, hariKe(hariIni()).floorDiv(7) + 1)
    val mingguRingan get() = mingguKe % 4 == 0

    /* ---- menu ---- */
    fun menuB(n: Int) = maxOf(0, n) / 7 % 2 == 1
    fun mingguMenu(n: Int) = if (menuB(n)) p.menuB else p.menuA
    val awalMinggu: LocalDate get() = mulai.plusDays(maxOf(0, hariKe(hariIni())).toLong() / 7 * 7)
    val adaptif = MenuAdaptif(this)
    /** Kosong kalau takaran karbonya sudah dihitung dari profil. */
    val catatanFase get() = if (selaras.porsi(maxOf(hariIni(), mulai)) != Porsi.PAS) "" else when (nomorFase) {
        1 -> "Fase 2: kurangi nasi merah, kentang, dan ubi sekitar 20%. Lauk tetap."
        2 -> "Fase 3: kurangi karbo sekitar 30% dan minyak jadi 1 sdt sehari. Lauk tetap."
        else -> ""
    }
    val menuHariIni: HariMenu get() = adaptif.menu(maxOf(hariIni(), mulai))
    fun tuntas(t: LocalDate) = c.log(t).makan.let { m -> adaptif.menu(t).makan.indices.all { it in m } }
    fun kunciJadwal(t: LocalDate) = when (t.dayOfWeek) { DayOfWeek.FRIDAY -> "B"; DayOfWeek.SATURDAY -> "S"; DayOfWeek.SUNDAY -> "M"; else -> "A" }

    /* ---- belanja ---- */
    fun harga(b: Barang) = c.harga(b.tampil) ?: b.hargaAwal
    fun biaya(b: Barang) = if (b.kali != null) (harga(b) * b.kali).roundToInt() else harga(b)
    fun biaya(d: JenisBelanja) = d.barang.sumOf { biaya(it) }
    /** Belanja bulan yang lagi jalan, dihitung 28 hari. Yang tidak terjadwal tidak masuk budget. */
    val belanjaSebulan get() = selaras.let { it.sebulan(it.bulanBelanja(hariIni())) }
    /** Budget satu bulan belanja: yang diisi sendiri, atau angka bawaan program. Nol berarti belum ada. */
    fun budget(bulan: Int) = selaras.budget(bulan).takeIf { it > 0 } ?: p.budget
    fun hargaOnline(o: Online) = c.harga("@" + o.id) ?: o.harga
    val onlineSebulan get() = p.online.sumOf { (hargaOnline(it) * it.harian * 30 / it.isi).roundToInt() }
    /** Sisa stok berkurang sendiri tiap hari sejak diisi. Batas pesan dihitung mundur dari lama kirim. */
    val stokOnline: List<StokOnline> get() {
        val t = hariIni(); val dasar = maxOf(t, mulai)
        return p.online.map { o ->
            val diisi = c.sisaOnline(o.id) ?: o.awal.toDouble().takeIf { it > 0 }
            val lewat = selisih(maxOf(c.tanggalOnline(o.id) ?: mulai, mulai), dasar)
            val sisa = diisi?.let { maxOf(0.0, it - lewat * o.harian) }
            val habis = dasar.plusDays(((sisa ?: 0.0) / o.harian + 1e-9).toLong())
            val pesan = habis.minusDays(p.kirimHari.toLong())
            StokOnline(o, sisa, habis, pesan, selisih(t, pesan))
        }
    }
    val harusPesan get() = stokOnline.filter { it.sisa != null && it.lagi <= 3 }

    /* ---- perkiraan berat ---- */
    /** Profil pertama orang yang sekarang memakai HP ini. Null kalau orangnya masih yang di program. */
    private val orangIni: Setelan? get() { val s = c.setelan; val kini = s.lastOrNull()?.badan ?: return null; val i = s.indexOfLast { !it.badan.orangSama(kini) }; return if (i >= 0) s[i + 1] else if (selaras.asal.orangSama(kini)) null else s.first() }
    /** Awal grafik berat. Kalau HP-nya pindah orang, timbangan orang sebelumnya tidak ikut dihitung sebagai turunnya. */
    val mulaiBerat: LocalDate get() = orangIni?.tanggal ?: mulai
    val beratAwal: Double get() = orangIni?.badan?.berat ?: c.beratAwal
    val berat: List<Ukur> get() = orangIni.let { o -> if (o == null) c.berat else c.berat.filter { it.tanggal >= o.tanggal } }
    val perkiraan: List<Titik> get() {
        c.setelan.lastOrNull()?.let { return perkiraanProfil(it) }
        var kg = c.beratAwal; var m = 0; val titik = mutableListOf(Titik(0, kg))
        p.fase.forEachIndexed { i, f ->
            if (kg > f.ke) {
                repeat(maxOf(1, ((minOf(kg, f.dari.toDouble()) - f.ke) / f.laju).roundToInt())) { m++; kg = (maxOf(f.ke.toDouble(), kg - f.laju) * 100).roundToInt() / 100.0; titik += Titik(m, kg) }
                if (i < p.fase.lastIndex) { m++; titik += Titik(m, kg) }
            }
        }
        return titik
    }
    /** Dari berat waktu profilnya disimpan, turun menurut jatahnya sampai target. Tanpa defisit, garisnya datar. */
    private fun perkiraanProfil(s: Setelan): List<Titik> { val j = selaras.jatah(hariIni().plusDays(1))!!; val m0 = maxOf(0, selisih(mulaiBerat, s.tanggal)).floorDiv(7); val kini = s.badan.berat; val titik = mutableListOf(Titik(0, if (m0 == 0) kini else beratAwal)); if (m0 > 0) titik += Titik(m0, kini)
        if (j.tahan != null || s.target <= 0 || s.target >= kini || j.turun < .05) return titik + Titik(m0 + 12, kini)
        var kg = kini; var m = m0; while (kg > s.target && m < m0 + 200) { m++; kg = (maxOf(s.target, kg - j.turun) * 100).roundToInt() / 100.0; titik += Titik(m, kg) }; return titik }
    /** Berat yang ditandai di grafik: ujung tiap fase, atau target dari profil. */
    val tandaBerat: List<Double> get() = if (selaras.pakaiFase) p.fase.map { it.ke.toDouble() } else listOf(c.target).filter { it > 0 }
    /** Berat menurut rencana pada satu tanggal, atau null di luar masa program. */
    fun rencanaBerat(t: LocalDate): Double? { val m = selisih(mulaiBerat, t) / 7.0; val r = perkiraan; if (m < 0 || m > r.last().minggu) return null; val i = m.toInt().coerceAtMost(r.lastIndex - 1).coerceAtLeast(0); val b = r.getOrElse(i + 1) { r[i] }; return r[i].kg + (b.kg - r[i].kg) * (m - i) }
    /** Turunnya sedang dijalankan. Tanpa target, atau waktu targetnya ditahan demi kesehatan, tidak ada tanggal yang ditunggu. */
    val adaTarget: Boolean get() = perkiraan.let { it.last().minggu > 0 && it.last().kg < it.first().kg - .04 }
    val tanggalTarget: LocalDate get() = mulaiBerat.plusWeeks(perkiraan.last().minggu.toLong())
    val rata7: Double? get() = berat.filter { selisih(it.tanggal, hariIni()) < 7 }.map { it.nilai }.average().takeIf { !it.isNaN() }
    val beruntun: Int get() { var n = 0; for (i in 0L until 366L) { if (c.log(hariIni().minusDays(i)).aktif) n++ else if (i > 0) break }; return n }
    val imt: Double? get() { val tb = angka(c.profil("tb")) / 100; return if (tb > 0 && c.beratKini > 0) c.beratKini / (tb * tb) else null }
    fun arti(imt: Double) = artiImt(imt)
    /** Rumus lingkar badan Angkatan Laut Amerika, dipakai kalau persen lemak tidak diisi. */
    val lemak: Double? get() {
        angka(c.profil("lemak")).let { if (it > 0) return it }
        val pg = angka(c.profil("pinggang")); val lh = angka(c.profil("leher")); val pl = angka(c.profil("pinggul")); val tb = angka(c.profil("tb"))
        if (pg <= 0 || lh <= 0 || tb <= 0 || pg <= lh || (!c.laki && pl <= 0)) return null
        val v = if (c.laki) 495 / (1.0324 - .19077 * log10(pg - lh) + .15456 * log10(tb)) - 450 else 495 / (1.29579 - .35004 * log10(pg + pl - lh) + .221 * log10(tb)) - 450
        return if (v > 2 && v < 70) (v * 10).roundToInt() / 10.0 else null
    }

    /* ---- latihan ---- */
    /** Nama latihan satu hari, tanpa rincian dalam kurung. */
    fun namaLatihan(hari: Int) = p.jadwalLatihan[hari].second.replace(Regex("\\s*\\(.*?\\)"), "").substringBefore(" + ").replace(Regex("\\s+\\d+( sampai \\d+)? menit$"), "")
    val latihanHariIni get() = p.jadwalLatihan[hariIni().dayOfWeek.value - 1].second
    val kunciLatihan get() = hariIni().toString() + fase.nama
    /** Susunan penghitung waktu, diturunkan dari tabel latihan di program supaya angkanya selalu sama. */
    fun susunLatihan(): List<Langkah> { if (!p.adaLatihan) return emptyList()
        val nomorFase = nomorFase; val x = p.latihan.getValue(fase.nama); val m = mingguKe; val ringan = mingguRingan
        val bolehRoller = nomorFase > 0 || m >= 3
        val (cepat, santai) = when (nomorFase) { 0 -> 30 to 60; 1 -> 45 to 45; else -> 30 to 30 }
        val l = mutableListOf(Langkah("Pemanasan", "Jalan di tempat, putar bahu dan pinggul, 10 squat pelan.", 180))
        fun jeda(berikut: String, detik: Int) { l += Langkah("Istirahat", "Berikutnya: $berikut", detik, true) }
        fun kuat(baris: List<Gerakan>) = baris.forEachIndexed { k, g ->
            val emom = Regex("^EMOM.*ganjil (.*), menit genap (.*)$").find(g.nama)
            if (emom != null) { val n = if (ringan) 14 else 20; for (i in 0 until n) l += Langkah("EMOM menit ${i + 1}/$n", emom.groupValues[1 + i % 2] + ", sisa menitnya istirahat.", 60) }
            else {
                val n0 = awalAngka(g.set) ?: 3; val n = if (ringan) maxOf(1, (n0 * 2 / 3.0).roundToInt()) else n0
                val detik = if ("dtk" in g.set && "rep" !in g.set) awalAngka(g.set.substringAfter('x', "")) ?: 30 else 45
                val ket = g.set.replace(Regex("^\\d+\\s*(x|putaran:)\\s*"), "") + " · " + g.alat + if (g.tempo == "-") "" else " · tempo " + g.tempo
                for (i in 0 until n) { l += Langkah("${g.nama} · set ${i + 1}/$n", ket, detik); jeda(if (i + 1 < n) "${g.nama} set ${i + 2}" else baris.getOrNull(k + 1)?.nama ?: "bagian terakhir", awalAngka(g.istirahat) ?: 60) }
            }
        }
        fun interval(menit: Int) { val n = maxOf(1, (menit * 60.0 / (cepat + santai)).roundToInt()); for (i in 0 until n) { l += Langkah("Stepper cepat ${i + 1}/$n", "Tempo cepat, badan tegak.", cepat); l += Langkah("Stepper santai", "Napas teratur.", santai, true) } }
        fun skipping() {
            if (m < 3) l += Langkah("Lompat kecil tanpa tali", "Atau jalan di tempat. Kalau lutut atau tulang kering sakit, ganti stepper.", 180)
            else for (i in 0 until 6) { l += Langkah("Skipping ${i + 1}/6", "Pakai sepatu dan lompat di atas matras. Kalau lutut sakit, ganti stepper.", 30); jeda(if (i < 5) "skipping lagi" else "pendinginan", 30) }
        }
        fun stepperSantai(menit: Int) { l += Langkah("Stepper santai", "Tempo masih bisa sambil ngobrol.", menit * 60) }
        when (hariIni().dayOfWeek!!) {
            DayOfWeek.MONDAY -> { kuat(x.a); skipping() }
            DayOfWeek.TUESDAY -> {
                if (ringan) stepperSantai(20) else interval(when (nomorFase) { 0 -> minOf(30, 18 + 2 * m) - 6; 1 -> 30; else -> 18 })
                kuat(listOfNotNull(x.a.find { it.nama.startsWith("Plank") }, if (bolehRoller) (x.b + x.a).find { it.nama.startsWith("Ab roller") } else Gerakan("Dead bug", "Badan sendiri", "3 x 6 / sisi", "pelan", "45 dtk")))
            }
            DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY -> { kuat(x.b.filter { bolehRoller || !it.nama.startsWith("Ab roller") }); skipping() }
            DayOfWeek.THURSDAY -> { stepperSantai(if (ringan) 20 else when (nomorFase) { 0 -> minOf(40, 29 + m); 1 -> 40; else -> 45 }); l += Langkah("Mobilitas pinggul dan bahu", "Gerakan pelan.", 300) }
            DayOfWeek.FRIDAY -> { kuat(x.a); interval(10) }
            DayOfWeek.SUNDAY -> { stepperSantai(15); l += Langkah("Peregangan", "Paha, betis, punggung, bahu.", 600); return l }
        }
        l += Langkah("Pendinginan", "Tarik otot pelan-pelan, napas panjang.", 180)
        return l
    }
    private fun awalAngka(t: String) = Regex("^\\s*(\\d+)").find(t)?.groupValues?.get(1)?.toInt()
}

fun artiImt(imt: Double) = when { imt < 18.5 -> "di bawah normal"; imt < 23 -> "normal"; imt < 25 -> "sedikit berlebih"; imt < 30 -> "berlebih"; else -> "jauh berlebih" }

/** Daftar gerakan tanpa pengulangan set: nama, lalu takarannya seperti "3 × 10" atau "20 menit". */
fun List<Langkah>.ringkas(): List<Pair<String, String>> = filterNot { it.istirahat }.groupBy { it.judul.replace(Regex(" · set .*| \\d+/\\d+$"), "") }.map { (nama, set) ->
    val x = set.first(); val ulangan = if (" · " in x.ket) x.ket.substringBefore(" · ").replace(Regex("\\s*\\(.*\\)"), "") else if (x.detik >= 60) "${x.detik / 60} menit" else "${x.detik} dtk"
    nama to if (set.size > 1) "${set.size} × $ulangan" else ulangan
}

fun ciri(r: Resep): String = listOfNotNull(
    "Tinggi protein".takeIf { r.gizi[1] >= 25 },
    "Pedas".takeIf { Regex("rica|pedas|sambal|cabai|balado|dabu", RegexOption.IGNORE_CASE).containsMatchIn(r.judul + r.bahan.joinToString(" ")) },
    "Dingin".takeIf { Regex("Es |dingin|Overnight|Smoothie|Tonik", RegexOption.IGNORE_CASE).containsMatchIn(r.judul) },
    "Cocok buat bekal".takeIf { r.pasangan.isNotEmpty() }, "Rendah lemak".takeIf { r.gizi[3] <= 6 },
).joinToString(", ")
