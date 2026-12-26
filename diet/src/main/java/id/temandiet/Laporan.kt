package id.temandiet

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.OutputStream
import java.time.LocalDate

/** Garis perkiraan berat dan titik timbangan, dipakai di layar dan di laporan. Lebarnya selalu 360 satuan. */
class Grafik(private val h: Hitung) {
    private val garis = h.perkiraan; private val timbang = h.c.berat; private val mulai: LocalDate = h.mulai; private val fase = h.p.fase
    fun gambar(k: Canvas, tinggi: Float, huruf: Typeface, tinta: Int, redup: Int, aksi: Int, titik: Int) {
        val akhir = garis.last(); val maks = maxOf(1, akhir.minggu).toFloat(); val atasKg = maxOf(garis.first().kg, timbang.maxOfOrNull { it.nilai } ?: 0.0); val bawahKg = minOf(akhir.kg, timbang.minOfOrNull { it.nilai } ?: akhir.kg)
        val dasar = tinggi - 26f
        fun x(m: Float) = 8f + 344f * m / maks
        fun y(kg: Double) = (30 + (dasar - 38) * (atasKg - kg) / (atasKg - bawahKg).coerceAtLeast(1.0)).toFloat()
        val tulis = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = huruf; color = tinta; textSize = 14f }; val bulan = Paint(tulis).apply { textSize = 13f; color = redup }
        val tipis = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = redup; alpha = 110; strokeWidth = 1f }
        k.drawLine(8f, dasar, 352f, dasar, tipis)
        fase.dropLast(1).forEach { f -> garis.firstOrNull { it.kg <= f.ke }?.takeIf { it.minggu > 0 }?.let { t ->
            val px = x(t.minggu.toFloat()); k.drawLine(px, y(t.kg), px, dasar, tipis); tulis.textAlign = Paint.Align.RIGHT; k.drawText("${f.ke} kg", px - 6, y(t.kg) + 18, tulis); tulis.textAlign = Paint.Align.LEFT
            bulan.textAlign = Paint.Align.CENTER; k.drawText(mulai.plusWeeks(t.minggu.toLong()).bulan, px, dasar + 18, bulan) } }
        val jalur = Path().apply { garis.forEachIndexed { i, t -> if (i == 0) moveTo(x(0f), y(t.kg)) else lineTo(x(t.minggu.toFloat()), y(t.kg)) } }
        k.drawPath(jalur, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; color = aksi })
        val bulat = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = titik }
        timbang.forEach { u -> val m = selisih(mulai, u.tanggal) / 7f; if (m in 0f..maks) k.drawCircle(x(m), y(u.nilai), 4f, bulat) }
        k.drawText("${koma(garis.first().kg)} kg", 8f, y(garis.first().kg) - 10, tulis)
        tulis.textAlign = Paint.Align.RIGHT; k.drawText("${koma(akhir.kg)} kg", 352f, y(akhir.kg) - 28, tulis)
        bulan.textAlign = Paint.Align.LEFT; k.drawText(mulai.bulan, 8f, dasar + 18, bulan)
        bulan.textAlign = Paint.Align.RIGHT; k.drawText(mulai.plusWeeks(akhir.minggu.toLong()).let { "${it.bulan} ${it.year}" }, 352f, dasar + 18, bulan)
    }
}

