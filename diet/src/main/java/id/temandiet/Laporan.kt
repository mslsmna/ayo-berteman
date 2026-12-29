package id.temandiet

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.OutputStream
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/** Angka satu rentang hari, dihitung dari yang benar-benar dicentang. */
class Rekap(h: Hitung, val dari: LocalDate, val sampai: LocalDate) {
    val hari = (0..maxOf(0, selisih(dari, sampai))).map { dari.plusDays(it.toLong()) }
    private val log = hari.map { it to h.c.log(it) }
    private val menu = log.map { (t, l) -> h.adaptif.menu(t).makan.let { m -> l.makan.mapNotNull { m.getOrNull(it) } to m.size } }
    /** Hari yang ada catatannya. Hari kosong berarti tidak dicatat, bukan tidak makan. */
    val tercatat = log.indices.filter { log[it].second.let { l -> l.makan.isNotEmpty() || l.air > 0 || l.gerak } }
    private val harian = menu.filter { it.first.size >= it.second - 1 && it.second > 0 }.map { it.first }
    val lengkap get() = harian.size
    val kkal get() = harian.map { m -> m.sumOf { it.kkal } }.average()
    val protein get() = harian.map { m -> m.sumOf { it.protein } }.average()
    val karbo get() = harian.map { m -> m.sumOf { it.karbo } }.average()
    val lemak get() = harian.map { m -> m.sumOf { it.lemak } }.average()
    val porsi get() = if (tercatat.isEmpty()) 0f else tercatat.map { menu[it].first.size / menu[it].second.toFloat() }.average().toFloat()
    val air get() = tercatat.map { log[it].second.air }.average()
    val latihan get() = log.count { it.second.gerak }
    val berat = h.c.berat.filter { it.tanggal in dari..sampai }.map { it.nilai }
}

/** Laporan A4 yang bisa dibawa ke dokter atau puskesmas: ringkasan, perjalanan berat, kebiasaan harian, dan riwayat. */
class Laporan(ctx: Context, m: Milik) {
    private val c = m.catatan; private val h = m.hitung; private val p = m.program
    private val huruf = ctx.resources.let { r -> listOf(R.font.instrument_biasa, R.font.instrument_sedang, R.font.instrument_tebal, R.font.instrument_miring).map { r.getFont(it) } }
    private val biasa = huruf[0]; private val sedang = huruf[1]; private val tebal = huruf[2]; private val miring = huruf[3]
    private val dok = PdfDocument(); private lateinit var hal: PdfDocument.Page; private lateinit var k: Canvas; private var nomor = 0; private var y = 0f
    private val akhir = maxOf(hariIni(), h.mulai); private val dari = maxOf(h.mulai, akhir.minusDays(27)); private val rekap = Rekap(h, dari, akhir)

