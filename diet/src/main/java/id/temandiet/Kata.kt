package id.temandiet

/** Kata kunci ke nama gambar. Yang lebih khusus di atas, jadi "es teh susu kedelai" jadi teh, bukan susu. */
private val GAMBAR = listOf(
    "orak|omelet" to "orak",
    "di luar" to "luar",
    "puding" to "puding",
    "smoothie" to "smoothie",
    "shake|whey" to "shake",
    "kopi" to "kopi",
    "teh" to "teh",
    "tonik|cuka" to "tonik",
    "oats?" to "oat",
    "cakalang" to "cakalang",
    "tuna" to "tuna",
    "ikan" to "ikan",
    "ayam" to "ayam",
    "udang" to "udang",
    "sapi|daging" to "sapi",
    "tahu|tempe" to "tahu",
    "telur" to "telur",
    "sambal" to "sambal",
    "bumbu" to "bumbu",
    "nasi|beras" to "nasi",
    "kentang" to "kentang",
    "ubi" to "ubi",
    "kangkung|bayam|sawi" to "kangkung",
    "kol" to "kol",
    "wortel" to "wortel",
    "pepaya" to "pepaya",
    "susu" to "susu",
).map { (k, g) -> Regex("\\b($k)\\b", RegexOption.IGNORE_CASE) to g }
fun kunciGambar(nama: String): String { val n = nama.replace(Regex("\\(.*?\\)"), ""); return GAMBAR.firstOrNull { it.first.containsMatchIn(n) }?.second ?: "luar" }

/** "Ayam Rica Oven + nasi merah + tumis kol" menjadi "Ayam rica oven". */
val Makan.nama get() = kalimat(judul.substringBefore(" + ").substringBefore(","))
val Makan.pendamping get() = judul.split(" + ").drop(1).map { it.replace(Regex("\\s*\\(.*?\\)"), "") }
fun kalimat(t: String) = t.replace(Regex("\\s*\\(.*?\\)"), "").trim().lowercase().replaceFirstChar { it.uppercase() }
/** Nama bahan dan takarannya dipisah: "Air jeruk nipis 15 g" menjadi "Air jeruk nipis" dan "15 g", "+ 2 kotak Sambal" menjadi "Sambal" dan "2 kotak". */
fun pisahTakaran(t: String): Pair<String, String> {
    Regex("^\\+ (\\d+ \\w+) (.+)$").find(t)?.let { return it.groupValues[2] to it.groupValues[1] }
    val x = Regex("^([^\\d¼½¾±]{3,}?)\\s+([±\\d¼½¾][^(]*|sejumput|secukupnya)(\\(.*\\))?$").find(t.trim()) ?: return t to ""
    val (nama, takar, ket) = x.destructured
    return if (ket.length > 8 && !ket.startsWith("(±")) "$nama ${ket}" to takar.trim() else nama to (takar + ket).trim()
}
/** Nama bahan sependek mungkin untuk pengingat malam: "Ayam fillet dada beku" jadi "ayam". */
fun namaPendek(bahan: String) = when (val k = kunciGambar(bahan)) { "sapi" -> "daging sapi"; "luar" -> kalimat(bahan).lowercase(); else -> k }
fun Program.cariResep(m: Makan): Int? { m.resep?.let { return it }; val n = m.nama.lowercase(); return semuaResep.indexOfFirst { r -> val x = kalimat(r.judul).lowercase(); x.startsWith(n) || n.startsWith(x) }.takeIf { it >= 0 } }
val Program.semuaResep get() = lauk + minuman + sambal
/** "Nasi merah 150 g matang + tumis kol" jadi "Nasi merah + tumis kol". Dipakai kalau takaran karbonya sudah dihitung sendiri. */
fun tanpaGramKarbo(t: String) = Regex("\\b(nasi merah|kentang(?: rebus)?|ubi(?: rebus)?|singkong) ±?\\d+ ?g\\b(?: matang| mentah)?", RegexOption.IGNORE_CASE).replace(t) { it.groupValues[1] }
