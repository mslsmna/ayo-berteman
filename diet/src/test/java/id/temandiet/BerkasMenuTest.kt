package id.temandiet

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import java.util.zip.GZIPInputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Memakai program contoh (kode UJICOBA) yang memang terbuka di build debug. Isinya karangan. */
class BerkasMenuTest {
    private fun contoh(): JSONObject { val f = listOf(File(System.getProperty("contoh") ?: ""), File("src/debug/assets/program.kunci")).first { it.isFile }; val b = ByteBuffer.wrap(f.readBytes()); val kepala = ByteArray(7).also { b.get(it) }; val garam = ByteArray(16).also { b.get(it) }; val iv = ByteArray(12).also { b.get(it) }; val isi = ByteArray(b.remaining()).also { b.get(it) }
        val k = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec("UJICOBA".toCharArray(), garam, 210_000, 256)).encoded
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, SecretKeySpec(k, "AES"), GCMParameterSpec(128, iv)); updateAAD(kepala) }
        return JSONObject(GZIPInputStream(c.doFinal(isi).inputStream()).readBytes().decodeToString()) }
    private val program = contoh()
    private val jatah = Jatah(1430, 85, .45, null); private val hari = LocalDate.of(2027, 1, 12)
    private val badan = Badan(158.0, 68.0, 26, false)
    private fun pasang(t: LocalDate = hari, j: Jatah = jatah) = BerkasMenu.pasang(BerkasMenu.baca(BerkasMenu.buat(program))!!, t, badan, 56.0, j, 1_400_000)

    /** Semua isian pribadi ditandai, lalu tanda itu dicari di isi berkasnya. */
    private fun ditandai(): JSONObject { val p = contoh(); val t = "RAHASIA"
        p.getJSONObject("awal").put("budget", 98_765_432).getJSONObject("catatan").getJSONObject("profil").put("bb", "$t-berat").put("target", "$t-target").put("umur", "$t-umur")
        p.getJSONObject("awal").getJSONObject("catatan").put("kondisi", JSONObject().put("lain", "$t-kondisi"))
        p.getJSONArray("fase").getJSONObject(0).put("nama", "$t-fase"); p.getJSONArray("aturan").put(JSONArray(listOf("$t-aturan", "x"))); p.getJSONObject("jadwal").put("A", JSONArray().put(JSONArray(listOf("06.00", "$t-jadwal", "x"))))
        p.getJSONArray("latihan_jadwal").put(JSONArray(listOf("Senin", "$t-latihan"))); p.getJSONObject("latihan").put("$t-paket", JSONObject()); p.getJSONObject("gerak").put("langkah", "$t-gerak"); p.getJSONObject("teks").put("x", "$t-teks"); p.getJSONArray("kebiasaan").put(JSONArray().put("$t-kebiasaan").put(JSONArray()))
        p.getJSONArray("damage").put(JSONArray().put("$t-acara").put(JSONArray())); p.getJSONObject("jamMakan").put("$t-jam", JSONArray()); p.getJSONObject("stokAwal").put("$t-stok", 1); p.getJSONObject("online").getJSONArray("items").getJSONObject(0).put("nama", "$t-online")
        p.getJSONObject("prep").put("langkah", JSONArray().put(JSONArray(listOf("07.00", "$t-prep", "x")))).put("rabu", "$t-rabu").getJSONArray("malam").put(JSONArray().put("Senin").put(JSONArray(listOf("$t-malam"))).put("")); return p.put("${t}Baru", "$t-kunci-baru") }
    @Test fun `berkas nggak memuat satu pun isian pribadi`() { val isi = BerkasMenu.baca(BerkasMenu.buat(ditandai()))!!.toString(); assertTrue(isi.length > 5_000); assertEquals(emptyList<String>(), Regex("RAHASIA[-\\w]*").findAll(isi).map { it.value }.toList()); assertFalse("98765432" in isi); assertFalse(program.getJSONObject("awal").getString("mulai") in isi) }
    @Test fun `isi berkas nggak terbaca begitu saja di pesan`() { val t = BerkasMenu.buat(program); assertTrue(t.startsWith("RANTANG-MENU 1\n")); assertFalse("Cakalang" in t); assertTrue(t.length < 60_000) }
    @Test fun `menu, resep, dan daftar belanja ikut utuh`() { val m = BerkasMenu.baca(BerkasMenu.buat(program))!!; listOf("minggu1", "minggu2", "resep", "ganti", "mirip", "karbo", "sayur", "cadangan").forEach { k -> assertEquals(k, program.get(k).toString(), m.get(k).toString()) }
        assertEquals(program.getJSONObject("belanja").getJSONArray("daftar").toString(), m.getJSONObject("belanja").getJSONArray("daftar").toString()) }

    @Test fun `teks yang rusak, terpotong, atau bukan dari Rantang ditolak tanpa macet`() { val t = BerkasMenu.buat(program)
        listOf("", "halo", "RANTANG-MENU 1", "RANTANG-MENU 1\n", "RANTANG-MENU 2\n" + t.substringAfter('\n'), t.dropLast(200), t.replaceRange(200, 260, "A".repeat(60)), "RANTANG-MENU 1\n@@@").forEach { assertNull(it.take(40), BerkasMenu.baca(it)) } }
    @Test fun `spasi dan baris baru dari aplikasi pesan nggak merusak`() { val t = BerkasMenu.buat(program); assertNotNull(BerkasMenu.baca("  \n" + t.replace("\n", "\r\n") + "\n\n")) }
    @Test fun `berkas tanpa menu ditolak`() { val p = contoh(); p.remove("minggu2"); assertNull(BerkasMenu.baca(BerkasMenu.buat(p))) }

    @Test fun `program di HP penerima punya semua bagian yang dibaca aplikasi`() { val a = program.keySet(); val b = pasang().keySet(); assertEquals(emptySet<String>(), a - b)
        listOf("awal", "belanja", "prep", "online", "gerak", "jadwal", "teks", "jamMakan", "freezer").forEach { k -> assertEquals(k, emptySet<String>(), program.getJSONObject(k).keySet() - pasang().getJSONObject(k).keySet()) } }
    @Test fun `kalori dan budget di HP penerima dari profilnya sendiri`() { val p = pasang(); val f = p.getJSONArray("fase"); assertEquals(1, f.length()); assertEquals(1430, f.getJSONObject(0).getInt("kcal")); assertEquals(85, f.getJSONObject(0).getInt("p")); assertEquals(1_400_000, p.getJSONObject("awal").getInt("budget")); assertEquals(56, f.getJSONObject(0).getInt("ke")); assertEquals(.45, f.getJSONObject(0).getDouble("laju"), 1e-9) }
    @Test fun `tanpa defisit, rencana beratnya datar`() { val f = pasang(j = Jatah(1930, 85, 0.0, Tahan.HAMIL)).getJSONArray("fase").getJSONObject(0); assertEquals(f.getInt("dari"), f.getInt("ke")); assertTrue(f.getInt("ke") >= 68); assertTrue(f.getDouble("laju") > 0) }
    @Test fun `jam makan bawaan sebanyak makan di menu hari itu`() { val p = pasang(); val j = p.getJSONObject("jamMakan"); listOf("A" to 0, "B" to 4, "S" to 5, "M" to 6).forEach { (k, i) -> assertEquals(k, p.getJSONArray("minggu1").getJSONObject(i).getJSONArray("meals").length(), j.getJSONArray(k).length()) } }
    @Test fun `latihan pengirim nggak ikut`() { val p = pasang(); assertEquals(0, p.getJSONObject("latihan").length()); assertEquals(7, p.getJSONArray("latihan_jadwal").length()) }

    private fun mulai(p: JSONObject) = LocalDate.parse(p.getJSONObject("awal").getString("mulai")); private fun belanja(p: JSONObject) = LocalDate.parse(p.getJSONObject("belanja").getString("mulai"))
    /** Isi menu pada satu tanggal, menurut minggu 1 dan 2 yang bergantian sejak program itu mulai. */
    private fun isi(p: JSONObject, m: LocalDate, t: LocalDate): String { val n = maxOf(0L, DAYS.between(m, t)); return p.getJSONArray(if (n / 7 % 2 == 1L) "minggu2" else "minggu1").getJSONObject((n % 7).toInt()).toString() }
    @Test fun `menu di dua HP sama sejak hari pertama`() = (0L..60L).forEach { g -> val t = hari.plusDays(g); val p = pasang(t); (0L..40L).forEach { n -> val x = t.plusDays(n); assertEquals("$t $x", isi(program, mulai(program), x), isi(p, mulai(p), x)) } }
    @Test fun `menunya tetap sama kapan pun program pengirim mulai`() = listOf("2026-12-07", "2026-12-14", "2026-12-21", "2026-12-28", "2027-01-04").forEach { m -> val a = contoh(); a.getJSONObject("awal").put("mulai", m)
        val p = BerkasMenu.pasang(BerkasMenu.baca(BerkasMenu.buat(a))!!, hari, badan, 56.0, jatah, 1); (0L..40L).forEach { n -> val x = hari.plusDays(n); assertEquals("$m $x", isi(a, LocalDate.parse(m), x), isi(p, mulai(p), x)) } }
    @Test fun `belanja pertama penerima sama dengan belanja berikutnya pengirim`() { (0L..60L).forEach { g -> val t = hari.plusDays(g); val b = belanja(pasang(t)); assertEquals(0L, DAYS.between(belanja(program), b) % 28); assertTrue("$t $b", !b.isBefore(t) && b.isBefore(t.plusDays(28))) } }
    @Test fun `menunya mulai di minggu ini, dari hari Seninnya`() = (0L..30L).forEach { g -> val t = hari.plusDays(g); val m = mulai(pasang(t)); assertEquals(1, m.dayOfWeek.value); assertTrue("$t $m", !m.isAfter(t) && DAYS.between(m, t) < 7) }
}