    /* ---- alat gambar ---- */
    private fun cat(u: Float, f: Typeface = biasa, warna: Int = TINTA, rata: Paint.Align = Paint.Align.LEFT) = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply { textSize = u; typeface = f; color = warna; textAlign = rata; hinting = Paint.HINTING_OFF; if (u > 17) letterSpacing = -.02f }
    private fun bidang(warna: Int, a: Int = 255) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = warna; alpha = a }
    private fun goresan(warna: Int, tebal: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = warna; style = Paint.Style.STROKE; strokeWidth = tebal; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private fun tulis(t: String, x: Float, yy: Float, q: TextPaint) = k.drawText(t, x, yy, q)
    private fun baru() { if (nomor > 0) tutup(); nomor++; hal = dok.startPage(PdfDocument.PageInfo.Builder(LEBAR.toInt(), TINGGI.toInt(), nomor).create()); k = hal.canvas; y = 50f }
    private fun tutup() { val q = cat(8.5f, biasa, REDUP); tulis("Rantang, ${hariIni().tulis()}", TEPI, TINGGI - 28, q); tulis("$nomor", KANAN, TINGGI - 28, cat(8.5f, biasa, REDUP, Paint.Align.RIGHT)); dok.finishPage(hal) }
    private fun ruang(t: Float) { if (y + t > TINGGI - 54) baru() }
    private fun paragraf(t: String, q: TextPaint, x: Float = TEPI, lebar: Float = KANAN - TEPI, sesudah: Float = 6f): Float { val l = StaticLayout.Builder.obtain(t, 0, t.length, q, lebar.toInt()).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0f, 1.18f).build(); ruang(l.height.toFloat()); k.save(); k.translate(x, y); l.draw(k); k.restore(); y += l.height + sesudah; return l.height.toFloat() }
    private fun judul(t: String, ket: String = "", perlu: Float = 90f) { y += 22; ruang(perlu); tulis(t, TEPI, y + 12, cat(14.5f, tebal)); if (ket.isNotEmpty()) tulis(ket, KANAN, y + 12, cat(9.5f, miring, REDUP, Paint.Align.RIGHT)); y += 24 }
    private fun tabel(kepala: List<String>, baris: List<List<String>>, kolom: List<Float>, x: Float = TEPI, lebar: Float = KANAN - TEPI) {
        fun satu(b: List<String>, f: Typeface, warna: Int, u: Float) { var kx = x; b.forEachIndexed { i, t -> val l = kolom[i] * lebar; if (i == 0) tulis(t, kx, y + 12, cat(u, f, warna)) else tulis(t, kx + l, y + 12, cat(u, f, warna, Paint.Align.RIGHT)); kx += l }; y += 18; k.drawLine(x, y, x + lebar, y, goresan(GARIS, .7f)) }
        satu(kepala, sedang, REDUP, 8.8f); baris.forEach { ruang(18f); satu(it, biasa, TINTA, 9.8f) } }

    /* ---- isi ---- */
    fun tulis(o: OutputStream) { halamanRingkas(); halamanKebiasaan(); halamanRiwayat(); tutup(); dok.writeTo(o); dok.close() }

    private fun halamanRingkas() {
        baru(); laut()
        tulis("Laporan progres", TEPI, 62f, cat(27f, tebal)); tulis("Minggu ke-${h.mingguKe}, ${h.mulai.tulis()} sampai ${akhir.tulis()}", TEPI, 82f, cat(10.5f, biasa, REDUP))
        val diri = "${if (c.laki) "Laki-laki" else "Perempuan"}, ${c.profil("umur")} tahun, ${c.profil("tb").replace('.', ',')} cm"; tulis(diri, KANAN, 62f, cat(10.5f, sedang, TINTA, Paint.Align.RIGHT)); if (c.target > 0) tulis("Target ${koma(c.target)} kg", KANAN, 82f, cat(10.5f, biasa, REDUP, Paint.Align.RIGHT))
        // Angka utama: berat terakhir dan perubahannya, lalu empat angka pendamping.
        val kini = c.beratKini; val beda = kini - h.beratAwal; val besar = cat(54f, sedang); tulis(koma(kini), TEPI - 2, 158f, besar); val lebarAngka = besar.measureText(koma(kini)); tulis("kg", TEPI + lebarAngka + 5, 158f, cat(15f, miring, REDUP))
        tulis(if (h.berat.isEmpty()) "berat awal, belum ada timbangan" else "${if (beda > 0) "+" else if (beda < 0) "−" else ""}${koma(abs(beda))} kg dari ${koma(h.beratAwal)} kg", TEPI, 178f, cat(10.5f, biasa, REDUP))
        val angka = listOf((h.imt?.let { koma(it) } ?: "–") to "IMT, ${h.imt?.let { h.arti(it) } ?: ""}", (h.rata7?.let { koma(it) } ?: "–") to "kg, rata-rata 7 hari", (c.pinggang.lastOrNull()?.let { koma(it.nilai) } ?: "–") to "cm lingkar pinggang", if (h.adaTarget) h.tanggalTarget.let { "${it.dayOfMonth} ${it.bulan}" } to "perkiraan sampai ${koma(c.target)} kg" else "–" to "belum ada target turun")
        angka.forEachIndexed { i, (a, b) -> val x = 262f + (i % 2) * 154; val yy = 130f + (i / 2) * 44; tulis(a, x, yy, cat(20f, sedang)); tulis(b, x, yy + 14, cat(9f, biasa, REDUP)) }
        y = 196f; judul("Ringkasan", if (selisih(dari, akhir) < 1) "" else "${rekap.hari.size} hari terakhir"); ringkasan().forEach { paragraf(it, cat(11f), lebar = 470f, sesudah = 5f) }
        judul("Perjalanan berat", "putus-putus: rencana, garis: timbangan", 250f); petaBerat(TEPI, y, KANAN - TEPI, 208f); y += 214
        if (h.selaras.pakaiFase) { judul("Fase", perlu = 110f); fase() } else { judul("Jatah sehari", perlu = 60f); h.fase.let { f -> paragraf("${ribuan(f.kkal)} kkal, protein ${f.protein} g, karbo ${f.karbo} g, dan lemak ${f.lemak} g, dihitung dari profil terakhir.", cat(11f)) } }
    }
    /** Kalimat ditulis dari angkanya. Yang belum ada datanya tidak disebut. */
    private fun ringkasan(): List<String> { val s = mutableListOf<String>(); val kini = h.berat.lastOrNull()
        if (kini == null) s += "Belum ada timbangan. Berat awal ${koma(h.beratAwal)} kg" + if (c.target > 0) ", target ${koma(c.target)} kg." else "." else {
            val minggu = selisih(h.mulaiBerat, kini.tanggal) / 7.0; val turun = h.beratAwal - kini.nilai; val rencana = h.rencanaBerat(kini.tanggal); val laju = if (minggu >= 1) turun / minggu else null
            var t = if (turun > .04) "Berat turun ${koma(turun)} kg sejak ${h.mulaiBerat.tulis()}" else if (turun < -.04) "Berat naik ${koma(-turun)} kg sejak ${h.mulaiBerat.tulis()}" else "Berat masih sama dengan awal program"
            if (laju != null && laju > .04) t += ", rata-rata ${koma(laju)} kg per minggu"; t += "."; if (rencana != null) { val d = kini.nilai - rencana; t += if (abs(d) < .25) " Ini sesuai rencana (${koma(rencana)} kg)." else " Rencana di tanggal itu ${koma(rencana)} kg, jadi ${koma(abs(d))} kg ${if (d < 0) "lebih cepat" else "di belakang rencana"}." }
            if (laju != null && laju > h.beratAwal * .012 && minggu >= 3) t += " Turunnya lebih cepat dari 1% berat badan per minggu, sebaiknya dibicarakan dengan tenaga kesehatan."; s += t }
        if (c.pinggang.size > 1) { val d = c.pinggang.first().nilai - c.pinggang.last().nilai; s += "Lingkar pinggang ${if (d > 0) "berkurang" else "bertambah"} ${koma(abs(d))} cm sejak ${c.pinggang.first().tanggal.tulis()}." }
        val f = h.fase; if (rekap.lengkap > 0) s += "Pada ${rekap.lengkap} hari yang makannya tercatat lengkap, rata-rata ${ribuan(rekap.kkal.roundToInt())} kkal dan ${rekap.protein.roundToInt()} g protein sehari. Targetnya ${ribuan(f.kkal)} kkal dan ${f.protein} g."
        if (rekap.tercatat.isNotEmpty()) s += "${(rekap.porsi * 100).roundToInt()}% menu dimakan sesuai rencana, air rata-rata ${koma(rekap.air)} gelas" + if (p.adaLatihan) ", dan latihan ${rekap.latihan} kali dalam ${rekap.hari.size} hari." else "."
        return s }
    /** Hiasan satu-satunya: lapisan laut tipis di kepala halaman pertama. */
    private fun laut() { listOf(B1 to 104f, B2 to 40f).forEachIndexed { i, (warna, dasar) -> k.drawPath(Path().apply { moveTo(0f, 0f); lineTo(0f, dasar); var x = 0f; while (x <= LEBAR + 4) { lineTo(x, dasar + sin(x / LEBAR * 6.4f + i * 2.1f) * 5); x += 4 }; lineTo(LEBAR, 0f); close() }, bidang(warna, if (i == 0) 150 else 120)) } }

    private fun petaBerat(x0: Float, y0: Float, l: Float, t: Float) { val r = h.perkiraan; val timbang = h.berat.filter { selisih(h.mulaiBerat, it.tanggal) >= 0 }; val maks = maxOf(r.last().minggu.toFloat(), timbang.lastOrNull()?.let { selisih(h.mulaiBerat, it.tanggal) / 7f } ?: 0f, 1f)
        val atas = ceil((maxOf(r.first().kg, timbang.maxOfOrNull { it.nilai } ?: 0.0) + .5) / 5) * 5; val bawah = floor((minOf(r.last().kg, timbang.minOfOrNull { it.nilai } ?: 999.0) - .5) / 5) * 5; val kiri = x0 + 26; val dasar = y0 + t - 18; val kanan = x0 + l
        fun x(mg: Float) = kiri + (kanan - kiri) * mg / maks
        fun y(kg: Double) = (y0 + (dasar - y0) * (atas - kg) / (atas - bawah)).toFloat()
        val tanda = h.tandaBerat; val batas = listOf(atas) + tanda; listOf(B1, B2, B3).forEachIndexed { i, warna -> if (i < tanda.size) { val a = y(batas[i]); val b = if (i == tanda.lastIndex) dasar else y(batas[i + 1]); if (b > a) k.drawRect(kiri, a, kanan, b, bidang(warna, 130)) } }
        var g = bawah; while (g <= atas) { k.drawLine(kiri, y(g), kanan, y(g), goresan(0x33567080, .5f)); tulis(koma(g), kiri - 6, y(g) + 3, cat(8.5f, biasa, REDUP, Paint.Align.RIGHT)); g += 5 }
        var lalu = ""; var ujung = -99f; for (mg in 0..maks.toInt()) { val d = h.mulaiBerat.plusWeeks(mg.toLong()); if (d.bulan != lalu) { lalu = d.bulan; val px = x(mg.toFloat()); if (px > ujung + 8 && px < kanan - 16) { k.drawLine(px, dasar, px, dasar + 4, goresan(REDUP, .7f)); tulis(d.bulan, px, dasar + 14, cat(8.5f, biasa, REDUP)); ujung = px + 18 } } }
        k.drawPath(Path().apply { r.forEachIndexed { i, q -> if (i == 0) moveTo(x(0f), y(q.kg)) else lineTo(x(q.minggu.toFloat()), y(q.kg)) } }, goresan(ISI, 1.3f).apply { pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f) })
        tanda.forEach { f -> r.firstOrNull { it.kg <= f + .01 }?.let { q -> val px = x(q.minggu.toFloat()); k.drawCircle(px, y(q.kg), 3.6f, bidang(0xFFFFFFFF.toInt())); k.drawCircle(px, y(q.kg), 3.6f, goresan(ISI, 1.3f)); val akhirnya = f == tanda.last(); tulis("${koma(f)} kg", px + if (akhirnya) -7 else 8, y(q.kg) + if (akhirnya) 13 else -7, cat(9.5f, tebal, TINTA, if (akhirnya) Paint.Align.RIGHT else Paint.Align.LEFT)) } }
        if (timbang.isNotEmpty()) { k.drawPath(Path().apply { moveTo(x(0f), y(h.beratAwal)); timbang.forEach { lineTo(x(selisih(h.mulaiBerat, it.tanggal) / 7f), y(it.nilai)) } }, goresan(KUNING, 2.2f)); timbang.last().let { val px = x(selisih(h.mulaiBerat, it.tanggal) / 7f); k.drawCircle(px, y(it.nilai), 3.6f, bidang(KUNING)); val atasnya = it.nilai >= (h.rencanaBerat(it.tanggal) ?: 0.0) - .05; tulis("${koma(it.nilai)} kg", px + if (atasnya) 6 else -6, y(it.nilai) + if (atasnya) -7 else 15, cat(9.5f, tebal, TINTA, if (atasnya) Paint.Align.LEFT else Paint.Align.RIGHT)) } } }
    private fun fase() { val ke = h.nomorFase; val l = (KANAN - TEPI - 24) / 3; p.fase.mapIndexed { i, f -> if (i == ke) h.fase else f }.forEachIndexed { i, f -> val ini = i == ke; val x = TEPI + i * (l + 12); val lalu = c.beratKini <= f.ke; val isi = if (lalu) 1f else if (ini) ((f.dari - c.beratKini) / (f.dari - f.ke)).toFloat().coerceIn(0f, 1f) else 0f
            k.drawRoundRect(x, y, x + l, y + 5, 2.5f, 2.5f, bidang(B2)); if (isi > .01f) k.drawRoundRect(x, y, x + l * isi, y + 5, 2.5f, 2.5f, bidang(ISI))
            tulis("${f.dari} ke ${f.ke} kg", x, y + 23, cat(13f, if (ini) tebal else sedang, if (ini) TINTA else REDUP)); tulis(if (lalu) "selesai" else if (ini) "sekarang" else "sekitar ${f.minggu} minggu", x + l, y + 23, cat(9f, miring, REDUP, Paint.Align.RIGHT)); tulis("${ribuan(f.kkal)} kkal, protein ${f.protein} g", x, y + 38, cat(9.2f, biasa, REDUP)); tulis("karbo ${f.karbo} g, lemak ${f.lemak} g", x, y + 50, cat(9.2f, biasa, REDUP)) }
        y += 56 }

    private fun halamanKebiasaan() {
        baru(); y = 28f; judul("28 hari terakhir", "${dari.tulis()} sampai ${akhir.tulis()}"); petaHari()
        judul("Rata-rata sehari", "dari hari yang makannya tercatat lengkap"); val f = h.fase
        val isi = listOf(Triple("Kalori", rekap.kkal, f.kkal) to "kkal", Triple("Protein", rekap.protein, f.protein) to "g", Triple("Karbo", rekap.karbo, f.karbo) to "g", Triple("Lemak", rekap.lemak, f.lemak) to "g", Triple("Air", rekap.air, Catatan.AIR_TARGET) to "gelas")
        isi.forEach { (x, s) -> val (nama, n, target) = x; val ada = !n.isNaN(); val x0 = TEPI + 58; val x1 = KANAN - 132; val skala = target * 1.3f
            tulis(nama, TEPI, y + 10, cat(10.5f)); k.drawRoundRect(x0, y + 3, x1, y + 10, 3.5f, 3.5f, bidang(B1)); if (ada) k.drawRoundRect(x0, y + 3, x0 + (x1 - x0) * (n / skala).toFloat().coerceIn(.01f, 1f), y + 10, 3.5f, 3.5f, bidang(ISI)); val tx = x0 + (x1 - x0) / 1.3f; k.drawLine(tx, y, tx, y + 13, goresan(TINTA, 1.4f))
            tulis(if (ada) (if (s == "gelas") koma(n) else ribuan(n.roundToInt())) + " $s" else "–", KANAN - 62, y + 10, cat(10.5f, tebal, TINTA, Paint.Align.RIGHT)); tulis("dari ${ribuan(target)}", KANAN, y + 10, cat(9.5f, biasa, REDUP, Paint.Align.RIGHT)); y += 21 }
        judul("Per minggu", "berat rata-rata tiap minggu", 120f); val minggu = (0..maxOf(0, h.hariKe(akhir)) / 7).toList().takeLast(12); var sebelum: Double? = null
        val lebarKolom = if (p.adaLatihan) listOf(.26f, .14f, .14f, .13f, .11f, .1f, .12f) else listOf(.3f, .16f, .16f, .14f, .12f, .12f); tabel(listOfNotNull("Minggu", "Berat", "Perubahan", "Rencana", "Menu", "Air", "Latihan".takeIf { p.adaLatihan }), minggu.map { i -> val a = h.mulai.plusWeeks(i.toLong()); val x = Rekap(h, a, minOf(a.plusDays(6), akhir)); val b = x.berat.average().takeIf { !it.isNaN() }; val s = sebelum; if (b != null) sebelum = b
            listOfNotNull("${i + 1}, mulai ${a.dayOfMonth} ${a.bulan}", b?.let { "${koma(it)} kg" } ?: "–", if (b == null || s == null) "–" else tanda(b - s), h.rencanaBerat(minOf(a.plusDays(6), akhir))?.let { koma(it) } ?: "–", if (x.tercatat.isEmpty()) "–" else "${(x.porsi * 100).roundToInt()}%", if (x.tercatat.isEmpty()) "–" else koma(x.air), "${x.latihan}×".takeIf { p.adaLatihan }) }, lebarKolom)
        if (c.pinggang.size > 1) { judul("Lingkar pinggang", "cm", 120f); garisKecil(c.pinggang.takeLast(40), 74f) }
    }
    private fun tanda(d: Double) = if (abs(d) < .05) "0" else (if (d > 0) "+" else "−") + koma(abs(d))
    /** Satu kolom per hari, satu baris per kebiasaan. Makin pekat makin tuntas. */
    private fun petaHari() { val kolom = 28; val x0 = TEPI + 58; val sel = (KANAN - x0) / kolom; val awal = akhir.minusDays(27); val baris = listOfNotNull<Pair<String, (LocalDate) -> Float>>("Menu" to { t -> c.log(t).makan.size / h.adaptif.menu(t).makan.size.coerceAtLeast(1).toFloat() }, "Air" to { t -> c.log(t).air / Catatan.AIR_TARGET.toFloat() }, ("Latihan" to { t: LocalDate -> if (c.log(t).gerak) 1f else 0f }).takeIf { p.adaLatihan })
        for (i in 0 until kolom) { val t = awal.plusDays(i.toLong()); if (t.dayOfWeek.value == 1 || i == 0 && t.dayOfWeek.value < 5) tulis("${t.dayOfMonth} ${t.bulan}", x0 + i * sel, y + 8, cat(8.5f, biasa, REDUP)) }; y += 14
        baris.forEach { (nama, nilai) -> tulis(nama, TEPI, y + sel * .68f, cat(10.5f)); for (i in 0 until kolom) { val t = awal.plusDays(i.toLong()); val x = x0 + i * sel; if (t < h.mulai) k.drawRoundRect(x + .5f, y + .5f, x + sel - 2, y + sel - 2, 3f, 3f, goresan(GARIS, .8f)) else { k.drawRoundRect(x, y, x + sel - 1.5f, y + sel - 1.5f, 3f, 3f, bidang(B1)); val v = nilai(t).coerceIn(0f, 1f); if (v > 0) k.drawRoundRect(x, y, x + sel - 1.5f, y + sel - 1.5f, 3f, 3f, bidang(ISI, (60 + 195 * v).toInt())) } }; y += sel + 3 }
        y += 4; tulis("kosong", x0, y + 9, cat(8.5f, biasa, REDUP)); listOf(0f, .25f, .5f, .75f, 1f).forEachIndexed { i, v -> val x = x0 + 36 + i * 13; k.drawRoundRect(x, y + 1, x + 11, y + 12, 2.5f, 2.5f, bidang(B1)); if (v > 0) k.drawRoundRect(x, y + 1, x + 11, y + 12, 2.5f, 2.5f, bidang(ISI, (60 + 195 * v).toInt())) }; tulis("tuntas", x0 + 104, y + 9, cat(8.5f, biasa, REDUP)); y += 14 }
    private fun garisKecil(d: List<Ukur>, t: Float) { ruang(t + 20); val atas = d.maxOf { it.nilai }; val bawah = d.minOf { it.nilai }; val r = (atas - bawah).coerceAtLeast(1.0); val hari = selisih(d.first().tanggal, d.last().tanggal).coerceAtLeast(1); val x0 = TEPI + 58; val x1 = KANAN - 48; fun x(u: Ukur) = x0 + (x1 - x0) * selisih(d.first().tanggal, u.tanggal) / hari
        fun yy(u: Ukur) = (y + 12 + (t - 24) * (atas - u.nilai) / r).toFloat()
        k.drawPath(Path().apply { d.forEachIndexed { i, u -> if (i == 0) moveTo(x(u), yy(u)) else lineTo(x(u), yy(u)) } }, goresan(ISI, 1.8f)); d.forEach { k.drawCircle(x(it), yy(it), 2.4f, bidang(ISI)) }
        tulis(koma(d.first().nilai), x0 - 8, yy(d.first()) + 4, cat(10.5f, sedang, TINTA, Paint.Align.RIGHT)); tulis(koma(d.last().nilai), x1 + 8, yy(d.last()) + 4, cat(10.5f, tebal)); tulis(d.first().tanggal.tulis(), x0, y + t + 6, cat(8.5f, biasa, REDUP)); tulis(d.last().tanggal.tulis(), x1, y + t + 6, cat(8.5f, biasa, REDUP, Paint.Align.RIGHT)); y += t + 12 }

    private fun halamanRiwayat() { fun isi(d: List<Ukur>) = d.mapIndexed { i, x -> listOf(x.tanggal.tulis(), koma(x.nilai), if (i == 0) "–" else tanda(x.nilai - d[i - 1].nilai)) }.reversed()
        val berat = isi(c.berat); val pinggang = isi(c.pinggang); val kebiasaan = c.kondisi
        if (berat.isEmpty() && pinggang.isEmpty()) { judul("Riwayat ukuran"); paragraf("Belum ada catatan berat dan lingkar pinggang.", cat(10.5f, biasa, REDUP)) } else {
            // Dua kolom per halaman, dibaca turun lalu ke kanan.
            val l = (KANAN - TEPI - 30) / 2; var kiri = true; var mulai = 0f; var bawah = 0f
            fun kolom(nama: String, satuan: String, d: List<List<String>>) { var sisa = d; if (sisa.isEmpty()) return
                while (sisa.isNotEmpty()) { if (kiri) { val muat = if (nomor > 0 && y + 150 < TINGGI - 54) y + 22 else { baru(); 28f + 22 }; mulai = muat; bawah = 0f }
                    y = mulai; val x = if (kiri) TEPI else TEPI + l + 30; tulis(nama, x, y + 12, cat(14.5f, tebal)); y += 24; val n = ((TINGGI - 54 - y - 18) / 18).toInt().coerceAtLeast(1); val bagian = sisa.take(n); tabel(listOf("Tanggal", satuan, "Perubahan"), bagian, listOf(.46f, .24f, .3f), x, l); sisa = sisa.drop(n); bawah = maxOf(bawah, y); kiri = !kiri } ; y = bawah }
            kolom("Riwayat berat", "kg", berat); kolom("Riwayat pinggang", "cm", pinggang); y = bawah }
        judul("Untuk tenaga kesehatan", perlu = 130f); paragraf((if (h.adaTarget) "Program ini menargetkan turun paling banyak 1% berat badan per minggu, dengan" else "Program ini menjaga berat badan, dengan") + " asupan ${ribuan(h.fase.kkal)} kkal sehari sekarang, protein ${h.fase.protein} g sehari" + if (p.adaLatihan) ", latihan kekuatan di rumah, dan latihan jantung ringan." else ".", cat(10f)); kebiasaan.forEach { paragraf(it, cat(10f)) }
        paragraf("Kalori dan zat gizi adalah perkiraan dari resep. Berat dan pinggang diukur sendiri di rumah. Laporan ini bukan hasil pemeriksaan medis.", cat(10f, miring, REDUP)) }

    private companion object { const val LEBAR = 595f; const val TINGGI = 842f; const val TEPI = 42f; const val KANAN = 553f; val TINTA = 0xFF13242E.toInt(); val REDUP = 0xFF566D78.toInt(); val ISI = 0xFF2F6F88.toInt(); val B1 = 0xFFE3EDF0.toInt(); val B2 = 0xFFCFE0E6.toInt(); val B3 = 0xFFB0CDD7.toInt(); val KUNING = 0xFFC08A12.toInt(); val GARIS = 0xFFD5DFE3.toInt() }
}