/** Laporan A4 yang bisa dibawa ke dokter atau puskesmas. */
class Laporan(ctx: Context, private val m: Milik) {
    private val TINTA = 0xFF14252B.toInt(); private val REDUP = 0xFF526469.toInt(); private val AKSI = 0xFF0E4A5C.toInt(); private val GARIS = 0xFFD9E0E0.toInt()
    private val biasa = ctx.resources.getFont(R.font.sofia); private val tebal = ctx.resources.getFont(R.font.sofia_tebal); private val rapat = ctx.resources.getFont(R.font.sofia_rapat)
    private val dok = PdfDocument(); private lateinit var hal: PdfDocument.Page; private var nomor = 0; private var y = 0f
    private fun baru() { if (nomor > 0) tutup(); nomor++; hal = dok.startPage(PdfDocument.PageInfo.Builder(595, 842, nomor).create()); y = 44f }
    private fun tutup() { hal.canvas.drawText("Teman Diet, halaman $nomor", 555f, 818f, Paint(cat(9f, biasa, REDUP)).apply { textAlign = Paint.Align.RIGHT }); dok.finishPage(hal) }
    private fun ruang(t: Float) { if (y + t > 796f) baru() }
    private fun cat(u: Float, huruf: Typeface = biasa, warna: Int = TINTA) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = u; typeface = huruf; color = warna }
    private fun teks(t: String, p: TextPaint, x: Float = 40f, lebar: Int = 515, sesudah: Float = 6f) { val l = StaticLayout.Builder.obtain(t, 0, t.length, p, lebar).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0f, 1.1f).build(); ruang(l.height.toFloat()); hal.canvas.save(); hal.canvas.translate(x, y); l.draw(hal.canvas); hal.canvas.restore(); y += l.height + sesudah }
    private fun judul(t: String) { y += 12; ruang(70f); teks(t, cat(17f, rapat, AKSI), sesudah = 4f) }
    private fun tabel(kepala: List<String>, baris: List<List<String>>, lebar: List<Float>, kosong: String = "Belum ada catatan.") {
        fun satu(b: List<String>, p: Paint) { ruang(20f); var x = 40f; b.forEachIndexed { i, t -> hal.canvas.drawText(t, x, y + 14, p); x += lebar[i] * 515 }; y += 20; hal.canvas.drawLine(40f, y, 555f, y, Paint().apply { color = GARIS }) }
        if (baris.isEmpty()) { teks(kosong, cat(11f, biasa, REDUP)); return }
        satu(kepala, cat(10.5f, tebal, REDUP)); baris.forEach { satu(it, cat(11f)) }
    }
    fun tulis(o: OutputStream) {
        val c = m.catatan; val h = m.hitung; val f = h.fase; val b = c.berat
        baru()
        teks("Progres Teman Diet", cat(26f, rapat, AKSI), sesudah = 2f)
        teks("Dibuat ${hariIni().tulis()}. ${if (c.laki) "Laki-laki" else "Perempuan"}, ${c.profil("umur")} tahun, tinggi ${c.profil("tb")} cm, target ${koma(c.target)} kg.", cat(11.5f), sesudah = 14f)
        listOf(Triple("Berat awal", "${koma(c.beratAwal)} kg", ""), Triple("Berat terakhir", "${koma(c.beratKini)} kg", b.lastOrNull()?.tanggal?.tulis() ?: "belum ditimbang"), Triple(f.nama, "${f.dari} ke ${f.ke} kg", "minggu ke-${h.mingguKe}"), Triple("Target harian", "${ribuan(f.kkal)} kkal", "P ${f.protein} g, K ${f.karbo} g, L ${f.lemak} g")).forEachIndexed { i, (a, v, k) ->
            val x = 40f + i * 130; hal.canvas.drawText(a, x, y + 10, cat(10.5f, biasa, REDUP)); hal.canvas.drawText(v, x, y + 30, cat(18f, rapat)); hal.canvas.drawText(k, x, y + 44, cat(9.5f, biasa, REDUP)) }
        y += 56
        judul("Perkiraan dan timbangan")
        val s = 515f / 360; hal.canvas.save(); hal.canvas.translate(40f, y); hal.canvas.scale(s, s); Grafik(h).gambar(hal.canvas, 160f, tebal, TINTA, REDUP, AKSI, 0xFFB92C1A.toInt()); hal.canvas.restore(); y += 160 * s + 8
        teks("Garis: perkiraan sampai ${koma(c.target)} kg sekitar ${h.tanggalTarget.tulis()}. Titik: hasil timbangan.", cat(10.5f, biasa, REDUP))
        fun ukuran(d: List<Ukur>, u: String) = d.mapIndexed { i, x -> listOf(x.tanggal.tulis(), "${koma(x.nilai)} $u", if (i == 0) "-" else koma(x.nilai - d[i - 1].nilai)) }
        judul("Berat badan"); tabel(listOf("Tanggal", "Berat", "Perubahan"), ukuran(b, "kg"), listOf(.4f, .3f, .3f))
        judul("Lingkar pinggang"); tabel(listOf("Tanggal", "Lingkar", "Perubahan"), ukuran(c.pinggang, "cm"), listOf(.4f, .3f, .3f))
        judul("14 hari terakhir"); tabel(listOf("Tanggal", "Makan sesuai menu", "Air (gelas)", "Latihan"), (13L downTo 0).map { i -> hariIni().minusDays(i).let { t -> c.log(t).let { listOf("${t.hari}, ${t.tulis()}", it.makan.size.toString(), it.air.toString(), if (it.gerak) "Ya" else "-") } } }, listOf(.4f, .25f, .18f, .17f))
        y += 14; teks("Angka kalori dan perkiraan tanggal hanya perkiraan. Untuk kondisi kesehatan, konsultasikan ke dokter atau puskesmas.", cat(10f, biasa, REDUP))
        tutup(); dok.writeTo(o); dok.close()
    }
}
